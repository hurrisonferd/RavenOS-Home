package com.iappyx.launcher.ravenos

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Button
import android.widget.TextView
import kotlin.math.abs

/**
 * GOBLIN VISION cross-app presentation contract.
 *
 * The Meta Goblin is a resident TYPE_APPLICATION_OVERLAY body: CHIP while idle,
 * COMMENT when a phone event earns speech, and FEED when Raven taps it. It never
 * claims secure/system surfaces Android refuses to overlay and never reads the
 * underlying app through this presentation layer.
 */
object RavenGoblinVisionOverlay {
    private const val PREFS = "ravenos_goblin_vision_v1"
    private const val KEY_X = "x"
    private const val KEY_Y = "y"

    private enum class Mode { CHIP, COMMENT, FEED }

    private var userExpanded = false

    private var wm: WindowManager? = null
    private var root: LinearLayout? = null
    private var lp: WindowManager.LayoutParams? = null
    private var statusView: TextView? = null
    private var ownerView: TextView? = null
    private var portraitView: ImageView? = null
    private var portraitOwner: String? = null
    private var orbMounted = false
    private var orbAssetUnavailable = false
    private var portraitIdle = false
    private var portraitExpression: Int? = null
    private var lastVisualState = ""
    private var expressionAtlas: Bitmap? = null
    private var expressionUnavailable = false
    private var idleMotion: Runnable? = null
    private var idleOrdinal = 0L
    private var idleHover: android.graphics.drawable.AnimatedImageDrawable? = null
    private var idlePoseActive = false
    private var noteView: TextView? = null
    private var secondaryView: TextView? = null
    private var contextView: TextView? = null
    private var askView: Button? = null
    private var stopView: Button? = null
    private var previewView: ImageView? = null
    private var previewStatus: TextView? = null
    private var previewReadView: Button? = null
    private var waitingRead = false
    private var previewInterpretView: Button? = null
    private var previewExcerpt: String? = null
    private var interpretationWorker: RavenCommentaryWorker<RavenLocalChatSession.Pending, RavenIntelligenceResult>? = null
    private var interpretationSession: RavenLocalChatSession? = null
    private var interpretationTimeout: Runnable? = null
    private var cancelView: Button? = null
    private var previewBitmap: Bitmap? = null
    private var previewMessage: String = ""
    private var previewGeneration = 0L
    private var waitingPreview = false
    private var expiry: Runnable? = null

    fun reloadOrbAssets(context: Context) {
        orbAssetUnavailable = false
        expressionUnavailable = false
        expressionAtlas = null
        clearPortrait()
        if (!userExpanded && !waitingPreview && previewBitmap == null && previewMessage.isBlank()) {
            collapseRunnable?.let(handler::removeCallbacks)
            mode = Mode.CHIP
        }
        if (root != null) renderCurrent(context)
    }

    fun refreshEye(context: Context) {
        if (root != null) renderCurrent(context)
    }

    fun clearScreenPreview(context: Context) {
        clearPreview()
        if (root != null) renderCurrent(context)
    }

    // Secure only our own private image preview, not the normal cross-app bubble.
    private fun setPreviewSecure(secure: Boolean): Boolean {
        val params = lp ?: return !secure
        val view = root ?: return !secure
        val manager = wm ?: return !secure
        val old = params.flags
        val next = if (secure) old or WindowManager.LayoutParams.FLAG_SECURE else old and WindowManager.LayoutParams.FLAG_SECURE.inv()
        if (old == next) return true
        params.flags = next
        return try {
            manager.updateViewLayout(view, params)
            true
        } catch (_: Exception) {
            params.flags = old
            false
        }
    }

    private var previewCleanupBlocked = false

    private fun clearPreview() {
        previewGeneration++
        RavenScreenWatchService.discardPendingSnapshot()
        expiry?.let(handler::removeCallbacks)
        expiry = null
        waitingPreview = false
        RavenKyuOverlay.previewWaiting(false)
        waitingRead = false
        clearInterpretation()
        previewExcerpt = null
        previewStatus?.text = ""
        previewView?.setImageDrawable(null)
        previewBitmap?.recycle()
        previewBitmap = null
        previewMessage = ""
        if (!setPreviewSecure(false)) {
            // Never leave a visible secure overlay after discarding its private bitmap.
            previewCleanupBlocked = true
            root?.visibility = View.GONE
            detachPreviewWindow()
        }
    }

    private fun detachPreviewWindow(): Boolean {
        val view = root ?: run { previewCleanupBlocked = false; return true }
        val manager = wm ?: return false
        try { manager.removeViewImmediate(view) } catch (_: Exception) {
            if (view.isAttachedToWindow) return false
        }
        root = null
        statusView = null
        ownerView = null
        clearPortrait()
        portraitView = null
        noteView = null
        secondaryView = null
        contextView = null
        askView = null
        stopView = null
        previewView = null
        previewStatus = null
        previewReadView = null
        previewInterpretView = null
        cancelView = null
        lp = null
        wm = null
        previewCleanupBlocked = false
        return true
    }

