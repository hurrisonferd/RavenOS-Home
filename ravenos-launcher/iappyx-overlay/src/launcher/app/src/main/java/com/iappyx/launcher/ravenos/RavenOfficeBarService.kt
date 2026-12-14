package com.iappyx.launcher.ravenos

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.IBinder
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.util.concurrent.Executor
import java.util.concurrent.RejectedExecutionException
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.iappyx.launcher.R

/** Persistent user-visible RavenOS Office Bar backed by the deterministic Goblin Vision brain. */
class RavenOfficeBarService : Service() {
    private val main = Handler(Looper.getMainLooper())
    private val commentary = RavenCommentaryWorker<RavenCommentaryProvider.Request, RavenCommentaryProvider.Proposal>(
        Executor { task -> if (!main.post(task)) throw RejectedExecutionException() },
        { SystemClock.elapsedRealtime() },
    )
    private var presentationEpoch = 0L
    private var fallback: Runnable? = null
    private var foregroundPosted = false

    private fun publishForeground(notification: android.app.Notification) {
        startForeground(NOTIFICATION_ID, notification)
        foregroundPosted = true
    }

    private fun invalidateCommentary() {
        presentationEpoch++
        fallback?.let(main::removeCallbacks)
        fallback = null
        commentary.invalidate()
    }
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        RavenScreenMonitor.start(this)
        RavenKyuOverlay.reconcile(this)
    }

    override fun onDestroy() {
        RavenSitcomDirectorOS.clear()
        RavenMetaSceneOS.clearPostedBit()
        invalidateCommentary()
        commentary.close()
        RavenScreenMonitor.stop(this)
        RavenFollowMeOverlay.hide()
        RavenGoblinVisionOverlay.hide()
        RavenHomeAura.hide()
        RavenHomeWhisper.hide()
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val action = intent?.action
        invalidateCommentary()

        if (action == ACTION_DISABLE) {
            RavenMetaSceneOS.clearPostedBit()
            prefs.edit().putBoolean(KEY_ENABLED, false).putBoolean(KEY_EXPLICIT_DISABLED, true).apply()
            val stateAt = RavenOfficeStateStore.read(this)?.updatedAt ?: 0L
            RavenSurfaceIntegrity.mark(this, RavenSurfaceIntegrity.OFFICE_BAR, "INACTIVE", stateAt, "explicit_sleep")
            RavenFollowMeOverlay.hide()
            RavenGoblinVisionOverlay.hide()
            RavenHomeAura.hide()
            RavenHomeWhisper.hide()
            stopForeground(STOP_FOREGROUND_REMOVE)
            foregroundPosted = false
            stopSelf()
            return START_NOT_STICKY
        }

        if (action == ACTION_SIGNAL && prefs.getBoolean(KEY_EXPLICIT_DISABLED, false)) return START_NOT_STICKY

        when (action) {
            ACTION_ENABLE -> prefs.edit().putBoolean(KEY_ENABLED, true).putBoolean(KEY_EXPLICIT_DISABLED, false).apply()
            ACTION_RESTORE -> {
                if (!prefs.getBoolean(KEY_ENABLED, false)) return START_NOT_STICKY
                val reason = intent.getStringExtra(EXTRA_DETAIL).orEmpty()
                if (reason.isNotBlank()) prefs.edit().putString(KEY_DETAIL, "restored:$reason").apply()
            }
            ACTION_SIGNAL -> prefs.edit()
                .putBoolean(KEY_ENABLED, true)
                .putString(KEY_SIGNAL, intent.getStringExtra(EXTRA_SIGNAL) ?: "HOME")
                .putString(KEY_DETAIL, intent.getStringExtra(EXTRA_DETAIL) ?: "")
                .apply()
            ACTION_PIN -> {
                val requested = intent.getStringExtra(EXTRA_OWNER)
                val member = RavenOfficeRegistry.member(requested)
                if (member?.routable == true) {
                    prefs.edit().putBoolean(KEY_ENABLED, true).putBoolean(KEY_EXPLICIT_DISABLED, false)
                        .putString(KEY_MANUAL_OWNER, member.id).putBoolean(KEY_QUIET, false).apply()
                }
            }
            ACTION_NEXT -> {
                val signal = prefs.getString(KEY_SIGNAL, "HOME") ?: "HOME"
                val detail = prefs.getString(KEY_DETAIL, "") ?: ""
                val current = RavenOfficeRegistry.route(signal, detail, prefs.getString(KEY_MANUAL_OWNER, null))
                val list = RavenOfficeRegistry.routableMembers
                if (list.isNotEmpty()) {
                    val idx = list.indexOfFirst { it.id == current.id }.let { if (it < 0) 0 else it }
                    val next = list[(idx + 1) % list.size]
                    prefs.edit().putBoolean(KEY_ENABLED, true).putBoolean(KEY_EXPLICIT_DISABLED, false)
                        .putString(KEY_MANUAL_OWNER, next.id).putBoolean(KEY_QUIET, false).apply()
                }
            }
            ACTION_AUTO -> prefs.edit().putBoolean(KEY_ENABLED, true).putBoolean(KEY_EXPLICIT_DISABLED, false)
                .remove(KEY_MANUAL_OWNER).putBoolean(KEY_QUIET, false).apply()
            ACTION_QUIET -> prefs.edit().putBoolean(KEY_ENABLED, true).putBoolean(KEY_EXPLICIT_DISABLED, false)
                .putBoolean(KEY_QUIET, !prefs.getBoolean(KEY_QUIET, false)).apply()
            ACTION_HAUNT_CYCLE -> {
                val next = RavenHauntModeStore.cycle(this)
                prefs.edit().putBoolean(KEY_ENABLED, true).putBoolean(KEY_EXPLICIT_DISABLED, false)
                    .putString(KEY_DETAIL, "haunt:${next.label}").apply()
            }
        }

        if (!prefs.getBoolean(KEY_ENABLED, false)) return START_NOT_STICKY
        dispatchCommentary(action == ACTION_SIGNAL)
        return START_STICKY
    }

    private fun dispatchCommentary(freshSignal: Boolean) {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val signal = prefs.getString(KEY_SIGNAL, "HOME") ?: "HOME"
        val detail = prefs.getString(KEY_DETAIL, "") ?: ""
        val manual = prefs.getString(KEY_MANUAL_OWNER, null)
        val quiet = prefs.getBoolean(KEY_QUIET, false)
        val hauntMode = RavenHauntModeStore.get(this)

        val quietGeneration = RavenInterruptibilityOS.sessionQuietGeneration()
        val brain = RavenGoblinBrain.react(
            context = this,
            signal = signal,
            detail = detail,
            manualOwner = manual,
            quiet = quiet,
            hauntMode = hauntMode,
            record = false,
            freshSignal = freshSignal && getSystemService(android.app.KeyguardManager::class.java)?.isKeyguardLocked == false &&
                getSystemService(android.os.PowerManager::class.java)?.isInteractive == true,
        )
        val member = brain.member
        val reaction = brain.packet
        // Keep the foreground-service notification alive without publishing rejected evidence.
        if (reaction.occurrence <= 0) {
            publishForeground(buildNotification(member, reaction, "NONE", "", manual,
                quiet, hauntMode, provisional = true))
            return
        }
        val epoch = presentationEpoch
        fun settle(candidate: RavenReactionPacket) {
            if (epoch != presentationEpoch || !isEnabled(this)) return
            val joinedStillEligible = if (candidate.dialogueFamily != "META_ATTRIBUTED_SCENE_JOIN") true else {
                val latest = RavenMarkerBus.recent(this,64).lastOrNull()
                RavenMetaSceneOS.joinStillEligible(latest?.key,latest?.id == candidate.markerId,
                    mediaPermitted = latest?.key in setOf("APP_ENTER","HOME_ENTER") &&
                        RavenMediaSessionSenseOS.canUseAmbientReport(this),
                    motionPermitted = latest?.key == "SCREEN_VISUAL" &&
                        RavenScreenWatchService.canReadPreview())
            }
            val voiceStillEligible = when (candidate.dialogueFamily) {
                "META_ATTRIBUTED_LIVE_MEDIA" -> candidate.liveMediaTitle != null &&
                    RavenMarkerBus.recent(this,64).lastOrNull()?.id == candidate.markerId &&
                    RavenMediaSessionSenseOS.ambientPlayingTitle(this) == candidate.liveMediaTitle
                "META_ATTRIBUTED_EYE_TOPIC" -> RavenMarkerBus.recent(this,64).lastOrNull()?.id == candidate.markerId &&
                    RavenScreenWatchService.eligibleTopic(candidate.detail) != null
                "META_ATTRIBUTED_ALERT" -> RavenHauntModeStore.get(this).notificationRouting && !quiet
                "META_ATTRIBUTED_SWITCH" -> RavenHauntModeStore.get(this).foregroundRouting && !quiet
                "META_ATTRIBUTED_MOTION", "META_ATTRIBUTED_EYE_VOICE" -> RavenMarkerBus.recent(this,64).lastOrNull()?.id == candidate.markerId &&
                    RavenScreenWatchService.canReadPreview()
                else -> true
            }
            val eligible = if (joinedStillEligible && voiceStillEligible && RavenInterruptibilityOS.canPostAmbient(quietGeneration)) candidate else
                candidate.copy(dialogue = "", authorNote = "", dialogueFamily = "SILENCE", interruptible = false,
                    secondaryOwner = null, secondaryDialogue = "", lootGene = "", lootReceiver = "", lootEvent = "")
            val filtered = RavenMetaSceneOS.filterRetiredPost(eligible.owner, eligible.dialogueFamily,
                eligible.detail, eligible.dialogue)
            val packet = if (filtered == eligible.dialogue) eligible else
                eligible.copy(dialogue = filtered, authorNote = filtered, secondaryOwner = null,
                    secondaryDialogue = "", lootGene = "", lootReceiver = "", lootEvent = "")
            invalidateCommentary()
            val marker = RavenMarkerBus.recent(this, 96).singleOrNull { it.id == packet.markerId }
            val ambient = packet.dialogue.isNotBlank()
            val posted = marker != null && RavenInterruptibilityOS.postOnce(this, marker,
                quietGeneration, System.currentTimeMillis(), ambient, ambient && packet.interruptible) {
                publishForeground(buildNotification(member, packet, signal, detail, manual, quiet, hauntMode))
            }
            if (!posted) {
                // A new foreground service still needs a neutral control notification.
                if (!foregroundPosted) publishForeground(buildNotification(member, reaction, "NONE", "", manual,
                    quiet, hauntMode, provisional = true))
                return
            }
            RavenEvidenceBoard.record(this, packet)
            settleSurface(member, packet, signal, detail, manual, quiet, hauntMode)
            RavenMetaSceneOS.notePostedBit(packet.markerId, packet.owner, packet.dialogueFamily,
                packet.detail, packet.dialogue, android.os.SystemClock.elapsedRealtime())
            val postedMarker = requireNotNull(marker)
            RavenMetaSceneOS.noteAppPost(postedMarker.key, packet.dialogueFamily,
                freshSignal && packet.sourceTrusted && !quiet && ambient && packet.interruptible)
            RavenGoblinBrain.settlePostedCast(this, packet, manual, quiet, postedMarker)
            RavenKyuOverlay.posted(postedMarker.key, postedMarker.tags, packet.visualState,
                "APP_SWITCH_BURST" in packet.complexTags, packet.sourceTrusted, quiet,
                packet.interruptible && packet.dialogue.isNotBlank())
            RavenOfficeStateStore.read(this)?.let { snapshot ->
                RavenSurfaceIntegrity.mark(this, RavenSurfaceIntegrity.OFFICE_BAR, "POSTED", snapshot.updatedAt, "foreground_notification")
            }
        }

        // Disabled by default; keep the proven deterministic fallback without an extra wait.
        val provider = RavenCommentaryProvider.snapshot()
        if (provider == null || quiet || !reaction.interruptible ||
            reaction.dialogueFamily.startsWith("META_ATTRIBUTED_") ||
            !reaction.sourceTrusted || signal.uppercase() !in setOf("MEDIA_SESSION", "MEDIA", "MUSIC", "HOME", "ROOM", "APP_LAUNCH")) {
            settle(reaction)
            return
        }

        // Read live coarse sensors, not commentary history. Unknown stays unknown.
        // No raw screen, notification body, event detail, or continuity is passed to this seam.
        val interactive = try { getSystemService(android.os.PowerManager::class.java)?.isInteractive }
            catch (_: Exception) { null }
        val audioActive = try { getSystemService(android.media.AudioManager::class.java)?.isMusicActive }
            catch (_: Exception) { null }
        val motion = if (interactive == true) RavenScreenWatchService.latestMotion(this) else null
        val scene = RavenCommentaryContext.fromSensors(interactive, audioActive, motion)
        val request = RavenCommentaryProvider.Request(member.id, signal.uppercase(), member.lane,
            RavenCommentaryContext.notes(member.id, member.signatureNotes), scene)
        // Keep the existing controls and custom surface while waiting, without committing dialogue.
        publishForeground(buildNotification(member, reaction, signal, detail, manual,
            quiet, hauntMode, provisional = true))
        val submitted = commentary.submit(request, 3_000L, { input ->
            if (RavenCommentaryProvider.isCurrent(provider)) provider.model.infer(input) else null
        }) { proposal ->
            val text = RavenCommentaryProvider.accept(request, proposal)
            val stillInstalled = RavenCommentaryProvider.isCurrent(provider)
            settle(if (text != null && stillInstalled) reaction.copy(dialogue = text,
                authorNote = if (text.isEmpty()) "" else reaction.authorNote,
                dialogueFamily = if (text.isEmpty()) "LOCAL_MODEL_SILENCE" else "LOCAL_MODEL_PROPOSAL",
                updatedAt = System.currentTimeMillis(), secondaryOwner = null, secondaryDialogue = "",
                lootGene = "", lootReceiver = "", lootEvent = "") else reaction)
        }
        if (!submitted) { settle(reaction); return }
        val timeout = Runnable { settle(reaction) }
        fallback = timeout
        if (!main.postDelayed(timeout, 3_000L)) settle(reaction)
    }

    private fun settleSurface(member: RavenOfficeMember, reaction: RavenReactionPacket,
        signal: String, detail: String, manual: String?, quiet: Boolean, hauntMode: RavenHauntMode) {
        val body = reaction.dialogue.trim()
        RavenReactionStateStore.write(this, reaction)
        RavenOfficeStateStore.write(
            this,
            member = member,
            signal = signal,
            detail = detail,
            note = body,
            hauntMode = hauntMode,
            manual = manual != null,
            quiet = quiet,
        )
        if (body.isNotBlank()) {
            RavenOfficeTraceStore.record(
                this,
                member,
                signal,
                detail,
                body,
                hauntMode,
            )
        }

        RavenHomeAura.render(member, hauntMode)
        RavenHomeWhisper.render(member, body, signal, detail, hauntMode)
        RavenFollowMeOverlay.hide()
        RavenGoblinVisionOverlay.renderReaction(this, reaction, hauntMode)
    }

    private fun buildNotification(
        member: RavenOfficeMember, reaction: RavenReactionPacket, signal: String,
        detail: String, manual: String?, quiet: Boolean, hauntMode: RavenHauntMode,
        provisional: Boolean = false,
    ): android.app.Notification {
        // Silence is a valid deterministic result. Never manufacture "X is watching" filler.
        val body = reaction.dialogue.trim()
        val notificationBody = if (reaction.occurrence <= 0) "Resident ready · waiting"
            else if (provisional) "Resident ready · composing"
            else body.ifBlank { "👁 resident · waiting for a phone moment worth commenting on" }

        val openHome = PendingIntent.getActivity(
            this,
            10,
            Intent(this, RavenHomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val next = serviceAction(ACTION_NEXT, 11)
        val auto = serviceAction(ACTION_AUTO, 12)
        val quietAction = serviceAction(ACTION_QUIET, 13)
        val haunt = serviceAction(ACTION_HAUNT_CYCLE, 14)

        val title = reaction.ownerLine
        val glyph = RavenEmployeePresentation.signalGlyph(signal, detail)
        val contextLine = listOfNotNull(
            glyph.takeIf { it.isNotBlank() },
            shortContext(signal),
        ).joinToString("  ")

        val custom = RemoteViews(packageName, R.layout.ravenos_office_bar).apply {
            val textColor = contrastText(reaction.accent)
            val secondary = if (textColor == Color.BLACK) 0xCC000000.toInt() else 0xDDFFFFFF.toInt()
            setInt(R.id.raven_office_root, "setBackgroundColor", reaction.accent)
            setTextViewText(R.id.raven_office_owner, title)
            setTextViewText(R.id.raven_office_note, notificationBody)
            setTextViewText(R.id.raven_office_context, contextLine)
            setTextColor(R.id.raven_office_owner, textColor)
            setTextColor(R.id.raven_office_note, textColor)
            setTextColor(R.id.raven_office_context, secondary)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(notificationBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notificationBody))
            .setCustomContentView(custom)
            .setCustomBigContentView(custom)
            .setColor(reaction.accent)
            .setColorized(true)
            .setContentIntent(openHome)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .addAction(0, "NEXT", next)
            .addAction(0, "AUTO", auto)
            .addAction(0, if (quiet) "WAKE" else "QUIET", quietAction)
            .addAction(0, "HAUNT", haunt)
            .build()
    }

    private fun shortContext(signal: String): String = when (signal.trim().uppercase()) {
        "SCREEN_VISUAL" -> "screen moved"
        "MEDIA_SESSION", "MEDIA_ACTIVE", "MEDIA_IDLE" -> "media"
        "NOTIFICATION", "NOTIFICATION_POSTED", "NOTIFICATION_REMOVED" -> "notification"
        "FOREGROUND_APP", "FOREGROUND_USAGE" -> "foreground"
        "FOREGROUND_WINDOW" -> "window"
        "HOME", "HOME_ENTER" -> "home"
        else -> signal.replace('_', ' ').lowercase().take(28)
    }

    private fun contrastText(color: Int): Int {
        val perceived = (Color.red(color) * 299 + Color.green(color) * 587 + Color.blue(color) * 114) / 1000
        return if (perceived >= 175) Color.BLACK else Color.WHITE
    }

    private fun serviceAction(action: String, requestCode: Int): PendingIntent = PendingIntent.getService(
        this,
        requestCode,
        Intent(this, RavenOfficeBarService::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(CHANNEL_ID, "RavenOS Office Bar", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Adaptive deterministic Goblin Vision office presence"
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val PREFS = "ravenos_office_bar_v1"
        private const val KEY_SIGNAL = "signal"
        private const val KEY_DETAIL = "detail"
        private const val KEY_MANUAL_OWNER = "manual_owner"
        private const val KEY_QUIET = "quiet"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_EXPLICIT_DISABLED = "explicit_disabled"
        private const val EXTRA_SIGNAL = "signal"
        private const val EXTRA_DETAIL = "detail"
        private const val EXTRA_OWNER = "owner"

        const val CHANNEL_ID = "ravenos_office_bar"
        const val NOTIFICATION_ID = 0x524156
        const val ACTION_SIGNAL = "com.ravenos.launcher.office.SIGNAL"
        const val ACTION_PIN = "com.ravenos.launcher.office.PIN"
        const val ACTION_NEXT = "com.ravenos.launcher.office.NEXT"
        const val ACTION_AUTO = "com.ravenos.launcher.office.AUTO"
        const val ACTION_QUIET = "com.ravenos.launcher.office.QUIET"
        const val ACTION_ENABLE = "com.ravenos.launcher.office.ENABLE"
        const val ACTION_DISABLE = "com.ravenos.launcher.office.DISABLE"
        const val ACTION_RESTORE = "com.ravenos.launcher.office.RESTORE"
        const val ACTION_HAUNT_CYCLE = "com.ravenos.launcher.office.HAUNT_CYCLE"

        // Local visual roaming shares quiet policy, not media permission or playback authority.
        internal fun canPresentChibiRoam(context: Context): Boolean =
            !context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_QUIET, false) &&
                RavenInterruptibilityOS.canPostAmbient(RavenInterruptibilityOS.sessionQuietGeneration())

        internal fun canReactToMusic(context: Context): Boolean =
            isEnabled(context) && !context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_QUIET,false) &&
                RavenInterruptibilityOS.canPostAmbient(RavenInterruptibilityOS.sessionQuietGeneration()) &&
                RavenMediaSessionSenseOS.canUseAmbientReport(context)

        fun isEnabled(context: Context): Boolean = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)

        fun signal(context: Context, signal: String, detail: String = "") {
            val mode = RavenHauntModeStore.get(context)
            val normalizedSignal = signal.trim().uppercase()
            when (normalizedSignal) {
                "FOREGROUND_APP", "FOREGROUND_USAGE", "FOREGROUND_WINDOW" -> if (!mode.foregroundRouting) return
                "NOTIFICATION" -> if (!mode.notificationRouting) return
            }
            val enriched = enrichDetail(context, normalizedSignal, detail)
            if (!RavenOfficeGovernor.accept(context, normalizedSignal, enriched, mode)) return
            start(context, Intent(context, RavenOfficeBarService::class.java)
                .setAction(ACTION_SIGNAL).putExtra(EXTRA_SIGNAL, signal).putExtra(EXTRA_DETAIL, enriched))
        }

        fun pin(context: Context, owner: String) = start(context, Intent(context, RavenOfficeBarService::class.java)
            .setAction(ACTION_PIN).putExtra(EXTRA_OWNER, owner))
        fun next(context: Context) = start(context, Intent(context, RavenOfficeBarService::class.java).setAction(ACTION_NEXT))
        fun auto(context: Context) = start(context, Intent(context, RavenOfficeBarService::class.java).setAction(ACTION_AUTO))
        fun toggleQuiet(context: Context) = start(context, Intent(context, RavenOfficeBarService::class.java).setAction(ACTION_QUIET))
        fun enable(context: Context) = start(context, Intent(context, RavenOfficeBarService::class.java).setAction(ACTION_ENABLE))
        fun disable(context: Context) = start(context, Intent(context, RavenOfficeBarService::class.java).setAction(ACTION_DISABLE))
        fun cycleHaunt(context: Context) = start(context, Intent(context, RavenOfficeBarService::class.java).setAction(ACTION_HAUNT_CYCLE))
        fun setHaunt(context: Context, mode: RavenHauntMode) {
            RavenHauntModeStore.set(context, mode)
            enable(context)
            signal(context, "SYSTEM_DECK", "haunt:${mode.label}")
        }
        fun restore(context: Context, reason: String) = start(context, Intent(context, RavenOfficeBarService::class.java)
            .setAction(ACTION_RESTORE).putExtra(EXTRA_DETAIL, reason))

        private fun enrichDetail(context: Context, signal: String, detail: String): String {
            if (signal !in setOf("APP_LAUNCH", "FOREGROUND_APP", "FOREGROUND_USAGE", "FOREGROUND_WINDOW", "NOTIFICATION")) return detail
            val marker = "package:"
            val start = detail.indexOf(marker)
            if (start < 0) return detail
            val pkg = detail.substring(start + marker.length).substringBefore('|').trim()
            if (pkg.isBlank() || detail.contains("app:")) return detail
            return try {
                val info = context.packageManager.getApplicationInfo(pkg, 0)
                val label = context.packageManager.getApplicationLabel(info).toString().trim()
                if (label.isBlank()) detail else "app:${label.take(80)}|$detail"
            } catch (_: Throwable) { detail }
        }

        private fun start(context: Context, intent: Intent) {
            try { ContextCompat.startForegroundService(context, intent) } catch (_: Throwable) {}
        }
    }
}
