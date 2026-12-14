package com.iappyx.launcher.ravenos

import android.graphics.Color
import android.media.AudioManager
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ArrayAdapter
import android.widget.AdapterView
import android.widget.Spinner
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import com.iappyx.launcher.LauncherActivity

/** Native utility-first first surface inside the RavenOS Studio/command page. */
class RavenSystemDeckPane(
    private val activity: LauncherActivity,
) : ScrollView(activity) {
    private val root = LinearLayout(activity)
    private val dp = resources.displayMetrics.density
    private lateinit var readinessView: TextView
    private lateinit var navigationView: TextView
    private lateinit var hauntView: TextView
    private lateinit var hauntSelector: Spinner
    private lateinit var traceView: TextView
    private lateinit var integrityView: TextView

    init {
        isFillViewport = true
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(px(16), px(20), px(16), px(32))
        root.setBackgroundColor(RavenSurfaceStyle.ink)
        addView(root, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        root.addView(text("RavenOS Studio", 28f, RavenSurfaceStyle.pearl, true))
        root.addView(text("Your home. Your haunting.", 14f, RavenSurfaceStyle.muted, false), top(3))

        val hauntCard = card()
        hauntCard.addView(section("Haunt intensity"), top(0))
        hauntView = text(hauntText(), 13f, 0xFFD5D5DF.toInt(), true)
        hauntCard.addView(hauntView, top(8))
        val modes = RavenHauntMode.entries
        hauntSelector = Spinner(activity).apply {
            contentDescription = "Haunt intensity"
            setPopupBackgroundDrawable(RavenSurfaceStyle.surface(activity, RavenSurfaceStyle.ink, 16))
            adapter = object : ArrayAdapter<String>(activity, android.R.layout.simple_spinner_item, modes.map { it.label }) {
                override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup): View =
                    super.getView(position, convertView, parent).apply {
                        (this as TextView).setTextColor(RavenSurfaceStyle.pearl)
                        setPadding(px(14), px(10), px(14), px(10))
                    }
                override fun getDropDownView(position: Int, convertView: View?, parent: android.view.ViewGroup): View =
                    super.getDropDownView(position, convertView, parent).apply {
                        (this as TextView).setTextColor(RavenSurfaceStyle.pearl)
                        setPadding(px(16), px(12), px(16), px(12))
                    }
            }.apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
            setSelection(RavenHauntModeStore.get(activity).ordinal, false)
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    val mode = modes.getOrNull(position) ?: return
                    if (mode != RavenHauntModeStore.get(activity)) setHaunt(mode)
                }
            }
        }
        hauntCard.addView(hauntSelector, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, px(52)))

        val modelCard = card()
        modelCard.addView(section("Local intelligence"), top(0))
        val localStatus = text("", 12f, 0xFFD5D5DF.toInt(), true)
        fun refreshLocalStatus() {
            localStatus.text = if (RavenCommentaryProvider.current() == null)
                "OFF · deterministic commentary"
            else "CONFIGURED · local runtime health not verified"
        }
        refreshLocalStatus()
        modelCard.addView(localStatus, top(8))
        modelCard.addView(text("Optional local server (127.0.0.1:9931). Sends resident, event, style and coarse sensor facts only; no screenshots, notification bodies or private memory. Off after restart. Deterministic fallback.", 11f, 0xFFAAAABA.toInt(), false), top(4))
        fun localActionLabel() = if (RavenCommentaryProvider.current() == null) "Enable local model" else "Disable local model"
        modelCard.addView(button(localActionLabel()) { view ->
            RavenLocalCommentary.install(if (RavenCommentaryProvider.current() == null) RavenLlamaLocalProvider else null)
            refreshLocalStatus()
            (view as Button).text = localActionLabel()
        }, top(8))

        val awareness = expandable("Awareness & permissions")
        awareness.addView(section("Explicit and revocable"), top(0))
        awareness.addView(text("Haunt intensity never grants permissions. Calm and Lived-in suppress the Office overlay; Haunted and above require separately enabled overlay access and Follow-Me Office.", 12f, RavenSurfaceStyle.muted, false), top(6))
        awareness.addView(text("RavenOS can become aggressively context-aware without hiding what it can see. Each Android special-access lane is granted separately and can be revoked in Settings.", 13f, 0xFFD5D5DF.toInt(), false), top(8))
        awareness.addView(button("INSPECT OMNI AWARENESS") {
            RavenPermissionDeck.showOmniAwareness(activity)
        }, top(10))
        awareness.addView(button("FOREGROUND APP AWARENESS") {
            RavenPermissionDeck.openForegroundAwareness(activity)
        }, top(10))
        awareness.addView(text("Package/window transitions only. The RavenOS service is configured with canRetrieveWindowContent=false; it does not read page text or typed input.", 11f, 0xFFAAAABA.toInt(), false), top(3))
        awareness.addView(button("NOTIFICATION SOURCE AWARENESS") {
            RavenPermissionDeck.openNotificationAwareness(activity)
        }, top(8))
        awareness.addView(text("Lets RavenOS route from notification source metadata. Office Bar does not consume title/body text in this path.", 11f, 0xFFAAAABA.toInt(), false), top(3))
        awareness.addView(button("OVERLAY / FOLLOW-ME ACCESS") {
            RavenPermissionDeck.openOverlayAccess(activity)
        }, top(8))
        awareness.addView(button("ENABLE FOLLOW-ME OFFICE") {
            if (RavenFollowMeOverlay.enable(activity)) {
                RavenOfficeBarService.enable(activity)
                RavenOfficeBarService.signal(activity, "SYSTEM_DECK", "follow-me-enabled")
                updateReadiness()
                updateIntegrity()
            } else {
                RavenPermissionDeck.openOverlayAccess(activity)
            }
        }, top(6))
        awareness.addView(text("Projects the routed office member as a small draggable overlay across apps. It sees only the already-routed Office state; it does not read the app underneath it.", 11f, 0xFFAAAABA.toInt(), false), top(3))
        awareness.addView(button("HIDE FOLLOW-ME OFFICE") {
            RavenFollowMeOverlay.disable(activity)
            RavenOfficeBarService.signal(activity, "SYSTEM_DECK", "follow-me-disabled")
            updateReadiness()
            updateIntegrity()
        }, top(6))
        awareness.addView(button("ENABLE FOLLOW-ME KYU") {
            RavenKyuOverlay.enable(activity)
            updateReadiness()
        }, top(12))
        awareness.addView(text("Drag Kyu to move her. Tap to cycle 30 animations. She reacts to Office events and permitted playback even with the Office overlay hidden.", 11f, 0xFFAAAABA.toInt(), false), top(3))
        awareness.addView(button("ENABLE CHIBI KYU") {
            RavenKyuOverlay.enableChibi(activity)
            updateReadiness()
        }, top(8))
        awareness.addView(text("Private-pack hover pilot. Replaces the orb, keeps Office independent. Drag to move; autonomous movement currently requires fresh launcher-home evidence.", 11f, 0xFFAAAABA.toInt(), false), top(3))
        awareness.addView(button("TOGGLE CHIBI ROAMING") {
            RavenKyuOverlay.setChibiRoaming(activity, !RavenKyuOverlay.chibiRoaming(activity))
            updateReadiness()
        }, top(6))
        awareness.addView(button("HIDE FOLLOW-ME KYU") {
            RavenKyuOverlay.disable(activity)
            updateReadiness()
        }, top(6))
        awareness.addView(button("APP PERMISSION DETAILS") {
            RavenPermissionDeck.openAppDetails(activity)
        }, top(8))

        val setup = expandable("Launcher & Office")
        setup.addView(section("NAVIGATION / ERGONOMICS"), top(24))
        navigationView = text(RavenGesturePrefs.summary(activity), 12f, 0xFFD5D5DF.toInt(), true)
        setup.addView(navigationView, top(8))
        setup.addView(text("Tap the small R edge tab from anywhere in RavenOS for explicit navigation. Long-press it for gesture settings. Vertical gestures can be remapped or disabled completely.", 11f, 0xFFAAAABA.toInt(), false), top(4))
        setup.addView(button("OPEN RAVEN MENU") {
            RavenMenu.open(activity)
        }, top(8))
        setup.addView(button("CONFIGURE GESTURES") {
            RavenGesturePrefs.showDialog(activity)
            updateNavigation()
        }, top(6))
        setup.addView(button("RESET GESTURES") {
            RavenGesturePrefs.reset(activity)
            updateNavigation()
            RavenOfficeBarService.signal(activity, "NAVIGATION", "gesture-defaults-restored")
        }, top(6))

        setup.addView(section("ACTIVATION / SURVIVAL"), top(26))
        readinessView = text(readinessText(), 12f, 0xFFD5D5DF.toInt(), false)
        setup.addView(readinessView, top(8))
        setup.addView(button("MAKE RAVENOS DEFAULT HOME") {
            RavenPermissionDeck.requestDefaultHome(activity)
            RavenOfficeBarService.signal(activity, "SYSTEM_DECK", "default-home-requested")
        }, top(10))
        setup.addView(button("WAKE OFFICE BAR") {
            RavenPermissionDeck.ensureOfficeBarNotifications(activity)
            RavenOfficeBarService.enable(activity)
            RavenOfficeBarService.signal(activity, "SYSTEM_DECK", "office-bar-wake")
            updateReadiness()
            updateIntegrity()
        }, top(6))
        setup.addView(button("SLEEP OFFICE BAR") {
            RavenOfficeBarService.disable(activity)
            updateReadiness()
            updateIntegrity()
        }, top(6))
        setup.addView(button("BACKGROUND / BATTERY SURVIVAL") {
            RavenPermissionDeck.openBatteryOptimization(activity)
        }, top(6))
        setup.addView(button("RUN LOCAL RAVENOS CANARY") {
            val snap = RavenAwarenessStatus.snapshot(activity)
            readinessView.text = readinessText(snap) + "\n\nLOCAL CANARY: ${snap.compact()}"
            RavenOfficeBarService.signal(activity, "SYSTEM_DECK", "canary:${snap.passed}/${snap.total}")
            updateIntegrity()
        }, top(6))

        setup.addView(section("OFFICE BAR"), top(28))
        setup.addView(text("The always-on Office Bar changes owner, emoji, accent and deterministic author's note as RavenOS context changes.", 13f, 0xFFD5D5DF.toInt(), false), top(8))
        setup.addView(button("ENABLE OFFICE BAR NOTIFICATIONS") {
            RavenPermissionDeck.ensureOfficeBarNotifications(activity)
            RavenOfficeBarService.enable(activity)
            RavenOfficeBarService.signal(activity, "SYSTEM_DECK", "notification-permission-requested")
            updateIntegrity()
        }, top(10))
        setup.addView(button("PING SYSTEM DECK") {
            RavenOfficeBarService.signal(activity, "SYSTEM_DECK", "manual-ping")
            updateIntegrity()
        }, top(6))

        val audioPanel = expandable("Audio controls")
        rebuildAudio(audioPanel)

        val diagnostics = expandable("Advanced diagnostics")
        diagnostics.addView(section("OFFICE FLIGHT RECORDER"), top(28))
        traceView = text(RavenOfficeTraceStore.compact(activity), 11f, 0xFFC8C8D4.toInt(), false)
        diagnostics.addView(traceView, top(8))
        diagnostics.addView(text("Bounded local routing receipts only. No cloud sync, no app body text, no keystrokes.", 10f, 0xFF9292A4.toInt(), false), top(4))
        diagnostics.addView(button("REFRESH OFFICE TRACE") { updateTrace() }, top(8))
        diagnostics.addView(button("CLEAR OFFICE TRACE") {
            RavenOfficeTraceStore.clear(activity)
            updateTrace()
            RavenOfficeBarService.signal(activity, "SYSTEM_DECK", "office-trace-cleared")
        }, top(6))

        diagnostics.addView(section("SURFACE INTEGRITY"), top(28))
        integrityView = text(RavenSurfaceIntegrity.compact(activity), 10f, 0xFFC8C8D4.toInt(), false)
        diagnostics.addView(integrityView, top(8))
        diagnostics.addView(text("RENDERED = RavenOS updated an owned native View. POSTED = Android accepted the Office Bar foreground notification. DISPATCHED = state was sent to a WebView/cross-process channel. CONSUMED = RavenOS-owned JavaScript applied the canonical state and called back with its exact updatedAt. No optimistic sync claims.", 10f, 0xFF9292A4.toInt(), false), top(4))
        diagnostics.addView(button("REFRESH SURFACE INTEGRITY") { updateIntegrity() }, top(8))
        diagnostics.addView(button("CLEAR SURFACE INTEGRITY") {
            RavenSurfaceIntegrity.clear(activity)
            updateIntegrity()
        }, top(6))


    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (hasWindowFocus) {
            RavenKyuOverlay.reconcile(activity)
            updateReadiness()
        }
    }

    fun refresh() {
        updateReadiness()
        updateNavigation()
        updateHaunt()
        updateTrace()
        updateIntegrity()
    }

    private fun setHaunt(mode: RavenHauntMode) {
        RavenOfficeBarService.setHaunt(activity, mode)
        updateHaunt()
        updateReadiness()
        updateIntegrity()
    }

    private fun updateNavigation() {
        navigationView.text = RavenGesturePrefs.summary(activity)
    }

    private fun updateHaunt() {
        hauntView.text = hauntText()
        val position = RavenHauntModeStore.get(activity).ordinal
        if (::hauntSelector.isInitialized && hauntSelector.selectedItemPosition != position)
            hauntSelector.setSelection(position, false)
    }

    private fun updateTrace() {
        traceView.text = RavenOfficeTraceStore.compact(activity)
    }

    private fun updateIntegrity() {
        integrityView.text = RavenSurfaceIntegrity.compact(activity)
    }

    private fun hauntText(): String {
        val mode = RavenHauntModeStore.get(activity)
        return "Companion behavior · ${mode.label}"
    }

    private fun updateReadiness() {
        readinessView.text = readinessText()
    }

    private fun readinessText(snapshot: RavenAwarenessSnapshot = RavenAwarenessStatus.snapshot(activity)): String = buildString {
        append("MAX AWARENESS READINESS  ${snapshot.passed}/${snapshot.total}\n")
        append("FOLLOW-ME KYU  ").append(if (RavenKyuOverlay.mounted()) "ON" else if (RavenKyuOverlay.enabled(activity)) "WAITING" else "OFF").append('\n')
        append("KYU FORM  ").append(if (RavenKyuOverlay.chibiSelected(activity)) "CHIBI PILOT" else "ORB").append('\n')
        append("CHIBI ROAMING  ").append(onOff(RavenKyuOverlay.chibiRoaming(activity))).append('\n')
        append("CHIBI ARTWORK  ").append(if (RavenKyuPlayer.chibiReady(activity)) "AVAILABLE" else "NOT STAGED").append('\n')
        append("APP  ").append(snapshot.applicationId).append('\n')
        append("DEFAULT HOME  ").append(onOff(snapshot.defaultHome)).append('\n')
        append("OFFICE BAR  ").append(onOff(snapshot.officeBarEnabled)).append('\n')
        append("NOTIFICATION PERMISSION  ").append(onOff(snapshot.notificationPermission)).append('\n')
        append("FOREGROUND AWARENESS  ").append(onOff(snapshot.foregroundAwareness)).append('\n')
        append("NOTIFICATION AWARENESS  ").append(onOff(snapshot.notificationAwareness)).append('\n')
        append("OVERLAY ACCESS  ").append(onOff(snapshot.overlayAccess)).append('\n')
        append("FOLLOW-ME OFFICE  ").append(onOff(snapshot.followMeEnabled)).append('\n')
        val mode = RavenHauntModeStore.get(activity)
        append("HAUNT MODE  ").append(mode.label).append('\n')
        append("ROUTING  foreground=").append(onOff(mode.foregroundRouting))
        append(" · notification=").append(onOff(mode.notificationRouting))
        append(" · follow=").append(onOff(mode.followMe))
    }

    private fun onOff(value: Boolean): String = if (value) "ON" else "OFF"

    private fun rebuildAudio(panel: LinearLayout) {
        val state = RavenSystemDeck.snapshot(activity)
        addSlider(panel, "MEDIA", state.media.percent) { RavenSystemDeck.setMediaPercent(activity, it) }
        addSlider(panel, "RING", state.ring.percent) { RavenSystemDeck.setRingPercent(activity, it) }
        addSlider(panel, "ALARM", state.alarm.percent) { RavenSystemDeck.setAlarmPercent(activity, it) }
        addSlider(panel, "NOTIFICATIONS", state.notification.percent) { RavenSystemDeck.setNotificationPercent(activity, it) }

        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        row.addView(modeButton("NORMAL", AudioManager.RINGER_MODE_NORMAL), weight())
        row.addView(modeButton("VIBRATE", AudioManager.RINGER_MODE_VIBRATE), weight())
        row.addView(modeButton("SILENT", AudioManager.RINGER_MODE_SILENT), weight())
        panel.addView(row, top(14))
    }

    private fun addSlider(panel: LinearLayout, label: String, initial: Int, setter: (Int) -> Unit) {
        val labelView = text("$label  $initial%", 13f, Color.WHITE, true)
        panel.addView(labelView, top(13))
        val seek = SeekBar(activity).apply {
            max = 100
            progress = initial
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    labelView.text = "$label  $progress%"
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {
                    setter(progress)
                }
            })
        }
        panel.addView(seek, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    private fun modeButton(label: String, mode: Int): Button = button(label) {
        RavenSystemDeck.setRingerMode(activity, mode)
    }

    private fun expandable(label: String): LinearLayout {
        val panel = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            background = RavenSurfaceStyle.surface(activity)
            setPadding(px(14), px(14), px(14), px(14))
        }
        root.addView(button("$label ▸") { view ->
            val opening = panel.visibility != View.VISIBLE
            panel.visibility = if (opening) View.VISIBLE else View.GONE
            (view as Button).text = "$label " + if (opening) "▾" else "▸"
        }, top(12))
        root.addView(panel, top(6))
        return panel
    }

    private fun card(): LinearLayout = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        background = RavenSurfaceStyle.surface(activity)
        setPadding(px(14), px(16), px(14), px(14))
        root.addView(this, top(14))
    }

    private fun section(label: String): TextView = text(label, 16f, RavenSurfaceStyle.rose, true)

    private fun button(label: String, click: (View) -> Unit): Button = Button(activity).apply {
        text = if (label == label.uppercase()) label.lowercase().replaceFirstChar { it.uppercase() } else label
        isAllCaps = false
        textSize = 14f
        gravity = Gravity.CENTER
        minHeight = px(48)
        minimumHeight = px(48)
        setPadding(px(8), px(8), px(8), px(8))
        setTextColor(RavenSurfaceStyle.pearl)
        background = RavenSurfaceStyle.touch(activity)
        setOnClickListener(click)
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean): TextView = TextView(activity).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }

    private fun top(value: Int): LinearLayout.LayoutParams = LinearLayout.LayoutParams(
        LayoutParams.MATCH_PARENT,
        LayoutParams.WRAP_CONTENT,
    ).apply { topMargin = px(value) }

    private fun weight(): LinearLayout.LayoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
    private fun px(value: Int): Int = (value * dp).toInt()
}