    private fun askScreen(context: Context) {
        if (!RavenScreenWatchService.isActive(context)) {
            try {
                context.startActivity(Intent(context, RavenScreenWatchActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
                previewMessage = "Unable to open Android consent"
                renderCurrent(context)
            }
            return
        }
        clearPreview()
        if (previewCleanupBlocked) return
        val generation = previewGeneration
        waitingPreview = true
        RavenKyuOverlay.previewWaiting(true)
        pendingRunnable?.let(handler::removeCallbacks)
        pendingRunnable = null
        pendingReaction = null
        previewMessage = "Waiting for a fresh permitted frame…"
        collapseRunnable?.let(handler::removeCallbacks)
        renderCurrent(context)
        RavenScreenWatchService.requestSnapshot { bitmap, reason ->
            if (generation != previewGeneration || root == null || mode != Mode.COMMENT || !RavenScreenWatchService.isActive(context)) {
                bitmap?.recycle()
                return@requestSnapshot
            }
            waitingPreview = false
            RavenKyuOverlay.previewWaiting(false)
            val safe = bitmap != null && setPreviewSecure(true)
            if (!safe) bitmap?.recycle()
            previewBitmap = if (safe) bitmap else null
            previewMessage = if (safe) "Local preview • Destination: none (provider not connected). Sending disabled. Nothing sent." else if (bitmap == null) reason else "Private preview protection unavailable; image discarded"
            renderCurrent(context)
            val expires = Runnable { if (generation == previewGeneration) clearScreenPreview(context) }
            expiry = expires
            handler.postDelayed(expires, 30_000L)
        }
    }
    /** Explicit OCR of the existing secure snapshot only. No model or Office dispatch. */
    private fun readScreenPreview(context: Context) {
        val bitmap = previewBitmap ?: return
        if (waitingRead || waitingPreview || mode != Mode.COMMENT ||
            !RavenGoblinReadOS.isEnabled(context) || !RavenScreenWatchService.canReadPreview() ||
            !setPreviewSecure(true)) return
        clearInterpretation()
        previewExcerpt = null
        val generation = previewGeneration
        waitingRead = true
        previewMessage = "Reading this snapshot locally… Nothing sent."
        renderCurrent(context)
        if (!waitingRead || previewBitmap !== bitmap) return
        RavenGoblinReadOS.readPreview(context, bitmap) { raw ->
            handler.post {
                if (generation != previewGeneration || previewBitmap !== bitmap || !waitingRead) return@post
                waitingRead = false
                if (root == null || mode != Mode.COMMENT || !RavenGoblinReadOS.isEnabled(context) ||
                    !RavenScreenWatchService.canReadPreview() || !setPreviewSecure(true)) {
                    clearScreenPreview(context)
                    return@post
                }
                val text = raw.filter { !it.isISOControl() || it == '\n' || it == '\t' }.take(600).trim()
                previewExcerpt = text.take(RavenLocalChatSession.EYE_EXCERPT_LIMIT).takeIf { it.isNotBlank() }
                previewMessage = if (text.isBlank()) "No readable text found in this snapshot. Nothing sent."
                    else "Local OCR · first ${RavenLocalChatSession.EYE_EXCERPT_LIMIT} characters eligible for explicit local interpretation · nothing sent:\n${previewExcerpt.orEmpty()}"+
                        (if (text.length > RavenLocalChatSession.EYE_EXCERPT_LIMIT) "\n[additional text omitted]" else "")
                if (text.isNotBlank()) {
                    val aside = RavenContextualDialogueBank.preview(lastMember?.id.orEmpty(), text)
                    if (aside.isNotBlank()) previewMessage += "\n\n" + aside
                }
                renderCurrent(context)
            }
        }
    }

    private fun clearInterpretation() {
        interpretationTimeout?.let(handler::removeCallbacks)
        interpretationTimeout = null
        interpretationWorker?.close()
        interpretationWorker = null
        interpretationSession?.close()
        interpretationSession = null
    }

    /** An explicit tap submits only the displayed excerpt to the same loopback chat provider.
     * No Office dispatch, tools, shared history or automatic retry.
     */
    private fun interpretScreenPreview(context: Context) {
        val excerpt = previewExcerpt ?: return
        val bitmap = previewBitmap ?: return
        val owner = lastMember?.id ?: return
        if (owner !in RavenLocalChatSession.OWNERS || waitingRead || waitingPreview ||
            interpretationWorker != null || mode != Mode.COMMENT ||
            !RavenGoblinReadOS.isEnabled(context) || !RavenScreenWatchService.canReadPreview() ||
            !setPreviewSecure(true)) return
        val generation = previewGeneration
        val session = RavenLocalChatSession(owner)
        val pending = session.beginEyeInterpretation(excerpt) ?: run { session.close(); return }
        val worker = RavenCommentaryWorker<RavenLocalChatSession.Pending, RavenIntelligenceResult>(
            java.util.concurrent.Executor { handler.post(it) }, { android.os.SystemClock.elapsedRealtime() })
        interpretationSession = session
        interpretationWorker = worker
        previewExcerpt = null // one explicit submission per displayed OCR result
        previewMessage = "Interpreting selected text on loopback 127.0.0.1:9931 · $owner"
        renderCurrent(context)
        if (interpretationWorker !== worker || previewBitmap !== bitmap) return
        val submitted = worker.submit(pending, RavenLocalChatSession.REPLY_BUDGET_MS, { turn ->
            RavenLlamaLocalProvider.run(turn.request)
        }) { result ->
            if (interpretationWorker !== worker || generation != previewGeneration || previewBitmap !== bitmap) return@submit
            if (root == null || mode != Mode.COMMENT || lastMember?.id != owner ||
                !RavenGoblinReadOS.isEnabled(context) || !RavenScreenWatchService.canReadPreview() ||
                !setPreviewSecure(true)) {
                clearScreenPreview(context)
                return@submit
            }
            val reply = session.finish(pending, result, RavenLlamaLocalProvider.id)
            clearInterpretation()
            previewMessage = if (reply == null) "Local interpretation unavailable."
                else "$owner · model interpretation, not verified fact:\n$reply"
            renderCurrent(context)
        }
        if (!submitted) {
            clearInterpretation()
            previewMessage = "Local interpretation unavailable."
            renderCurrent(context)
        } else {
            val timeout = Runnable {
                if (interpretationWorker === worker) {
                    clearInterpretation()
                    previewMessage = "Local interpretation timed out."
                    renderCurrent(context)
                }
            }
            interpretationTimeout = timeout
            if (!handler.postDelayed(timeout, RavenLocalChatSession.REPLY_BUDGET_MS)) timeout.run()
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var collapseRunnable: Runnable? = null
    private var pendingRunnable: Runnable? = null
    private data class PendingReaction(val reaction: RavenReactionPacket, val hauntMode: RavenHauntMode)
    private var pendingReaction: PendingReaction? = null
    private var lastCommentAt: Long = 0L
    private var lastMarkerId: String = ""

    private var mode = Mode.CHIP
    private var appContext: Context? = null
    private var lastMember: RavenOfficeMember? = null
    private var lastOwnerLine: String = ""
    private var lastNote: String = ""
    private var lastSecondaryOwner: String? = null
    private var lastSecondaryNote: String = ""
    private var lastSignal: String = ""
    private var lastDetail: String = ""
    private var lastHaunt: RavenHauntMode = RavenHauntMode.HAUNTED

    fun render(
        context: Context,
        member: RavenOfficeMember,
        signal: String,
        note: String,
        detail: String,
        hauntMode: RavenHauntMode,
    ) {
        val packet = RavenEmployeePresentation.packet(member, signal, detail, note)
        lastVisualState = ""
        remember(context, member, packet.ownerLine, cleanVisible(packet.note), signal, detail, hauntMode)
        if (!waitingPreview && previewBitmap == null && previewMessage.isBlank()) mode = if (lastNote.isBlank()) Mode.CHIP else Mode.COMMENT
        renderCurrent(context)
    }

    fun renderReaction(context: Context, reaction: RavenReactionPacket, hauntMode: RavenHauntMode) {
        if (!hauntMode.followMe || !RavenFollowMeOverlay.isEnabled(context) || !Settings.canDrawOverlays(context)) {
            lastHaunt = hauntMode
            renderCurrent(context)
            return
        }
        if (mode == Mode.FEED) {
            lastHaunt = hauntMode
            renderCurrent(context)
            return
        }
        if (reaction.markerId == lastMarkerId) return
        if (waitingPreview || previewBitmap != null || previewMessage.isNotBlank()) return
        val spoken = cleanVisible(reaction.dialogue)
        lastHaunt = hauntMode
        val age = android.os.SystemClock.elapsedRealtime() - lastCommentAt
        // Never turn silent evidence into visible speaker churn. No ambient backlog.
        if (!RavenOrbPresentation.admitAmbient(spoken.isNotBlank(), lastMember == null || root == null, userExpanded, 
                if (lastCommentAt == 0L) Long.MAX_VALUE else age)) return
        presentReaction(context, reaction, hauntMode)
    }

    private fun presentReaction(context: Context, reaction: RavenReactionPacket, hauntMode: RavenHauntMode) {
        val member = RavenOfficeRegistry.member(reaction.owner) ?: return
        val spoken = cleanVisible(reaction.dialogue)
        val display = RavenSitcomDialogueOS.display(spoken,reaction.secondaryOwner,cleanVisible(reaction.secondaryDialogue))
        remember(context, member, reaction.ownerLine, display.primary, reaction.signal, reaction.detail, hauntMode)
        lastSecondaryOwner = display.secondaryOwner
        lastSecondaryNote = display.secondary
        lastMarkerId = reaction.markerId
        lastVisualState = reaction.visualState
        mode = if (spoken.isBlank()) Mode.CHIP else Mode.COMMENT
        if (spoken.isNotBlank()) lastCommentAt = android.os.SystemClock.elapsedRealtime()
        renderCurrent(context)
        if (spoken.isNotBlank()) {
            if (reaction.owner != "KYU" || RavenOrbPresentation.attentionPulse(reaction.owner, reaction.visualState, true)) pulsePortrait(context)
            scheduleCollapse(context, reaction, hauntMode)
        }
    }

    private fun schedulePendingFlush(context: Context, delayMs: Long) {
        pendingRunnable?.let(handler::removeCallbacks)
        val runnable = Runnable {
            pendingRunnable = null
            val next = pendingReaction ?: return@Runnable
            pendingReaction = null
            if (mode == Mode.FEED || waitingPreview || previewBitmap != null || previewMessage.isNotBlank()) return@Runnable
            presentReaction(context.applicationContext, next.reaction, next.hauntMode)
        }
        pendingRunnable = runnable
        handler.postDelayed(runnable, delayMs.coerceAtLeast(1L))
    }

    private fun remember(
        context: Context,
        member: RavenOfficeMember,
        ownerLine: String,
        note: String,
        signal: String,
        detail: String,
        hauntMode: RavenHauntMode,
    ) {
        // A preview and its one-shot interpretation belong to the resident that opened it.
        if (lastMember?.id != member.id && (waitingPreview || waitingRead || previewBitmap != null ||
                previewMessage.isNotBlank() || previewExcerpt != null || interpretationWorker != null)) {
            clearPreview()
        }
        appContext = context.applicationContext
        lastMember = member
        lastOwnerLine = ownerLine
        lastNote = note
        lastSecondaryOwner = null
        lastSecondaryNote = ""
        lastSignal = signal
        lastDetail = detail
        lastHaunt = hauntMode
    }

    private fun renderCurrent(context: Context) {
        val member = lastMember ?: return
        val stateAt = RavenOfficeStateStore.read(context)?.updatedAt ?: 0L
        val power = context.getSystemService(android.os.PowerManager::class.java)
        val keyguard = context.getSystemService(android.app.KeyguardManager::class.java)
        if (power?.isInteractive != true || keyguard?.isKeyguardLocked != false) {
            hide()
            return
        }
        val enabled = RavenFollowMeOverlay.isEnabled(context)
        val permitted = Settings.canDrawOverlays(context)
        if (!lastHaunt.followMe || !enabled || !permitted) {
            RavenSurfaceIntegrity.mark(
                context,
                RavenSurfaceIntegrity.FOLLOW_ME,
                if (RavenFollowMeOverlay.isPending(context)) "PENDING" else "INACTIVE",
                stateAt,
                when {
                    !lastHaunt.followMe -> "goblin_vision_suppressed:${lastHaunt.label}"
                    RavenFollowMeOverlay.isPending(context) -> "goblin_vision_waiting_for_overlay_permission"
                    !enabled -> "goblin_vision_disabled"
                    else -> "overlay_permission_missing"
                },
            )
            hide()
            return
        }

        if (previewCleanupBlocked && !detachPreviewWindow()) {
            RavenSurfaceIntegrity.mark(context, RavenSurfaceIntegrity.FOLLOW_ME, "BLOCKED", stateAt, "private_preview_cleanup_pending")
            return
        }
        ensureView(context.applicationContext)
        val box = root ?: run {
            RavenSurfaceIntegrity.mark(context, RavenSurfaceIntegrity.FOLLOW_ME, "BLOCKED", stateAt, "goblin_vision_unavailable")
            return
        }

        val accent = readableAccent(member.accent)
        box.background = GradientDrawable().apply {
            cornerRadius = dp(context, if (lastHaunt.ordinal >= RavenHauntMode.FERAL.ordinal) 24 else 18).toFloat()
            setColor(Color.argb(if (lastHaunt.ordinal >= RavenHauntMode.FERAL.ordinal) 247 else 238, 14, 14, 20))
            setStroke(dp(context, if (lastHaunt.ordinal >= RavenHauntMode.FERAL.ordinal) 2 else 1), withAlpha(accent, 235))
        }

        val style = if (RavenKyuOverlay.mounted() && RavenFollowMeOverlay.style(context) == RavenOrbPresentation.FollowStyle.ORB)
            RavenOrbPresentation.FollowStyle.META_GOBLIN else RavenFollowMeOverlay.style(context)
        val office = style == RavenOrbPresentation.FollowStyle.OFFICE
        val eventGlyph = RavenEmployeePresentation.signalGlyph(lastSignal, lastDetail)
        when (mode) {
            Mode.CHIP -> {
                statusView?.apply {
                    val eye = RavenScreenWatchService.isActive(context)
                    visibility = if (eye || office) View.VISIBLE else View.GONE
                    text = if (eye) "Eye active" else "OFFICE · LAST COMMENT"
                    setTextColor(0xFFBFC0CC.toInt())
                }
                ownerView?.apply {
                    visibility = View.VISIBLE
                    text = lastOwnerLine
                    textSize = 13f
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    setTextColor(accent)
                }
                noteView?.apply {
                    visibility = if (office && lastNote.isNotBlank()) View.VISIBLE else View.GONE
                    text = if (office) lastNote else ""
                    textSize = 13.5f
                    maxLines = 8
                    ellipsize = TextUtils.TruncateAt.END
                    setTextColor(0xFFF8F8FC.toInt())
                }
                contextView?.visibility = View.GONE
            }
            Mode.COMMENT -> {
                statusView?.apply {
                    visibility = View.VISIBLE
                    text = if (RavenScreenWatchService.isActive(context)) "👁 " + RavenScreenWatchService.status(context) else listOf(if (office) "👁 OFFICE" else "👁 META GOBLIN", eventGlyph).filter { it.isNotBlank() }.joinToString("  ")
                    setTextColor(0xFFBFC0CC.toInt())
                }
                ownerView?.apply {
                    visibility = View.VISIBLE
                    text = lastOwnerLine
                    textSize = if (lastHaunt == RavenHauntMode.APOCALYPSE) 17f else 15f
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    setTextColor(accent)
                }
                noteView?.apply {
                    visibility = if (lastNote.isBlank()) View.GONE else View.VISIBLE
                    text = lastNote
                    textSize = 13.5f
                    maxLines = if (userExpanded) 18 else if (office) 8 else 7
                    ellipsize = TextUtils.TruncateAt.END
                    setTextColor(0xFFF8F8FC.toInt())
                }
                contextView?.visibility = View.GONE
            }
            Mode.FEED -> {
                statusView?.apply {
                    visibility = View.VISIBLE
                    text = "👁 OFFICE · RECENT HAUNTINGS"
                    setTextColor(0xFFBFC0CC.toInt())
                }
                ownerView?.apply {
                    visibility = View.VISIBLE
                    text = lastOwnerLine
                    textSize = 14.5f
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    setTextColor(accent)
                }
                noteView?.visibility = View.GONE
                contextView?.apply {
                    val feed = miniFeed(context)
                    visibility = if (feed.isBlank()) View.GONE else View.VISIBLE
                    text = feed
                    textSize = 11.5f
                    maxLines = 20
                    ellipsize = TextUtils.TruncateAt.END
                    setTextColor(0xFFF0F0F6.toInt())
                }
            }
        }

        val comment = mode == Mode.COMMENT
        val privatePreview = waitingPreview || previewBitmap != null || previewMessage.isNotBlank()
        val secondary = RavenOfficeRegistry.member(lastSecondaryOwner)?.takeIf { it.routable }
        secondaryView?.apply {
            val visibleAside = !privatePreview && (comment || (office && mode == Mode.CHIP)) &&
                secondary != null && lastSecondaryNote.isNotBlank()
            visibility = if (visibleAside) View.VISIBLE else View.GONE
            if (visibleAside && secondary != null) {
                val presentation = RavenEmployeePresentation.packet(secondary,lastSignal,lastDetail,lastSecondaryNote)
                text = presentation.ownerLine + "\n" + lastSecondaryNote
                setTextColor(readableAccent(secondary.accent))
                maxLines = if (userExpanded || office) 6 else 3
            } else text = ""
        }
        val idleOrb = mode == Mode.CHIP
        val bodyOwner = RavenOrbPresentation.bodyOwner(idleOrb, member.id, style)
        val showBody = bodyOwner != "KYU" || RavenOrbPresentation.embeddedKyu(
            RavenKyuOverlay.mounted(), style == RavenOrbPresentation.FollowStyle.ORB, member.id)
        renderPortrait(context, bodyOwner, showBody && !office && !privatePreview &&
            (idleOrb || (comment && lastNote.isNotBlank())), idleOrb,
            if (comment) RavenOrbPresentation.expressionCell(member.id, lastVisualState, lastNote.isNotBlank()) else null)
        scheduleIdleMotion(context)
        val eyeActive = RavenScreenWatchService.isActive(context)
        val compactOrb = idleOrb && orbMounted && !eyeActive
        val pureOrb = RavenOrbPresentation.pureOrb(style, idleOrb, orbMounted, eyeActive)
        box.setPadding(dp(context, if (compactOrb) 6 else 12), dp(context, if (compactOrb) 6 else 8),
            dp(context, if (compactOrb) 6 else 12), dp(context, if (compactOrb) 6 else 8))
        if (idleOrb) {
            ownerView?.apply {
                text = RavenOrbPresentation.chipOwnerLine(lastOwnerLine, orbMounted, member.id)
                visibility = if (pureOrb) View.GONE else View.VISIBLE
            }
        }
        if (idleOrb && style == RavenOrbPresentation.FollowStyle.ORB && !orbMounted && !eyeActive) {
            statusView?.apply {
                text = "Orb not included in this source-only canary"
                visibility = View.VISIBLE
            }
        }
        if (pureOrb) box.background = null
        box.elevation = dp(context, if (pureOrb) 0 else 12).toFloat()
        askView?.visibility = if (comment && userExpanded && !waitingPreview && previewBitmap == null) View.VISIBLE else View.GONE
        stopView?.visibility = if (comment && userExpanded && RavenScreenWatchService.isActive(context)) View.VISIBLE else View.GONE
        previewView?.apply {
            visibility = if (comment && previewBitmap != null) View.VISIBLE else View.GONE
            setImageBitmap(if (comment) previewBitmap else null)
        }
        previewStatus?.apply {
            visibility = if (comment && previewMessage.isNotBlank()) View.VISIBLE else View.GONE
            text = previewMessage
        }
        previewReadView?.apply {
            visibility = if (comment && previewBitmap != null && RavenGoblinReadOS.isEnabled(context) &&
                RavenScreenWatchService.canReadPreview()) View.VISIBLE else View.GONE
            isEnabled = !waitingRead && interpretationWorker == null
        }
        previewInterpretView?.apply {
            visibility = if (comment && previewExcerpt != null && lastMember?.id in RavenLocalChatSession.OWNERS &&
                RavenGoblinReadOS.isEnabled(context) && RavenScreenWatchService.canReadPreview()) View.VISIBLE else View.GONE
            isEnabled = !waitingRead && interpretationWorker == null
        }
        cancelView?.visibility = if (comment && (waitingPreview || previewBitmap != null || previewMessage.isNotBlank())) View.VISIBLE else View.GONE

        lp?.let { params ->
            val widthDp = when (mode) {
                Mode.CHIP -> if (office) 286 else if (pureOrb) 84 else if (orbMounted && !compactOrb) 196 else 176
                Mode.COMMENT -> if (privatePreview) 308 else if (office) 286 else if (userExpanded) 276 else 228
                Mode.FEED -> if (lastHaunt == RavenHauntMode.APOCALYPSE) 368 else 346
            }
            val available = (context.resources.displayMetrics.widthPixels - dp(context, 16)).coerceAtLeast(dp(context, 72))
            val width = dp(context, widthDp).coerceAtMost(available)
            if (params.width != width) {
                params.width = width
                try { wm?.updateViewLayout(box, params) } catch (_: Throwable) {}
            }
        }

        RavenSurfaceIntegrity.mark(
            context,
            RavenSurfaceIntegrity.FOLLOW_ME,
            "RENDERED",
            stateAt,
            "goblin_vision_meta_overlay_v5:${mode.name.lowercase()}",
        )
    }

    private fun clearPortrait() {
        portraitOwner = null
        portraitIdle = false
        portraitExpression = null
        idleMotion?.let(handler::removeCallbacks)
        idleMotion = null
        idleHover?.stop()
        idleHover = null
        idlePoseActive = false
        orbMounted = false
        portraitView?.apply {
            if (android.os.Build.VERSION.SDK_INT >= 28) {
                (drawable as? android.graphics.drawable.AnimatedImageDrawable)?.stop()
            }
            animate().cancel()
            translationY = 0f
            val portraitSize = dp(context, 60)
            layoutParams = (layoutParams as LinearLayout.LayoutParams).apply {
                width = portraitSize
                height = portraitSize
            }
            setImageDrawable(null)
            visibility = View.GONE
        }
    }

    /** Optional exact-byte private build input. Missing or invalid art never substitutes another member. */
    private fun loadKyuOrb(context: Context): android.graphics.drawable.Drawable? {
        if (android.os.Build.VERSION.SDK_INT < 28) return null
        return try {
            val bytes = RavenVisualAssetStore.openOrb(context, "kyu-orb-hover.webp").use {
                RavenOrbPack.readAsset("kyu-orb-hover.webp", it)
            }
            val decoded = android.graphics.ImageDecoder.decodeDrawable(
                android.graphics.ImageDecoder.createSource(java.nio.ByteBuffer.wrap(bytes))
            ) { _, info, _ ->
                require(info.size.width == 128 && info.size.height == 128)
            }
            (decoded as? android.graphics.drawable.AnimatedImageDrawable)?.apply { repeatCount = 0 }
        } catch (_: Exception) { null }
    }

    private fun loadKyuExpression(context: Context, cell: Int): android.graphics.drawable.Drawable? {
        if (cell !in 0..15 || expressionUnavailable) return null
        val atlas = expressionAtlas ?: try {
            val bytes = RavenVisualAssetStore.openOrb(context, "kyu-orb-expressions.png").use {
                RavenOrbPack.readAsset("kyu-orb-expressions.png", it)
            }
            val bitmap = requireNotNull(android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
            require(bitmap.width == 512 && bitmap.height == 512)
            expressionAtlas = bitmap
            bitmap
        } catch (_: Exception) { expressionUnavailable = true; return null }
        return android.graphics.drawable.BitmapDrawable(context.resources,
            Bitmap.createBitmap(atlas, (cell % 4) * 128, (cell / 4) * 128, 128, 128))
    }

    private fun cancelIdleMotion() {
        idleMotion?.let(handler::removeCallbacks)
        idleMotion = null
        val view = portraitView
        if (idlePoseActive && view != null) idleHover?.let { view.setImageDrawable(it) }
        idlePoseActive = false
        idleHover?.stop()
        view?.animate()?.cancel()
        view?.translationY = 0f
        view?.scaleX = 1f
        view?.scaleY = 1f
    }

    private fun scheduleIdleMotion(context: Context) {
        val view = portraitView ?: return
        fun eligible() = portraitView === view && mode == Mode.CHIP && orbMounted &&
            portraitOwner == "KYU" && motionAllowed(context, view) &&
            Settings.canDrawOverlays(context) && RavenFollowMeOverlay.isEnabled(context)
        if (!eligible()) {
            // This also interrupts a held expression and restores the neutral hover.
            if (idleMotion != null || idlePoseActive) cancelIdleMotion()
            return
        }
        if (android.os.Build.VERSION.SDK_INT < 28 || idleMotion != null) return
        val hover = idleHover ?: (view.drawable as? android.graphics.drawable.AnimatedImageDrawable) ?: return
        idleHover = hover
        val task = Runnable {
            idleMotion = null
            if (!eligible() || idleHover !== hover) { cancelIdleMotion(); return@Runnable }
            idleOrdinal = if (idleOrdinal >= 1_000_000L) 1L else idleOrdinal+1
            val beat = RavenOrbPresentation.idleBeat(idleOrdinal,
                RavenMediaSessionSenseOS.ambientPlayingTitle(context)!=null)
            val face = beat.cell?.let { loadKyuExpression(context,it) }
            if (face == null) {
                if (!hover.isRunning) hover.start()
                scheduleIdleMotion(context)
            } else {
                hover.stop()
                idlePoseActive = true
                view.setImageDrawable(face)
                view.contentDescription = "Kyu orb, idle expression"
                if (beat.liftDp>0) {
                    view.animate().cancel()
                    view.animate().translationY(-dp(context,beat.liftDp).toFloat()).setDuration(280L).start()
                }
                val restore = Runnable {
                    idleMotion = null
                    if (portraitView === view && idleHover === hover) {
                        cancelIdleMotion()
                        view.contentDescription = "Kyu orb, animated"
                        if (eligible()) scheduleIdleMotion(context)
                    }
                }
                idleMotion = restore
                handler.postDelayed(restore,beat.holdMs)
            }
        }
        idleMotion = task
        handler.postDelayed(task,RavenOrbPresentation.idleDelayMs(lastHaunt.name))
    }

    private fun renderPortrait(context: Context, owner: String, visible: Boolean, orbOnly: Boolean, expression: Int?) {
        val view = portraitView ?: return
        if (!visible || owner !in RavenResidentPortraits.owners) {
            clearPortrait()
            return
        }
        if (portraitOwner != owner || portraitIdle != orbOnly || portraitExpression != expression) {
            clearPortrait()
            portraitOwner = owner
            portraitIdle = orbOnly
            portraitExpression = expression
            val face = if (owner == "KYU" && expression != null) loadKyuExpression(context, expression) else null
            val animated = if (owner == "KYU" && face == null && !orbAssetUnavailable) loadKyuOrb(context) else null
            if (owner == "KYU" && face == null && animated == null) orbAssetUnavailable = true
            // An intact verified expression atlas can still display Kyu if this device rejects WebP animation.
            val orb = face ?: animated ?: if (owner == "KYU") loadKyuExpression(context, 0) else null
            if (orb != null) {
                portraitOwner = owner
                orbMounted = true
                view.setImageDrawable(orb)
                view.contentDescription = if (orb is android.graphics.drawable.AnimatedImageDrawable) "Kyu orb, animated" else "Kyu orb, still expression"
                view.visibility = View.VISIBLE
                // The first render may precede layout/attachment. Recheck exact
                // drawable identity and current privacy/power gates after attachment.
                view.post {
                    if (portraitView === view && view.drawable === orb && orbMounted &&
                        android.os.Build.VERSION.SDK_INT >= 28 && motionAllowed(context, view) &&
                        Settings.canDrawOverlays(context) && RavenFollowMeOverlay.isEnabled(context)) {
                        (orb as? android.graphics.drawable.AnimatedImageDrawable)?.let {
                            if (!it.isRunning) it.start()
                        }
                        scheduleIdleMotion(context)
                    }
                }
            } else if (!orbOnly) {
                portraitOwner = owner
                val bitmap = RavenResidentPortraitView.load(context, owner)
                if (bitmap != null) {
                    view.setImageBitmap(bitmap)
                    view.contentDescription = "$owner source portrait"
                    view.visibility = View.VISIBLE
                }
            }
        }
        if (orbMounted) {
            val size = dp(context, if (orbOnly) 72 else 60)
            val params = view.layoutParams as LinearLayout.LayoutParams
            if (params.width != size || params.height != size) {
                params.width = size
                params.height = size
                view.layoutParams = params
            }
            if (!motionAllowed(context, view) && android.os.Build.VERSION.SDK_INT >= 28) {
                (view.drawable as? android.graphics.drawable.AnimatedImageDrawable)?.stop()
            }
        }
    }

    private fun motionAllowed(context: Context, view: View): Boolean {
        val power = context.getSystemService(android.os.PowerManager::class.java)
        val lock = context.getSystemService(android.app.KeyguardManager::class.java)
        return RavenOrbPresentation.motionAllowed(
            view.isAttachedToWindow, view.isShown, power?.isInteractive == true,
            lock?.isKeyguardLocked == false,
            android.os.Build.VERSION.SDK_INT < 26 || android.animation.ValueAnimator.areAnimatorsEnabled(),
            power?.isPowerSaveMode != false,
            waitingPreview || previewBitmap != null || previewMessage.isNotBlank(),
            if (android.os.Build.VERSION.SDK_INT >= 29)
                power == null || power.currentThermalStatus >= android.os.PowerManager.THERMAL_STATUS_MODERATE
            else false
        )
    }

    private fun pulsePortrait(context: Context) {
        val view = portraitView ?: return
        if (!motionAllowed(context, view)) return
        view.animate().cancel()
        view.translationY = -dp(context, 4).toFloat()
        view.animate().translationY(0f).setDuration(240L).start()
    }

    private fun miniFeed(context: Context): String = RavenOfficeTraceStore.recent(context, 8)
        .mapNotNull { entry ->
            val line = cleanVisible(entry.note)
            if (line.isBlank()) return@mapNotNull null
            val member = RavenOfficeRegistry.member(entry.owner)
            val presentation = member?.let {
                RavenEmployeePresentation.packet(it, entry.signal, entry.detail, line)
            }
            val who = presentation?.let { "${it.emojiSoup} ${entry.owner} ${it.kaomoji}" } ?: entry.owner
            val repeat = if (entry.repeats > 1) " ×${entry.repeats}" else ""
            "$who$repeat\n${line.take(RavenSitcomDialogueOS.MAX_DIALOGUE)}"
        }
        .take(4)
        .joinToString("\n\n")

    private fun scheduleCollapse(context: Context, reaction: RavenReactionPacket, hauntMode: RavenHauntMode) {
        collapseRunnable?.let(handler::removeCallbacks)
        val runnable = Runnable {
            if (mode == Mode.COMMENT && !userExpanded && !waitingPreview && previewBitmap == null && previewMessage.isBlank()) {
                mode = Mode.CHIP
                renderCurrent(context.applicationContext)
            }
        }
        collapseRunnable = runnable
        handler.postDelayed(runnable, RavenOrbPresentation.commentDwellMs(reaction.lifetimeMs, reaction.dialogue.length))
    }

    fun hide() {
        userExpanded = false
        lastCommentAt = 0L
        idleOrdinal = 0L
        mode = Mode.CHIP
        lastMarkerId = ""
        clearPreview()
        collapseRunnable?.let(handler::removeCallbacks)
        collapseRunnable = null
        pendingRunnable?.let(handler::removeCallbacks)
        pendingRunnable = null
        pendingReaction = null
        root?.visibility = View.GONE
        clearPortrait()
        expressionAtlas = null // release decoded atlas while hidden; verified bytes remain in the private pack
        previewCleanupBlocked = !detachPreviewWindow()
    }

    private fun ensureView(context: Context) {
        if (root != null) return
        val manager = context.getSystemService(WindowManager::class.java) ?: return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 15), dp(context, 10), dp(context, 15), dp(context, 12))
            isClickable = true
            elevation = dp(context, 12).toFloat()
        }
        statusView = TextView(context).apply {
            textSize = 9.5f
            setTypeface(typeface, Typeface.BOLD)
        }.also(box::addView)
        ownerView = TextView(context).apply {
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(context, 3), 0, 0)
        }.also(box::addView)
        portraitView = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = LinearLayout.LayoutParams(dp(context, 60), dp(context, 60)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
            }
            visibility = View.GONE
            isFocusable = false
        }.also(box::addView)
        noteView = TextView(context).apply {
            textSize = 13.5f
            setLineSpacing(dp(context, 1).toFloat(), 1.03f)
            setPadding(0, dp(context, 5), 0, 0)
        }.also(box::addView)
        secondaryView = TextView(context).apply {
            textSize = 12f
            setLineSpacing(dp(context, 1).toFloat(), 1.03f)
            setPadding(0, dp(context, 6), 0, 0)
            ellipsize = TextUtils.TruncateAt.END
            visibility = View.GONE
        }.also(box::addView)
        contextView = TextView(context).apply {
            textSize = 11.5f
            setLineSpacing(dp(context, 1).toFloat(), 1.02f)
            setPadding(0, dp(context, 6), 0, 0)
        }.also(box::addView)

        askView = Button(context).apply {
            text = "Ask about this screen"
            isAllCaps = false
            setOnClickListener { askScreen(context) }
        }.also(box::addView)
        previewView = ImageView(context).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(context, 240))
            contentDescription = "Exact local snapshot preview"
        }.also(box::addView)
        previewStatus = TextView(context).apply {
            textSize = 12f
            setTextColor(0xFFF8F8FC.toInt())
        }.also(box::addView)
        previewReadView = Button(context).apply {
            text = "Read preview locally"
            isAllCaps = false
            setOnClickListener { readScreenPreview(context) }
        }.also(box::addView)
        previewInterpretView = Button(context).apply {
            text = "Send shown OCR to local server (may log text)"
            isAllCaps = false
            setOnClickListener { interpretScreenPreview(context) }
        }.also(box::addView)
        cancelView = Button(context).apply {
            text = "Discard preview"
            isAllCaps = false
            setOnClickListener { clearScreenPreview(context) }
        }.also(box::addView)
        stopView = Button(context).apply {
            text = "Stop Eye"
            isAllCaps = false
            setOnClickListener { RavenScreenWatchService.stop(context) }
        }.also(box::addView)

        val params = WindowManager.LayoutParams(
            dp(context, 302),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = prefs.getInt(KEY_X, dp(context, 10))
            y = prefs.getInt(KEY_Y, dp(context, 104))
        }
        wireDrag(context, box, params)
        try {
            manager.addView(box, params)
            wm = manager
            root = box
            lp = params
        } catch (_: Throwable) {
            wm = null
        }
    }

    private fun wireDrag(context: Context, view: View, params: WindowManager.LayoutParams) {
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var moved = false
        var downAt = 0L
        view.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = params.x
                    startY = params.y
                    downAt = System.currentTimeMillis()
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    if (abs(dx) > dp(context, 4) || abs(dy) > dp(context, 4)) moved = true
                    params.x = (startX - dx.toInt()).coerceAtLeast(0)
                    params.y = (startY + dy.toInt()).coerceAtLeast(0)
                    try { wm?.updateViewLayout(view, params) } catch (_: Throwable) {}
                    true
                }
                MotionEvent.ACTION_UP -> {
                    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                        .putInt(KEY_X, params.x).putInt(KEY_Y, params.y).apply()
                    if (!moved) {
                        val held = System.currentTimeMillis() - downAt
                        if (held >= 650L) {
                            try {
                                context.startActivity(
                                    Intent(context, RavenHomeActivity::class.java)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                                )
                            } catch (_: Throwable) {}
                        } else {
                            collapseRunnable?.let(handler::removeCallbacks)
                            pendingRunnable?.let(handler::removeCallbacks)
                            pendingRunnable = null
                            pendingReaction = null
                            clearPreview()
                            if (mode == Mode.COMMENT && !userExpanded) {
                                // First tap on an ambient line exposes explicit screen controls.
                            } else {
                                mode = if (mode == Mode.CHIP && RavenFollowMeOverlay.style(context) ==
                                    RavenOrbPresentation.FollowStyle.ORB) Mode.FEED else when (mode) {
                                    Mode.CHIP -> Mode.COMMENT
                                    Mode.COMMENT -> Mode.FEED
                                    Mode.FEED -> Mode.CHIP
                                }
                            }
                            userExpanded = mode != Mode.CHIP
                            appContext?.let(::renderCurrent)
                        }
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun cleanVisible(raw: String): String {
        val clean = raw.replace(Regex("\\s+"), " ").trim()
        if (clean.isBlank() || clean.equals("Noted.", true)) return ""
        if (Regex("^[A-Z0-9_-]+\\s+is\\s+watching[.!]?$", RegexOption.IGNORE_CASE).matches(clean)) return ""
        return clean
    }

    private fun withAlpha(color: Int, alpha: Int): Int = Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun readableAccent(color: Int): Int {
        val perceived = (Color.red(color) * 299 + Color.green(color) * 587 + Color.blue(color) * 114) / 1000
        if (perceived >= 145) return color
        return Color.rgb(
            (Color.red(color) + 255) / 2,
            (Color.green(color) + 255) / 2,
            (Color.blue(color) + 255) / 2,
        )
    }

    private fun dp(context: Context, value: Int): Int = (value * context.resources.displayMetrics.density).toInt()
}
