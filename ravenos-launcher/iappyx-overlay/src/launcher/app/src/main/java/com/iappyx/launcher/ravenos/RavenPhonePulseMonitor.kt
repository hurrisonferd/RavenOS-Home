package com.iappyx.launcher.ravenos

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import com.iappyx.launcher.notify.NotificationBadgeListener
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper

/**
 * Cheap deterministic heartbeat for coarse phone state plus Android media-session semantics.
 * No screen pixels, keystrokes, microphone, or network content are read here.
 */
object RavenPhonePulseMonitor {
    private val handler = Handler(Looper.getMainLooper())
    private var app: Context? = null
    private var last: Snapshot? = null
    private var running = false
    private var mediaManager: MediaSessionManager? = null
    private var mediaListener: MediaSessionManager.OnActiveSessionsChangedListener? = null
    private val controllerCallbacks = linkedMapOf<MediaSession.Token,Pair<MediaController,MediaController.Callback>>()
    private val mediaGate = RavenMediaCallbackGate()
    private var lastMedia = RavenMediaSessionSenseOS.offline()
    private var nextProbeAt = 0L

    private fun mediaGranted(context: Context): Boolean =
        running && RavenMediaSessionSenseOS.canUseAmbientReport(context)

    private fun releaseControllers() {
        controllerCallbacks.values.forEach { (controller,callback) ->
            try { controller.unregisterCallback(callback) } catch (_: Exception) {}
        }
        controllerCallbacks.clear()
    }

    private fun releaseMedia(clear: Boolean) {
        val manager = mediaManager
        val listener = mediaListener
        mediaManager = null
        mediaListener = null
        if (manager != null && listener != null)
            try { manager.removeOnActiveSessionsChangedListener(listener) } catch (_: Exception) {}
        releaseControllers()
        if (clear) {
            mediaGate.clear()
            lastMedia = RavenMediaSessionSenseOS.offline()
            nextProbeAt = 0L
        }
    }

    private fun publishMedia(context: Context) {
        if (!mediaGranted(context)) { releaseMedia(true); return }
        val current = RavenMediaSessionSenseOS.ambientSnapshot(context)
        if (!mediaGranted(context)) { releaseMedia(true); return }
        lastMedia = current
        if (mediaGate.observe(current.available,current.semanticKey(),current.playing))
            RavenOfficeBarService.signal(context,"MEDIA_SESSION",RavenMediaSessionSenseOS.signalDetail(current))
    }

    // The existing heartbeat checks grants and heals missed callbacks, without continuously
    // reading metadata when the Android listener is healthy. Registration failure uses polling.
    private fun reconcileMedia(context: Context, force: Boolean = false) {
        if (!mediaGranted(context)) { releaseMedia(true); return }
        val now = SystemClock.elapsedRealtime()
        if (!force && now < nextProbeAt) {
            if (mediaListener == null) publishMedia(context)
            return
        }
        nextProbeAt = now + 60_000L
        try {
            val manager = context.getSystemService(MediaSessionManager::class.java)
                ?: throw IllegalStateException("No media manager")
            val component = ComponentName(context,NotificationBadgeListener::class.java)
            if (mediaListener == null) {
                lateinit var listener: MediaSessionManager.OnActiveSessionsChangedListener
                listener = MediaSessionManager.OnActiveSessionsChangedListener {
                    if (mediaListener === listener && running) reconcileMedia(context,true)
                }
                manager.addOnActiveSessionsChangedListener(listener,component,handler)
                mediaManager = manager
                mediaListener = listener
            }
            val active = manager.getActiveSessions(component)
            if (active.size > 8) throw IllegalStateException("Media observer capacity")
            val tokens = active.map { it.sessionToken }.toSet()
            for (token in controllerCallbacks.keys.toList()) {
                if (token !in tokens) controllerCallbacks.remove(token)?.let { (controller,callback) ->
                    controller.unregisterCallback(callback)
                }
            }
            for (controller in active) {
                val token = controller.sessionToken
                if (token in controllerCallbacks) continue
                val callback = object : MediaController.Callback() {
                    private fun current() = running && controllerCallbacks[token]?.second === this
                    override fun onMetadataChanged(metadata: MediaMetadata?) {
                        if (current()) publishMedia(context)
                    }
                    override fun onPlaybackStateChanged(state: PlaybackState?) {
                        if (current()) publishMedia(context)
                    }
                    override fun onSessionDestroyed() {
                        if (current()) reconcileMedia(context,true)
                    }
                }
                controller.registerCallback(callback,handler)
                controllerCallbacks[token] = controller to callback
            }
        } catch (_: Exception) { releaseMedia(false) }
        publishMedia(context)
    }

