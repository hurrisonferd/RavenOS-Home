package com.iappyx.launcher.ravenos

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.os.SystemClock
import android.os.PowerManager
import android.view.WindowManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.iappyx.launcher.R
import kotlin.math.abs

/**
 * Owner-armed Goblin Eye; Android owns selected-app consent.
 *
 * Raw frames stay in memory and are immediately discarded. The default analyzer emits coarse
 * deterministic visual deltas. Ask takes one fresh in-memory frame, never sends it to Office Bar.
 * All capture lifecycle transitions and frame acceptance run on the main looper.
 */
class RavenScreenWatchService : Service() {
    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private val main = Handler(android.os.Looper.getMainLooper())
    private var snapshotCallback: ((Bitmap?, String) -> Unit)? = null
    private var snapshotTimeout: Runnable? = null
    @Volatile private var contentVisible = false
    private data class Motion(val percent: Int, val elapsed: Long)
    @Volatile private var currentMotion: Motion? = null
    private var screenReceiverRegistered = false
    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) stopInternal(explicit = false, systemStop = true)
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        active = false
        getSharedPreferences("ravenos_screen_watch_v1", Context.MODE_PRIVATE).edit().remove("active").apply()
        RavenGoblinReadOS.clearLegacyReading(this)
        ContextCompat.registerReceiver(this, screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF), ContextCompat.RECEIVER_NOT_EXPORTED)
        screenReceiverRegistered = true
    }

    private fun unlocked(): Boolean =
        getSystemService(PowerManager::class.java)?.isInteractive == true &&
            getSystemService(KeyguardManager::class.java)?.isDeviceLocked == false
    private var semanticTopics = false
    private var topicBusy = false
    private var topicEpoch = 0L
    private var lastTopicAt = -30_000L
    private var lastTopic: String? = null
    private data class TopicSample(val epoch: Long, val topic: String, val at: Long)
    private var currentTopic: TopicSample? = null
    private var lastSample: IntArray? = null
    private var scratchSamples = IntArray(256)
    private var stableSamples = 0
    private var lastHash: Long = 0L
    private fun resetVisualSamples() {
        topicEpoch++
        currentTopic = null
        lastTopic = null
        lastSample?.fill(0)
        lastSample = null
        scratchSamples.fill(0)
        stableSamples = 0
        lastHash = 0L
        lastAnalyzeAt = 0L
        ignoreFrames = 0
    }
    private var lastAnalyzeAt = 0L
    private var lastEmitAt = 0L
    private var ignoreFrames = 0
    @Volatile private var stopping = false

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onCapturedContentVisibilityChanged(isVisible: Boolean) {
            currentMotion = null
            contentVisible = isVisible
            if (!isVisible) {
                updateEyeStatus("Selected app hidden · capture paused")
                cancelSnapshot("Selected content is not visible")
                RavenGoblinVisionOverlay.clearScreenPreview(this@RavenScreenWatchService)
                resetVisualSamples()
            } else if (active) {
                resetVisualSamples()
                updateEyeStatus("Waiting for permitted pixels")
            }
        }

        override fun onCapturedContentResize(width: Int, height: Int) {
            if (!stopping && virtualDisplay != null && width > 0 && height > 0) {
                currentMotion = null
                cancelSnapshot("Screen size changed; ask again")
                RavenGoblinVisionOverlay.clearScreenPreview(this@RavenScreenWatchService)
                try {
                    val old = reader
                    val next = makeReader(width, height)
                    reader = next
                    virtualDisplay?.resize(next.width, next.height, resources.displayMetrics.densityDpi)
                    virtualDisplay?.surface = next.surface
                    old?.setOnImageAvailableListener(null, null)
                    old?.close()
                    resetVisualSamples()
                    updateEyeStatus("Screen resized · waiting for pixels")
                } catch (_: Exception) {
                    stopInternal(explicit = false)
                }
            }
        }

        override fun onStop() {
            if (stopping) return
            stopInternal(explicit = false, stopProjection = false, systemStop = true)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopInternal(explicit = true)
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val code = intent.getIntExtra(EXTRA_RESULT_CODE, Int.MIN_VALUE)
                val data = intent.intentExtra(EXTRA_RESULT_DATA)
                if (projection != null) return START_NOT_STICKY
                if (data == null || code != android.app.Activity.RESULT_OK || !unlocked()) {
                    stopInternal(explicit = false)
                    return START_NOT_STICKY
                }
                stopping = false
                semanticTopics = intent.getBooleanExtra(EXTRA_SEMANTIC_TOPICS, false)
                try { startProjection(code, data) } catch (_: Exception) { stopInternal(explicit = false) }
            }
        }
        if (projection == null) stopSelf()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopInternal(explicit = false)
        if (screenReceiverRegistered) { unregisterReceiver(screenOff); screenReceiverRegistered = false }
        if (instance === this) instance = null
        super.onDestroy()
    }

    private fun startProjection(resultCode: Int, data: Intent) {
        ensureChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val manager = getSystemService(MediaProjectionManager::class.java) ?: run {
            stopInternal(explicit = false)
            return
        }
        val p = try { manager.getMediaProjection(resultCode, data) } catch (_: Throwable) { null } ?: run {
            stopInternal(explicit = false)
            return
        }
        projection = p
        p.registerCallback(projectionCallback, Handler(mainLooper))

        val metrics = resources.displayMetrics
        val bounds = if (Build.VERSION.SDK_INT >= 30) getSystemService(WindowManager::class.java)?.maximumWindowMetrics?.bounds else null
        val imageReader = makeReader(bounds?.width() ?: metrics.widthPixels, bounds?.height() ?: metrics.heightPixels)
        reader = imageReader
        val width = imageReader.width
        val height = imageReader.height
        // Android 14+ reports selected content visibility; until then fail closed for Ask.
        contentVisible = Build.VERSION.SDK_INT < 34

        virtualDisplay = try {
            p.createVirtualDisplay(
                "RavenOS-GoblinEye",
                width,
                height,
                metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader.surface,
                null,
                main,
            )
        } catch (_: Throwable) {
            null
        }
        if (virtualDisplay == null) {
            stopInternal(explicit = false)
            return
        }
        active = true
        updateEyeStatus("Capture started · waiting for permitted pixels")
        RavenOfficeBarService.signal(
            this,
            "SCREEN_VISUAL",
            "state:armed|size:${width}x$height|goblin_read:${RavenGoblinReadOS.isEnabled(this)}|raw_persist:false|cloud:false",
        )
    }

    private fun makeReader(sourceWidth: Int, sourceHeight: Int): ImageReader {
        val (width, height) = RavenOrbPresentation.captureSize(sourceWidth.coerceAtLeast(1), sourceHeight.coerceAtLeast(1))
        return ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2).apply {
            setOnImageAvailableListener({ source ->
                val image = try { source.acquireLatestImage() } catch (_: Exception) { null } ?: return@setOnImageAvailableListener
                try {
                    if (stopping || !active || reader !== source) return@setOnImageAvailableListener
                    if (!unlocked()) {
                        main.post { stopInternal(explicit = false, systemStop = true) }
                        return@setOnImageAvailableListener
                    }
                    if (!contentVisible) return@setOnImageAvailableListener
                    val callback = snapshotCallback
                    if (callback != null) {
                        snapshotCallback = null
                        snapshotTimeout?.let(main::removeCallbacks)
                        snapshotTimeout = null
                        val bitmap = snapshotBitmap(image)
                        if (bitmap == null || blank(bitmap)) {
                            bitmap?.recycle()
                            callback(null, "Blank or unavailable screen; nothing shared")
                        } else {
                            callback(bitmap, "")
                        }
                    }
                    analyze(image)
                } finally { image.close() }
            }, main)
        }
    }

    private fun blank(bitmap: Bitmap): Boolean {
        var low = 255
        var high = 0
        for (y in 0 until 12) for (x in 0 until 12) {
            val p = bitmap.getPixel((x * bitmap.width / 12).coerceAtMost(bitmap.width - 1), (y * bitmap.height / 12).coerceAtMost(bitmap.height - 1))
            val l = (android.graphics.Color.red(p) + android.graphics.Color.green(p) + android.graphics.Color.blue(p)) / 3
            low = minOf(low, l)
            high = maxOf(high, l)
        }
        return high < 8 || high - low < 3
    }

    private fun cancelSnapshot(reason: String) {
        snapshotTimeout?.let(main::removeCallbacks)
        snapshotTimeout = null
        val callback = snapshotCallback
        snapshotCallback = null
        callback?.invoke(null, reason)
    }

    private fun queueSnapshot(callback: (Bitmap?, String) -> Unit) {
        if (!active || stopping || !contentVisible || !unlocked()) {
            callback(null, "Goblin Eye is stopped, locked or selected content is hidden")
            return
        }
        if (snapshotCallback != null) {
            callback(null, "A screen request is already pending")
            return
        }
        snapshotCallback = callback
        val timeout = Runnable { cancelSnapshot("No fresh permitted frame; try again") }
        snapshotTimeout = timeout
        main.postDelayed(timeout, 5_000L)
    }

    private fun updateEyeStatus(value: String) {
        if (eyeStatus == value) return
        eyeStatus = value
        RavenGoblinVisionOverlay.refreshEye(this)
    }

    private fun analyze(image: Image) {
        if (stopping) return
        val now = SystemClock.elapsedRealtime()
        val power = getSystemService(android.os.PowerManager::class.java)
        val constrained = power == null || power.isPowerSaveMode ||
            (android.os.Build.VERSION.SDK_INT >= 29 &&
                power.currentThermalStatus >= android.os.PowerManager.THERMAL_STATUS_MODERATE)
        val interval = RavenOrbPresentation.captureIntervalMs(RavenHauntModeStore.get(this).name, constrained,stableSamples)
        if (now - lastAnalyzeAt < interval) return
        lastAnalyzeAt = now
        if (ignoreFrames > 0) {
            ignoreFrames--
            return
        }
        val plane = image.planes.firstOrNull() ?: return
        val buffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        if (pixelStride <= 0 || rowStride <= 0) return

        val grid = 16
        val samples = scratchSamples
        var sumLum = 0L
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var idx = 0
        for (gy in 0 until grid) {
            val y = ((gy + 0.5f) * image.height / grid).toInt().coerceIn(0, image.height - 1)
            for (gx in 0 until grid) {
                val x = ((gx + 0.5f) * image.width / grid).toInt().coerceIn(0, image.width - 1)
                val offset = y * rowStride + x * pixelStride
                if (offset + 2 >= buffer.limit()) continue
                val r = buffer.get(offset).toInt() and 0xFF
                val g = buffer.get(offset + 1).toInt() and 0xFF
                val b = buffer.get(offset + 2).toInt() and 0xFF
                val lum = (r * 299 + g * 587 + b * 114) / 1000
                samples[idx++] = lum
                sumLum += lum
                sumR += r
                sumG += g
                sumB += b
            }
        }
        // An incomplete grid cannot be aligned with a prior grid.
        if (idx != grid * grid) {
            currentMotion = null
            resetVisualSamples()
            lastAnalyzeAt = now // do not busy-loop over an unavailable view
            return
        }
        // Uniform frames are ambiguous (blank, protected, or a legitimately plain view).
        // Never claim a protected or blank frame is readable.
        var low = 255
        var high = 0
        for (i in 0 until idx) {
            low = minOf(low, samples[i])
            high = maxOf(high, samples[i])
        }
        if (high < 8 || high - low < 3) {
            currentMotion = null
            resetVisualSamples()
            lastAnalyzeAt = now // retain the analyzer throttle on uniform frames
            updateEyeStatus("Blank or uniform view · no readable pixels established")
            return
        }
        if (lastSample == null) updateEyeStatus("Receiving permitted pixels · local only")
        val avg = (sumLum / idx).toInt()
        val rgb = Triple((sumR / idx).toInt(), (sumG / idx).toInt(), (sumB / idx).toInt())
        val hash = perceptualHash(samples, idx, avg)
        val prior = lastSample
        if (prior != null) {
            val n = minOf(prior.size, samples.size, idx)
            var changed = 0
            var deltaSum = 0L
            for (i in 0 until n) {
                val d = abs(samples[i] - prior[i])
                deltaSum += d
                if (d >= 26) changed++
            }
            val motion = changed * 100 / n.coerceAtLeast(1)
            // Current capture truth is independent of the Office commentary governor.
            currentMotion = Motion(motion, SystemClock.elapsedRealtime())
            val delta = (deltaSum / n.coerceAtLeast(1)).toInt()
            val hashDistance = java.lang.Long.bitCount(hash xor lastHash)
            val meaningful = motion >= 18 || delta >= 20 || hashDistance >= 22
            if (meaningful) { topicEpoch++; currentTopic = null }
            stableSamples = if (meaningful) 0 else (stableSamples + 1).coerceAtMost(3)
            if (meaningful && now - lastEmitAt >= 3000L) {
                lastEmitAt = now
                ignoreFrames = 2
                updateEyeStatus("Screen changed · local pixels only")
                val detail = "state:changed|motion:$motion|delta:$delta|hash_distance:$hashDistance|luma:$avg|rgb:${hex(rgb)}|raw_persist:false|cloud:false"
                val requested = semanticTopics && !constrained && !topicBusy &&
                    now - lastTopicAt >= 15_000L && snapshotCallback == null &&
                    RavenOfficeBarService.isEnabled(this)
                val bitmap = if (requested) snapshotBitmap(image) else null
                if (bitmap != null && !blank(bitmap)) {
                    topicBusy = true
                    lastTopicAt = now
                    val epoch = topicEpoch
                    RavenGoblinReadOS.readAmbientTopic(bitmap) { code ->
                        main.post {
                            topicBusy = false
                            val fresh = active && !stopping && contentVisible && unlocked() && semanticTopics &&
                                instance === this@RavenScreenWatchService && epoch == topicEpoch &&
                                SystemClock.elapsedRealtime() - now in 0L..5_000L
                            if (!fresh) return@post
                            val topic = code?.takeIf { it in setOf("GOBLIN","BUILD","MUSIC","DIALOGUE","ANIMATION","GAME","SHOW") && it != lastTopic }
                            if (topic != null) {
                                lastTopic = topic
                                currentTopic = TopicSample(epoch, topic, SystemClock.elapsedRealtime())
                                RavenOfficeBarService.signal(this@RavenScreenWatchService, "SCREEN_VISUAL", "$detail|topic_sample:$epoch")
                            } else RavenOfficeBarService.signal(this@RavenScreenWatchService, "SCREEN_VISUAL", detail)
                        }
                    }
                } else {
                    bitmap?.recycle()
                    RavenOfficeBarService.signal(this, "SCREEN_VISUAL", detail)
                }
            }
        }

        lastSample = samples
        scratchSamples = prior ?: IntArray(grid * grid)
        lastHash = hash
    }

    private fun snapshotBitmap(image: Image): Bitmap? {
        val plane = image.planes.firstOrNull() ?: return null
        if (plane.pixelStride != 4 || plane.rowStride < image.width * 4) return null
        var allocated: Bitmap? = null
        return try {
            val buffer = plane.buffer.duplicate()
            val w = image.width
            val h = image.height
            if (w <= 0 || h <= 0 || (h - 1L) * plane.rowStride + w * 4L > buffer.limit()) return null
            // No second full-frame IntArray. Only one ARGB output bitmap and a reusable row.
            val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            allocated = result
            val pixels = IntArray(w)
            for (y in 0 until h) {
                val offset = y * plane.rowStride
                for (x in 0 until w) {
                    val i = offset + x * 4
                    pixels[x] = android.graphics.Color.argb(255, buffer.get(i).toInt() and 255,
                        buffer.get(i + 1).toInt() and 255, buffer.get(i + 2).toInt() and 255)
                }
                result.setPixels(pixels, 0, w, 0, y, w, 1)
            }
            result
        } catch (_: Exception) {
            allocated?.recycle()
            null
        } catch (_: OutOfMemoryError) {
            allocated?.recycle()
            null
        }
    }

    private fun perceptualHash(samples: IntArray, count: Int, average: Int): Long {
        var hash = 0L
        val stride = (count / 64).coerceAtLeast(1)
        var bit = 0
        var i = 0
        while (bit < 64 && i < count) {
            if (samples[i] >= average) hash = hash or (1L shl bit)
            bit++
            i += stride
        }
        return hash
    }

    private fun hex(rgb: Triple<Int, Int, Int>): String = "%02X%02X%02X".format(rgb.first, rgb.second, rgb.third)

    private fun buildNotification(): android.app.Notification {
        val stop = PendingIntent.getService(
            this,
            1,
            Intent(this, RavenScreenWatchService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val sense = if (semanticTopics) "Local capture · optional topic commentary" else "Local capture · Ask preview only"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("👁 Goblin Eye armed")
            .setContentText("$sense · raw frames are not persisted")
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(0, "STOP EYE", stop)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "RavenOS Goblin Eye", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Owner-armed local screen-change awareness"
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            },
        )
    }

    private fun stopInternal(
        explicit: Boolean,
        stopProjection: Boolean = true,
        systemStop: Boolean = false,
    ) {
        if (stopping) return
        stopping = true
        val wasActive = projection != null || active
        active = false
        semanticTopics = false
        currentTopic = null
        currentMotion = null
        eyeStatus = "Eye stopped"
        contentVisible = false
        cancelSnapshot("Goblin Eye stopped")
        RavenGoblinVisionOverlay.clearScreenPreview(this)
        RavenGoblinReadOS.clearLegacyReading(this)
        try { reader?.setOnImageAvailableListener(null, null) } catch (_: Throwable) {}
        try { virtualDisplay?.release() } catch (_: Throwable) {}
        virtualDisplay = null
        try { reader?.close() } catch (_: Throwable) {}
        reader = null
        try { projection?.unregisterCallback(projectionCallback) } catch (_: Throwable) {}
        if (stopProjection) {
            try { projection?.stop() } catch (_: Throwable) {}
        }
        projection = null
        resetVisualSamples()
        RavenGoblinVisionOverlay.refreshEye(this)
        if (wasActive) {
            val state = when {
                explicit -> "stopped_by_raven"
                systemStop -> "stopped_by_system"
                else -> "stopped"
            }
            RavenOfficeBarService.signal(this, "SCREEN_VISUAL", "state:$state")
        }
        try { stopForeground(STOP_FOREGROUND_REMOVE) } catch (_: Throwable) {}
        stopSelf()
    }

    @Suppress("DEPRECATION")
    private fun Intent.intentExtra(name: String): Intent? = if (Build.VERSION.SDK_INT >= 33) {
        getParcelableExtra(name, Intent::class.java)
    } else {
        getParcelableExtra(name)
    }

    companion object {
        @Volatile private var instance: RavenScreenWatchService? = null
        @Volatile private var active = false
        @Volatile private var eyeStatus = "Eye stopped"
        const val CHANNEL_ID = "ravenos_goblin_eye"
        const val NOTIFICATION_ID = 0x474F42
        const val ACTION_START = "com.ravenos.launcher.screenwatch.START"
        const val ACTION_STOP = "com.ravenos.launcher.screenwatch.STOP"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        const val EXTRA_SEMANTIC_TOPICS = "semantic_topics"

        /** A fixed category in RAM, bound to the current capture generation and short lease. */
        internal fun eligibleTopic(detail: String): String? {
            val service = instance ?: return null
            if (!canReadPreview() || !service.semanticTopics) return null
            val sample = service.currentTopic ?: return null
            val epoch = detail.split('|').filter { it.startsWith("topic_sample:") }.singleOrNull()
                ?.substringAfter(':')?.toLongOrNull() ?: return null
            return sample.topic.takeIf { epoch == sample.epoch && epoch == service.topicEpoch &&
                SystemClock.elapsedRealtime() - sample.at in 0L..5_000L }
        }

        fun isActive(context: Context): Boolean = active && instance != null

        /** Local private preview eligibility; no new capture or permission. */
        fun canReadPreview(): Boolean {
            val service = instance ?: return false
            return active && !service.stopping && service.contentVisible && service.unlocked()
        }

        /** No persisted marker or previous projection can supply current motion. */
        fun latestMotion(context: Context): Int? {
            val service = instance ?: return null
            if (!active || service.stopping || !service.contentVisible || !service.unlocked()) return null
            val sample = service.currentMotion ?: return null
            val now = SystemClock.elapsedRealtime()
            return sample.percent.takeIf { it in 0..100 && now >= sample.elapsed && now - sample.elapsed <= 10_000L }
        }
        fun status(context: Context): String = if (isActive(context)) eyeStatus else "Eye stopped"

        // UI callers use the main looper. No grant, image or active state survives process death.
        fun requestSnapshot(callback: (Bitmap?, String) -> Unit) {
            val service = instance
            if (service == null) callback(null, "Goblin Eye is not running")
            else service.queueSnapshot(callback)
        }

        fun discardPendingSnapshot() {
            instance?.let { service ->
                service.snapshotTimeout?.let(service.main::removeCallbacks)
                service.snapshotTimeout = null
                service.snapshotCallback = null
            }
        }

        fun stop(context: Context) {
            val service = instance
            if (service != null) service.stopInternal(explicit = true)
            else context.stopService(Intent(context, RavenScreenWatchService::class.java))
        }
    }
}
