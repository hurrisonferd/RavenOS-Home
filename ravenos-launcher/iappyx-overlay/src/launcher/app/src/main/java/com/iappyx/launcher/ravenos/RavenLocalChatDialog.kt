package com.iappyx.launcher.ravenos

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.appcompat.app.AppCompatActivity
import java.util.concurrent.Executor

/** Explicit local conversation pilot in the existing launcher, not a new identity/effect owner. */
internal object RavenLocalChatDialog {
    fun choose(activity: AppCompatActivity) {
        val owners = RavenLocalChatSession.OWNERS
        AlertDialog.Builder(activity)
            .setTitle("ChatOS · local text and Goblin Voice pilot")
            .setItems(owners.toTypedArray()) { _, index ->
                val owner = owners[index]
                AlertDialog.Builder(activity)
                    .setTitle("Talk to $owner locally?")
                    .setMessage((if (owner == "KYU") "Kyu tries supported exact-intent dialogue offline first. Optional media context reads the current player report with existing notification-listener access; no audio capture or controls. Media-specific exchanges stay out of model history and clear when sharing stops. For unmatched messages, the local-model checkbox is off by default. If enabled, " else "") + "Typed text and the last two successful exchanges go to the loopback server at 127.0.0.1:9931. A separate unchecked option can share the last observed launcher/other-app window category, never the package name. This endpoint is not authenticated; only use a server you trust. Optional Goblin Eye shares only fresh motion category, never pixels or screen text. Speak uses on-device recognition to fill an editable draft; only Send submits text. Optional reply speech uses an installed offline system voice. No raw microphone, private memory or commands go to the model. Closing clears the launcher session, but the server or speech engine may retain its own data.")
                    .setPositiveButton("Open chat") { _, _ -> show(activity, owner) }
                    .setNegativeButton("Cancel", null).show()
            }
            .setNegativeButton("Close", null).show()
    }