    internal fun mediaBoundaryChanged(context: Context) {
        if (!mediaGranted(context)) releaseMedia(true)
        else reconcileMedia(context,true)
    }

    data class Snapshot(
        val music: Boolean,
        val media: Int,
        val ring: Int,
        val alarm: Int,
        val ringer: Int,
        val battery: Int,
        val charging: Boolean,
        val mediaSession: RavenMediaSessionSenseOS.Snapshot,
    )

    private val tick = object : Runnable {
        override fun run() {
            val context = app ?: return
            if (!running) return
            reconcileMedia(context)
            val now = snapshot(context,lastMedia)
            val before = last
            last = now
            if (before != null) emitChanges(context, before, now)
            handler.postDelayed(this, interval(RavenHauntModeStore.get(context)))
        }
    }

    @Synchronized
    fun start(context: Context) {
        if (running) return
        app = context.applicationContext
        mediaGate.clear()
        lastMedia = RavenMediaSessionSenseOS.offline()
        nextProbeAt = 0L
        last = snapshot(context.applicationContext,lastMedia)
        running = true
        handler.removeCallbacks(tick)
        handler.postDelayed(tick, 1200L)
    }

    @Synchronized
    fun stop() {
        running = false
        handler.removeCallbacks(tick)
        releaseMedia(true)
        app = null
        last = null
    }

    fun compact(context: Context): String {
        val s = snapshot(context.applicationContext,RavenMediaSessionSenseOS.ambientSnapshot(context))
        return buildString {
            append("MUSIC=").append(if (s.music) "ON" else "OFF")
            append(" · MEDIA=").append(s.media).append('%')
            append(" · RING=").append(s.ring).append('%')
            append(" · ALARM=").append(s.alarm).append('%')
            append(" · BAT=").append(s.battery).append('%')
            if (s.charging) append('⚡')
            append("\n").append(s.mediaSession.compact())
        }
    }

    private fun emitChanges(context: Context, old: Snapshot, new: Snapshot) {
        if (old.music != new.music) {
            RavenOfficeBarService.signal(context, "MUSIC", if (new.music) "music:active" else "music:inactive")
        }
        if (old.media != new.media || old.ring != new.ring || old.alarm != new.alarm || old.ringer != new.ringer) {
            RavenOfficeBarService.signal(
                context,
                "AUDIO",
                "media:${new.media}|ring:${new.ring}|alarm:${new.alarm}|ringer:${ringerName(new.ringer)}",
            )
        }
        if (old.charging != new.charging) {
            RavenOfficeBarService.signal(context, "POWER", if (new.charging) "charging:${new.battery}%" else "unplugged:${new.battery}%")
        }
        val crossedLow = old.battery >= 20 && new.battery in 0..19
        val recoveredLow = old.battery in 0..19 && new.battery >= 20
        if (crossedLow || recoveredLow) {
            RavenOfficeBarService.signal(context, "BATTERY", "${if (crossedLow) "low" else "recovered"}:${new.battery}%")
        }

        // Media events are emitted by the single callback/fallback owner above.
    }

    private fun snapshot(context: Context, mediaReport: RavenMediaSessionSenseOS.Snapshot): Snapshot {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val batteryIntent = try { context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) } catch (_: Throwable) { null }
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val battery = if (level < 0 || scale <= 0) -1 else ((level * 100f) / scale).toInt().coerceIn(0, 100)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        return Snapshot(
            music = audio.isMusicActive,
            media = percent(audio, AudioManager.STREAM_MUSIC),
            ring = percent(audio, AudioManager.STREAM_RING),
            alarm = percent(audio, AudioManager.STREAM_ALARM),
            ringer = audio.ringerMode,
            battery = battery,
            charging = charging,
            mediaSession = mediaReport,
        )
    }

    private fun percent(audio: AudioManager, stream: Int): Int = try {
        val max = audio.getStreamMaxVolume(stream).coerceAtLeast(1)
        ((audio.getStreamVolume(stream) * 100f) / max).toInt().coerceIn(0, 100)
    } catch (_: Throwable) { -1 }

    private fun ringerName(mode: Int): String = when (mode) {
        AudioManager.RINGER_MODE_SILENT -> "silent"
        AudioManager.RINGER_MODE_VIBRATE -> "vibrate"
        else -> "normal"
    }

    private fun interval(mode: RavenHauntMode): Long = when (mode) {
        RavenHauntMode.CALM -> 15_000L
        RavenHauntMode.LIVED_IN -> 8_000L
        RavenHauntMode.HAUNTED -> 5_000L
        RavenHauntMode.FERAL -> 3_000L
        RavenHauntMode.APOCALYPSE -> 2_000L
    }
}