    private fun show(activity: AppCompatActivity, owner: String) {
        val session = RavenLocalChatSession(owner)
        var quietLease: Any? = null
        var retirementLease: Any? = null
        var retirementPreview: RavenMetaSceneOS.PostedBit? = null
        fun releaseQuiet() {
            RavenInterruptibilityOS.endSessionQuiet(quietLease)
            quietLease = null
        }
        val resident = checkNotNull(RavenCommentaryContext.resident(owner))
        val main = Handler(Looper.getMainLooper())
        val worker = RavenCommentaryWorker<RavenLocalChatSession.Pending, RavenIntelligenceResult>(
            Executor { task -> main.post(task) }, { SystemClock.elapsedRealtime() })
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (16 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
        }
        val transcript = TextView(activity).apply { textSize = 16f; text = "Session only · ${resident.marker} $owner" }
        val shareWindow = android.widget.CheckBox(activity).apply {
            text = "Share recent window category (optional)"
            isChecked = false
        }
        val shareEye = android.widget.CheckBox(activity).apply {
            text = "Share fresh Goblin Eye motion (optional)"
            isChecked = false
        }
        val shareMedia = android.widget.CheckBox(activity).apply {
            text = "Share current player metadata locally (optional)"
            isChecked = false
        }
        val allowLocalModel = android.widget.CheckBox(activity).apply {
            text = "Use trusted loopback model for unmatched messages"
            isChecked = false
        }
        val speakReply = android.widget.CheckBox(activity).apply {
            text = "Speak accepted replies (installed offline voice)"
            isChecked = false
        }
        val mic = Button(activity).apply { text = "SPEAK · LOCAL" }
        val scroll = ScrollView(activity).apply {
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.TRANSPARENT)
                setStroke((resources.displayMetrics.density).toInt().coerceAtLeast(1), resident.color.toInt())
                cornerRadius = 12 * resources.displayMetrics.density
            }
            val pad = (12 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
            addView(transcript)
        }
        // Exact existing Faeryware Kyu sticker, not a recolored proxy for other members.
        // Static local markup only. No JavaScript, file/content access, network, or bridge.
        val body: android.view.View? = if (owner == "KYU") makeKyuBody(activity)
            ?: RavenResidentPortraitView.make(activity, owner)
        else RavenResidentPortraitView.make(activity, owner)
        val density = activity.resources.displayMetrics.density
        body?.let { root.addView(it, LinearLayout.LayoutParams(-1, (100 * density).toInt())) }
        val height = ((if (body == null) 220 else 160) * density).toInt()
        root.addView(scroll, LinearLayout.LayoutParams(-1, height))
        val input = EditText(activity).apply { hint = "Talk naturally (up to 400 characters)"; maxLines = 4 }
        val status = TextView(activity)
        val send = Button(activity).apply { text = "SEND" }
        val retire = Button(activity).apply { visibility = android.view.View.GONE }
        root.addView(input)
        val selectedButton = Button(activity).apply { text = "INSPECT SELECTED TEXT · LOCAL" }
        val selectedPanel = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            visibility = android.view.View.GONE
            isSaveEnabled = false
        }
        val selectedDraft = EditText(activity).apply {
            hint = "Paste selected text here (up to 2048 characters)"
            maxLines = 4
            isSaveEnabled = false
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                importantForAutofill = android.view.View.IMPORTANT_FOR_AUTOFILL_NO
                imeOptions = imeOptions or android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
            }
            filters = arrayOf(android.text.InputFilter.LengthFilter(2048))
        }
        val selectedQuery = EditText(activity).apply {
            hint = "word count, excerpt, or contains WORD"
            maxLines = 1
            isSaveEnabled = false
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                importantForAutofill = android.view.View.IMPORTANT_FOR_AUTOFILL_NO
                imeOptions = imeOptions or android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
            }
            filters = arrayOf(android.text.InputFilter.LengthFilter(64))
        }
        val selectedPreviewButton = Button(activity).apply { text = "PREVIEW TEXT" }
        val selectedAsk = Button(activity).apply { text = "INSPECT LOCALLY"; isEnabled = false }
        val selectedResult = TextView(activity).apply { isSaveEnabled = false }
        listOf(selectedDraft, selectedPreviewButton, selectedQuery, selectedAsk, selectedResult).forEach { selectedPanel.addView(it) }
        if (owner in setOf("KYU", "PAIMON", "NYX")) {
            root.addView(selectedButton)
            root.addView(selectedPanel)
        }
        val packButton = Button(activity).apply { text = "PREVIEW PINNED PACK" }
        val clearPack = Button(activity).apply { text = "CLEAR IMPORTED PACK" }
        if (owner in setOf("KYU", "PAIMON", "NYX")) { root.addView(packButton); root.addView(clearPack) }
        root.addView(shareWindow)
        root.addView(shareEye)
        if (owner == "KYU") {
            root.addView(shareMedia)
            root.addView(allowLocalModel)
        }
        root.addView(speakReply)
        root.addView(mic)
        root.addView(send)
        root.addView(status)
        root.addView(retire)
        val dialog = AlertDialog.Builder(activity).setTitle("${resident.marker} $owner · ChatOS")
            .setView(root).setNegativeButton("Close", null).create()
        var timeout: Runnable? = null
        var active = true
        fun foreground(): Boolean = active && root.isShown && root.hasWindowFocus() &&
            activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
            try {
                activity.getSystemService(android.os.PowerManager::class.java)?.isInteractive == true &&
                    activity.getSystemService(android.app.KeyguardManager::class.java)?.isDeviceLocked == false
            } catch (_: Exception) { false }
        fun clearRetirement() {
            retirementPreview = null
            retire.visibility = android.view.View.GONE
            RavenMetaSceneOS.releaseRetirement(retirementLease)
            retirementLease = null
        }
        retire.setOnClickListener {
            val target = retirementPreview
            retirementPreview = null
            retire.visibility = android.view.View.GONE
            if (foreground() && target != null && retirementLease == null) {
                retirementLease = RavenMetaSceneOS.retirePostedBit(target, owner, SystemClock.elapsedRealtime())
                status.text = if (retirementLease != null) "That app joke is retired until chat loses focus; factual reports remain."
                    else "The posted target changed or expired; nothing retired."
            }
        }
        var renderVoiceBody: () -> Unit = {}
        val voice = RavenGoblinVoice(activity, owner, ::foreground, { status.text = it },
            { listening -> mic.text = if (listening) "STOP MIC" else "SPEAK · LOCAL" },
            { renderVoiceBody() })
        speakReply.setOnCheckedChangeListener { _, enabled -> voice.setSpeech(enabled) }
        mic.setOnClickListener {
            if (!voice.listening && input.text.isNotBlank()) {
                status.text = "Send or clear your existing draft before speaking."
                return@setOnClickListener
            }
            voice.listen(send.isEnabled && input.isEnabled) { raw ->
                if (input.text.isBlank()) {
                    input.setText(raw)
                    input.setSelection(input.length())
                    status.text = "Review speech draft, then Send. Nothing sent yet."
                } else status.text = "Existing draft preserved. Speech was not sent."
            }
        }
        fun render() {
            transcript.text = session.history().joinToString("\n\n") { "Raven: ${it.raw}\n${resident.marker} $owner: ${it.reply}" }
                .ifBlank { "Session only · ${resident.marker} $owner" }
        }
        var packPreview: RavenLocalChatSession.PackPreview? = null
        fun clearPackPreview() {
            packPreview = null
            session.cancelReferencePreview()
            packButton.text = "PREVIEW PINNED PACK"
        }
        packButton.setOnClickListener {
            if (!foreground() || !send.isEnabled) return@setOnClickListener
            val raw = input.text.toString()
            val existing = packPreview
            if (existing == null) {
                packPreview = session.previewReferencePack(raw, SystemClock.elapsedRealtime())
                val preview = packPreview
                if (preview == null) status.text = "Paste exact pinned synthetic V1 or V2 text; nothing imported."
                else {
                    status.text = "Fictional pack ${preview.version}: ${preview.factCount} facts, ${preview.aliasCount} aliases. Confirm unchanged text for this chat only."
                    packButton.text = "CONFIRM PACK"
                }
            } else {
                val accepted = session.confirmReferencePack(existing, raw, SystemClock.elapsedRealtime())
                clearPackPreview()
                if (accepted) {
                    input.setText("")
                    render()
                    status.text = "Synthetic pack selected for this chat; cleared on focus loss."
                } else status.text = "Preview changed or expired; nothing imported."
            }
        }
        clearPack.setOnClickListener {
            if (!foreground() || !send.isEnabled) return@setOnClickListener
            clearPackPreview()
            session.clearReferencePack()
            render()
            status.text = "Imported pack cleared; built-in fictional library restored."
        }
        shareMedia.setOnCheckedChangeListener { _, enabled ->
            if (!enabled) { session.clearMediaContext(); render() }
        }
        var textPreview: RavenLocalChatSession.SelectedTextPreview? = null
        var textExpiry: Runnable? = null
        var hiddenControls = emptyMap<android.view.View, Int>()
        fun clearSelectedUi() {
            textExpiry?.let { main.removeCallbacks(it) }
            textExpiry = null
            textPreview = null
            session.clearSelectedText()
            selectedDraft.setText("")
            selectedQuery.setText("")
            selectedResult.text = ""
            selectedDraft.isEnabled = true
            selectedPreviewButton.isEnabled = true
            selectedPreviewButton.text = "PREVIEW TEXT"
            selectedAsk.isEnabled = false
            selectedPanel.visibility = android.view.View.GONE
            selectedButton.text = "INSPECT SELECTED TEXT · LOCAL"
            hiddenControls.forEach { (view, visibility) -> view.visibility = visibility }
            hiddenControls = emptyMap()
        }
        fun scheduleTextExpiry() {
            textExpiry?.let { main.removeCallbacks(it) }
            val expire = Runnable { clearSelectedUi(); status.text = "Selected-text scope expired; cleared." }
            textExpiry = expire
            if (!main.postDelayed(expire, 120_001L)) expire.run()
        }
        selectedButton.setOnClickListener {
            if (selectedPanel.visibility == android.view.View.VISIBLE) {
                clearSelectedUi()
                status.text = "Selected text cleared."
            } else if (foreground() && send.isEnabled) {
                voice.cancelCapture()
                if (!voice.stopSpeech()) return@setOnClickListener
                clearPackPreview()
                val controls = listOf(scroll, input, packButton, clearPack, shareWindow, shareEye,
                    shareMedia, allowLocalModel, speakReply, mic, send, retire)
                hiddenControls = controls.associateWith { it.visibility }
                controls.forEach { it.visibility = android.view.View.GONE }
                selectedPanel.visibility = android.view.View.VISIBLE
                selectedButton.text = "CLOSE AND CLEAR SELECTED TEXT"
                status.text = "Paste text explicitly. No model, network, command or speech route."
            }
        }
        selectedPreviewButton.setOnClickListener {
            if (!foreground() || !send.isEnabled) return@setOnClickListener
            val raw = selectedDraft.text.toString()
            val preview = textPreview
            if (preview == null) {
                textPreview = session.previewSelectedText(raw, SystemClock.elapsedRealtime())
                val next = textPreview
                if (next == null) status.text = "Text rejected. Nothing admitted."
                else {
                    selectedPreviewButton.text = "CONFIRM UNCHANGED TEXT"
                    status.text = "Preview: ${next.characters} UTF-16 units, ${next.words} words. Confirm this text for two minutes."
                    scheduleTextExpiry()
                }
            } else {
                val accepted = session.confirmSelectedText(preview, raw, SystemClock.elapsedRealtime())
                textPreview = null
                if (accepted) {
                    selectedDraft.setText("")
                    selectedDraft.isEnabled = false
                    selectedPreviewButton.isEnabled = false
                    selectedAsk.isEnabled = true
                    status.text = "Text selected for local inspection only."
                    scheduleTextExpiry()
                } else {
                    clearSelectedUi()
                    status.text = "Text changed or expired; nothing admitted."
                }
            }
        }
        selectedAsk.setOnClickListener {
            if (!foreground() || !send.isEnabled) return@setOnClickListener
            val result = session.querySelectedText(selectedQuery.text.toString(), SystemClock.elapsedRealtime())
            if (result == null) {
                clearSelectedUi()
                status.text = "No eligible selected text; cleared."
            } else selectedResult.text = result
        }
        fun suspendVoice() {
            clearSelectedUi()
            clearPackPreview()
            session.clearReferencePack()
            clearRetirement()
            releaseQuiet()
            shareMedia.isChecked = false
            session.clearMediaContext()
            render()
            voice.pause()
            speakReply.isChecked = false
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) suspendVoice()
        }
        val focusListener = android.view.ViewTreeObserver.OnWindowFocusChangeListener { focused ->
            if (!focused) suspendVoice()
        }
        fun renderBody(voiceEvent: Boolean = false) {
            val view = body ?: return
            view.animate().cancel()
            view.translationY = 0f
            view.rotation = 0f
            view.scaleX = 1f
            view.scaleY = 1f
            if (!active || (android.os.Build.VERSION.SDK_INT >= 26 &&
                    !android.animation.ValueAnimator.areAnimatorsEnabled())) return
            when (voice.phase()) {
                RavenVoiceTurnGate.Phase.LISTENING -> {
                    view.animate().rotation(4f).translationY(-2 * density).setDuration(180).start()
                    return
                }
                RavenVoiceTurnGate.Phase.SPEAKING -> {
                    view.animate().scaleX(1.06f).scaleY(1.06f).translationY(-4 * density).setDuration(180).start()
                    return
                }
                RavenVoiceTurnGate.Phase.IDLE -> Unit
            }
            when (session.bodyPose()) {
                RavenLocalChatSession.BodyPose.COMPOSING ->
                    view.animate().translationY(-3 * density).rotation(-3f).setDuration(180).start()
                RavenLocalChatSession.BodyPose.SIGNAL -> if (!voiceEvent)
                    view.animate().translationY(-7 * density).scaleX(1.04f).scaleY(1.04f)
                        .setDuration(160).withEndAction {
                            if (active && voice.phase() == RavenVoiceTurnGate.Phase.IDLE &&
                                session.bodyPose() == RavenLocalChatSession.BodyPose.SIGNAL)
                                view.animate().translationY(0f).scaleX(1f).scaleY(1f)
                                    .setDuration(200).start()
                        }.start() else Unit
                else -> Unit
            }
        }
        renderVoiceBody = { renderBody(true) }
        fun reset(message: String) {
            timeout?.let { main.removeCallbacks(it) }
            timeout = null
            send.isEnabled = true
            input.isEnabled = true
            mic.isEnabled = true
            status.text = message
            renderBody()
        }
        send.setOnClickListener {
            if (!active || selectedPanel.visibility == android.view.View.VISIBLE) return@setOnClickListener
            clearPackPreview()
            retirementPreview = null
            retire.visibility = android.view.View.GONE
            voice.cancelCapture()
            if (!voice.stopSpeech()) {
                status.text = "Playback stop failed. Retry before sending."
                return@setOnClickListener
            }
            val interactive = if (shareWindow.isChecked || shareEye.isChecked) try {
                activity.getSystemService(android.os.PowerManager::class.java)?.isInteractive
            } catch (_: Exception) { null } else null
            val window = if (shareWindow.isChecked)
                RavenCommentaryContext.windowObservation.current(SystemClock.elapsedRealtime(), interactive)
            else null
            val motion = if (shareEye.isChecked && interactive == true) try {
                RavenCommentaryContext.fromSensors(true, null, RavenScreenWatchService.latestMotion(activity)).motion
            } catch (_: Exception) { null } else null
            val pending = session.begin(input.text.toString(), window, motion)
            if (pending == null) {
                status.text = "Enter 1–400 characters; use Preview pinned pack for pack text. Only one message at a time."
                return@setOnClickListener
            }
            val media = if (owner == "KYU" && shareMedia.isChecked && foreground())
                RavenPhoneSceneOS.readSharedMedia(activity, true) else null
            if (media == null) { session.clearMediaContext(); render() }
            val deterministic = session.finishDeterministic(pending, window, motion, media, SystemClock.elapsedRealtime())
            if (deterministic != null) {
                val act = session.takeContextAct()
                var replyStatus = "Offline deterministic reply"
                if (act == RavenLocalChatSession.ContextAct.QUIET_REQUEST && foreground()) {
                    if (quietLease == null) quietLease = RavenInterruptibilityOS.beginSessionQuiet()
                    replyStatus = if (quietLease != null) "Ambient quiet active until this chat loses focus"
                        else "Quiet lease unavailable; no control changed"
                }
                if (act == RavenLocalChatSession.ContextAct.RETIRE_REQUEST && foreground()) {
                    retirementPreview = RavenMetaSceneOS.previewPostedBit(owner, SystemClock.elapsedRealtime())
                    retirementPreview?.let { target ->
                        retire.text = "Retire Clipboard cardio for ${target.subject} in this chat"
                        retire.visibility = android.view.View.VISIBLE
                    }
                    replyStatus = if (retirementPreview != null) "Confirm the specific posted joke below."
                        else "No eligible posted joke target; nothing retired."
                }
                input.setText(""); render(); reset(replyStatus); voice.speak(deterministic)
                return@setOnClickListener
            }
            if (owner == "KYU" && !allowLocalModel.isChecked) {
                session.cancel(pending)
                reset("No deterministic match. Draft preserved. Enable the trusted local model for this question if desired.")
                return@setOnClickListener
            }
            send.isEnabled = false
            input.isEnabled = false
            mic.isEnabled = false
            status.text = "Waiting for local model…"
            renderBody()
            val submitted = worker.submit(pending, RavenLocalChatSession.REPLY_BUDGET_MS, { turn ->
                RavenLlamaLocalProvider.run(turn.request)
            }) { response ->
                if (!active) return@submit
                val text = session.finish(pending, response, RavenLlamaLocalProvider.id)
                if (text != null) { input.setText(""); render(); reset(""); voice.speak(text) }
                else reset("Local reply unavailable or invalid. Your input is still here.")
            }
            if (!submitted) {
                session.cancel(pending)
                reset("Local worker unavailable.")
            } else {
                val expire = Runnable {
                    worker.invalidate()
                    session.cancel(pending)
                    reset("Local reply timed out. Your input is still here.")
                }
                timeout = expire
                if (!main.postDelayed(expire, RavenLocalChatSession.REPLY_BUDGET_MS)) expire.run()
            }
        }
        dialog.setOnDismissListener {
            active = false
            activity.lifecycle.removeObserver(observer)
            if (root.viewTreeObserver.isAlive) root.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
            voice.close()
            timeout?.let { main.removeCallbacks(it) }
            worker.close()
            clearSelectedUi()
            clearRetirement()
            releaseQuiet()
            session.close()
            body?.let {
                it.animate().cancel()
                root.removeView(it)
                when (it) {
                    is android.webkit.WebView -> { it.stopLoading(); it.destroy() }
                    is android.widget.ImageView -> it.setImageDrawable(null)
                }
            }
            input.setText("")
            transcript.text = ""
        }
        dialog.show()
        activity.lifecycle.addObserver(observer)
        root.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)
    }

    private fun makeKyuBody(activity: AppCompatActivity): android.webkit.WebView? {
        var created: android.webkit.WebView? = null
        return try {
            val html = activity.assets.open("ravenos/faeryware/kyu-body.html")
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (html.length > 16_384) return null
            val view = android.webkit.WebView(activity)
            created = view
            view.settings.apply {
                javaScriptEnabled = false
                allowFileAccess = false
                allowContentAccess = false
                blockNetworkLoads = true
                domStorageEnabled = false
            }
            view.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            view.contentDescription = "KYU Faeryware sticker"
            view.isFocusable = false
            view.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            view
        } catch (_: Exception) {
            created?.destroy()
            null
        }
    }
}
