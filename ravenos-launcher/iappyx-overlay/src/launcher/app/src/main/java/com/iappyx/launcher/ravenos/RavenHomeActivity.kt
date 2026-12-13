package com.iappyx.launcher.ravenos

import android.app.Dialog
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.iappyx.launcher.LauncherActivity
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * RavenOS-native HOME surface.
 *
 * PERFORMANCE LAW:
 * - first frame does not query every installed application
 * - Office UI is event-driven, not polled every second
 * - app inventory is process-cached and discovered off the UI thread
 * - App Universe virtualizes tiles instead of inflating the whole device at once
 *
 * The mature donor workspace remains RavenOS Studio and is never needed for normal HOME use.
 */
class RavenHomeActivity : AppCompatActivity() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val density by lazy { resources.displayMetrics.density }
    private val clockFormat = DateTimeFormatter.ofPattern("H:mm")
    private val dateFormat = DateTimeFormatter.ofPattern("EEE · MMM d")

    private lateinit var clockView: TextView
    private lateinit var dateView: TextView
    private lateinit var favoritesGrid: GridLayout

    private var favoritesFingerprint = ""
    private var assistPending = false
    private val importOrb = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        val app = applicationContext
        Thread {
            val result = runCatching { RavenVisualAssetStore.importOrb(app, uri) }
            mainHandler.post {
                val visible = result.isSuccess && RavenGoblinVisionOverlay.reloadOrbAssets(app)
                if (!isDestroyed && !isFinishing) {
                    android.widget.Toast.makeText(this,
                        when {
                            visible -> "Kyu's orb imported and displayed."
                            result.isSuccess -> "Kyu's orb verified and stored. Display pending: check Follow-Me, haunt mode and close any preview."
                            else -> "Orb import failed verification. No new artwork activated."
                        },
                        android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private val clockTick = object : Runnable {
        override fun run() {
            renderClock()
            scheduleClockTick()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // ACTION_ASSIST is an explicit visible entry only. Never read context extras.
        if (intent?.action == Intent.ACTION_ASSIST) {
            assistPending = savedInstanceState == null
            setIntent(Intent(Intent.ACTION_MAIN))
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(buildHome())

        RavenHomeAura.attach(this)
        RavenGhostHotspots.attach(this)

        // First paint is intentionally cheap. Expensive app discovery happens afterward.
        renderClock()
        requestAppCatalog()
        mainHandler.post { signalHomeIfNeeded() }
    }

    override fun onStart() {
        super.onStart()
        scheduleClockTick()
    }

    override fun onNewIntent(intent: Intent) {
        if (intent.action == Intent.ACTION_ASSIST) {
            val clean = Intent(Intent.ACTION_MAIN)
            super.onNewIntent(clean)
            setIntent(clean)
            assistPending = true
        } else {
            super.onNewIntent(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        if (assistPending) {
            assistPending = false
            val lock = getSystemService(android.app.KeyguardManager::class.java)
            if (!isFinishing && !isDestroyed && lock?.isKeyguardLocked == false)
                RavenLocalChatDialog.choose(this)
        }
        renderClock()
        requestAppCatalog()
        mainHandler.post { RavenHauntRequirements.evaluateAndSignal(this) }
        // Let the HOME frame win the race; Office service work is never on the critical first draw.
        mainHandler.post { signalHomeIfNeeded() }
    }

    override fun onStop() {
        mainHandler.removeCallbacks(clockTick)
        super.onStop()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(clockTick)
        super.onDestroy()
    }

    private fun buildHome(): View {
        val root = FrameLayout(this).apply { setBackgroundColor(Color.TRANSPARENT) }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(12))
        }
        root.addView(
            column,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            column.setPadding(dp(18), bars.top + dp(12), dp(18), bars.bottom + dp(8))
            insets
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }
        val timeColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        clockView = text("--:--", 52f, RavenSurfaceStyle.pearl, false).apply {
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            includeFontPadding = false
            setShadowLayer(dp(4).toFloat(), 0f, dp(2).toFloat(), 0xCC16131E.toInt())
        }
        dateView = text("", 15f, RavenSurfaceStyle.pearl, false).apply {
            setShadowLayer(dp(3).toFloat(), 0f, dp(1).toFloat(), 0xDD16131E.toInt())
        }
        timeColumn.addView(clockView)
        timeColumn.addView(dateView)
        top.addView(timeColumn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        column.addView(top, top(8))

        column.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))

        favoritesGrid = GridLayout(this).apply {
            columnCount = 4
            alignmentMode = GridLayout.ALIGN_BOUNDS
            useDefaultMargins = false
        }
        column.addView(favoritesGrid, top(5))

        val search = TextView(this).apply {
            text = "⌕  Search apps"
            textSize = 16f
            gravity = Gravity.CENTER_VERTICAL
            setTextColor(Color.WHITE)
            setPadding(dp(18), 0, dp(18), 0)
            background = RavenSurfaceStyle.touch(this@RavenHomeActivity, 0xD9241F2D.toInt(), 24, 0x66504356)
            setOnClickListener { showAppUniverse(true) }
            setOnLongClickListener { RavenCommandPalette.show(this@RavenHomeActivity); true }
        }
        column.addView(
            search,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)).apply { topMargin = dp(12) },
        )

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(4), dp(4), dp(4))
            background = RavenSurfaceStyle.surface(this@RavenHomeActivity, 0xE616131E.toInt(), 24, 0x66504356)
        }
        nav.addView(navButton("▦\nApps") { showAppUniverse(false) }, weight())
        nav.addView(navButton("♫\nSound") { showSoundDeck() }, weight())
        nav.addView(navButton("✦\nStudio") { openStudio() }, weight())
        nav.addView(navButton("R\nMenu") { showRavenMenu() }, weight())
        column.addView(nav, top(8))

        return root
    }

    private fun renderClock() {
        val now = LocalDateTime.now()
        val nextClock = now.format(clockFormat)
        val nextDate = now.format(dateFormat)
        if (clockView.text.toString() != nextClock) clockView.text = nextClock
        if (dateView.text.toString() != nextDate) dateView.text = nextDate
    }

    private fun scheduleClockTick() {
        mainHandler.removeCallbacks(clockTick)
        val now = System.currentTimeMillis()
        val delay = (60_000L - (now % 60_000L)).coerceAtLeast(500L)
        mainHandler.postDelayed(clockTick, delay)
    }

    private fun signalHomeIfNeeded() {
        val snapshot = RavenOfficeStateStore.read(this)
        if (snapshot?.signal == "HOME" && snapshot.detail == "raven-native-home") return
        RavenOfficeBarService.signal(this, "HOME", "raven-native-home")
    }

    private fun requestAppCatalog() {
        RavenAppCatalog.current()?.let {
            rebuildFavorites(it)
            return
        }
        RavenAppCatalog.load(this) { apps ->
            if (!isFinishing && !isDestroyed) rebuildFavorites(apps)
        }
    }

    private fun rebuildFavorites(apps: List<RavenAppCatalog.Entry>) {
        val preferredPackages = listOf(
            "com.openai.chatgpt",
            "com.android.chrome",
            "com.sec.android.app.sbrowser",
            "com.google.android.gm",
            "com.google.android.youtube",
            "com.android.vending",
            "com.samsung.android.messaging",
            "com.google.android.apps.messaging",
            "com.samsung.android.dialer",
            "com.google.android.dialer",
            "com.sec.android.app.camera",
            "com.google.android.GoogleCamera",
        )
        val picked = mutableListOf<RavenAppCatalog.Entry>()
        preferredPackages.forEach { pkg ->
            apps.firstOrNull { it.packageName == pkg }?.let { candidate ->
                if (picked.none { it.packageName == candidate.packageName }) picked += candidate
            }
        }
        apps.forEach { candidate ->
            if (picked.size < 8 && picked.none { it.packageName == candidate.packageName }) picked += candidate
        }
        val chosen = picked.take(8)
        val fingerprint = chosen.joinToString("|") { it.key }
        if (fingerprint == favoritesFingerprint) return
        favoritesFingerprint = fingerprint
        favoritesGrid.removeAllViews()
        chosen.forEach { favoritesGrid.addView(appTile(it, compact = true), gridParams()) }
    }

    private fun showAppUniverse(focusSearch: Boolean) {
        RavenOfficeBarService.signal(this, "APP_UNIVERSE", "raven-native-drawer")
        val dialog = Dialog(this)
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(42), dp(18), dp(18))
            setBackgroundColor(RavenSurfaceStyle.ink)
        }
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(
            text("Apps", 26f, RavenSurfaceStyle.pearl, true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f),
        )
        titleRow.addView(smallButton("×") { dialog.dismiss() })
        shell.addView(titleRow)

        val search = EditText(this).apply {
            hint = "Search apps"
            setHintTextColor(0xFF8F8F9D.toInt())
            setTextColor(Color.WHITE)
            textSize = 16f
            setSingleLine(true)
            setPadding(dp(16), 0, dp(16), 0)
            background = RavenSurfaceStyle.surface(this@RavenHomeActivity, RavenSurfaceStyle.panel, 20)
        }
        shell.addView(
            search,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(14) },
        )

        val grid = GridView(this).apply {
            numColumns = 4
            verticalSpacing = dp(4)
            horizontalSpacing = dp(2)
            stretchMode = GridView.STRETCH_COLUMN_WIDTH
            clipToPadding = false
            setPadding(0, dp(8), 0, dp(12))
        }
        shell.addView(
            grid,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(6) },
        )

        var catalog = RavenAppCatalog.current().orEmpty()
        var visible = catalog
        val adapter = object : BaseAdapter() {
            override fun getCount(): Int = visible.size
            override fun getItem(position: Int): RavenAppCatalog.Entry = visible[position]
            override fun getItemId(position: Int): Long = visible[position].key.hashCode().toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View =
                appTile(visible[position], compact = false) { dialog.dismiss() }
        }
        grid.adapter = adapter

        fun render(query: String) {
            val q = query.trim().lowercase()
            visible = catalog.asSequence()
                .filter { q.isBlank() || it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
                .take(320)
                .toList()
            adapter.notifyDataSetChanged()
        }

        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                render(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        render("")

        if (catalog.isEmpty()) {
            RavenAppCatalog.load(this) { apps ->
                if (!dialog.isShowing && isFinishing) return@load
                catalog = apps
                render(search.text?.toString().orEmpty())
            }
        }

        dialog.setContentView(shell)
        dialog.setOnShowListener {
            dialog.window?.apply {
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }
            if (focusSearch) {
                search.requestFocus()
                search.post {
                    getSystemService(InputMethodManager::class.java)
                        ?.showSoftInput(search, InputMethodManager.SHOW_IMPLICIT)
                }
            }
        }
        dialog.show()
    }

    private fun showSoundDeck() {
        val state = RavenSystemDeck.snapshot(this)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun addSlider(label: String, value: Int, setter: (Int) -> Unit) {
            val t = text("$label  $value%", 13f, Color.WHITE, true)
            box.addView(t, top(8))
            box.addView(SeekBar(this).apply {
                max = 100
                progress = value
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                        t.text = "$label  $progress%"
                    }
                    override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                    override fun onStopTrackingTouch(seekBar: SeekBar?) { setter(progress) }
                })
            })
        }
        addSlider("MEDIA", state.media.percent) { RavenSystemDeck.setMediaPercent(this, it) }
        addSlider("RING", state.ring.percent) { RavenSystemDeck.setRingPercent(this, it) }
        addSlider("ALARM", state.alarm.percent) { RavenSystemDeck.setAlarmPercent(this, it) }
        addSlider("NOTIFICATIONS", state.notification.percent) { RavenSystemDeck.setNotificationPercent(this, it) }
        val modes = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        modes.addView(modeButton("Normal", AudioManager.RINGER_MODE_NORMAL), weight())
        modes.addView(modeButton("Vibrate", AudioManager.RINGER_MODE_VIBRATE), weight(6))
        modes.addView(modeButton("Silent", AudioManager.RINGER_MODE_SILENT), weight(6))
        box.addView(modes, top(8))
        AlertDialog.Builder(this)
            .setTitle("Sound")
            .setView(box)
            .setPositiveButton("Done", null)
            .show()
        RavenOfficeBarService.signal(this, "SYSTEM_DECK", "sound-deck")
    }

    private fun showRavenMenu() {
        val actions: List<Pair<String, () -> Unit>> = listOf(
            "ChatOS" to { RavenLocalChatDialog.choose(this); Unit },
            "Summon member" to { RavenSummoningWheel.show(this); Unit },
            "Import Kyu’s orb" to { importOrb.launch(arrayOf("*/*")); Unit },
            "Recent hauntings" to { RavenOfficeFeed.show(this); Unit },
            "Whole-phone senses" to { RavenWholePhonePanel.show(this); Unit },
            "Command palette" to { RavenCommandPalette.show(this); Unit },
            "Ghost hotspots (optional)" to { RavenGhostHotspots.toggle(this); Unit },
            "Tasker / Automation" to { RavenTaskerBridge.showSetup(this); Unit },
            "Office auto" to { RavenOfficeBarService.auto(this); Unit },
            "Cycle haunt" to { RavenOfficeBarService.cycleHaunt(this); Unit },
            "Sleep office" to { RavenOfficeBarService.disable(this); Unit },
        )
        RavenSurfaceStyle.menu(this, "RavenOS", actions.map { it.first }) { which ->
            actions[which].second.invoke()
        }
    }

    private fun openStudio() {
        RavenOfficeBarService.signal(this, "STUDIO", "open-workshop")
        startActivity(
            Intent(this, LauncherActivity::class.java)
                .putExtra(EXTRA_OPEN_STUDIO, true)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        )
    }

    private fun launch(entry: RavenAppCatalog.Entry) {
        RavenOfficeBarService.signal(this, "APP_LAUNCH", "package:${entry.packageName}")
        try {
            startActivity(Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(entry.packageName, entry.activityName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (_: Throwable) {}
    }

    private fun appTile(
        entry: RavenAppCatalog.Entry,
        compact: Boolean,
        afterLaunch: (() -> Unit)? = null,
    ): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(if (compact) 4 else 10), dp(4), dp(if (compact) 4 else 10))
            val icon = ImageView(this@RavenHomeActivity).apply {
                setImageDrawable(RavenAppCatalog.icon(this@RavenHomeActivity, entry))
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            addView(icon, LinearLayout.LayoutParams(dp(if (compact) 48 else 54), dp(if (compact) 48 else 54)))
            addView(
                text(entry.label, 12f, RavenSurfaceStyle.pearl, false).apply {
                    gravity = Gravity.CENTER
                    maxLines = 1
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    if (compact) setShadowLayer(dp(3).toFloat(), 0f, dp(1).toFloat(), 0xEE16131E.toInt())
                },
                top(4),
            )
            setOnLongClickListener { RavenPossessedPopup.show(this@RavenHomeActivity, entry); true }
            setOnClickListener {
                launch(entry)
                afterLaunch?.invoke()
            }
        }
    }

    private fun modeButton(label: String, mode: Int): Button = smallButton(label) {
        RavenSystemDeck.setRingerMode(this, mode)
    }

    private fun navButton(label: String, click: () -> Unit): Button = Button(this).apply {
        text = android.text.SpannableString(label).apply {
            val end = label.indexOf('\n')
            if (end > 0) {
                setSpan(android.text.style.RelativeSizeSpan(1.5f), 0, end, 33)
                setSpan(android.text.style.ForegroundColorSpan(RavenSurfaceStyle.rose), 0, end, 33)
            }
        }
        contentDescription = label.substringAfter('\n')
        isAllCaps = false
        textSize = 12f
        minWidth = 0
        minimumWidth = 0
        minHeight = 0
        minimumHeight = 0
        setPadding(0, 0, 0, 0)
        gravity = Gravity.CENTER
        setTextColor(RavenSurfaceStyle.pearl)
        background = RavenSurfaceStyle.touch(this@RavenHomeActivity, Color.TRANSPARENT, 18, 0)
        setOnClickListener { click() }
    }

    private fun smallButton(label: String, click: () -> Unit): Button = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 11f
        minWidth = 0
        minimumWidth = 0
        setTextColor(Color.WHITE)
        background = RavenSurfaceStyle.touch(this@RavenHomeActivity)
        setPadding(dp(10), 0, dp(10), 0)
        setOnClickListener { click() }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun rounded(color: Int, radiusDp: Int, strokeColor: Int): GradientDrawable = GradientDrawable().apply {
        cornerRadius = dp(radiusDp).toFloat()
        setColor(color)
        setStroke(dp(1), strokeColor)
    }

    private fun gridParams(): GridLayout.LayoutParams = GridLayout.LayoutParams().apply {
        width = 0
        height = ViewGroup.LayoutParams.WRAP_CONTENT
        columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
        setMargins(dp(2), dp(2), dp(2), dp(2))
    }

    private fun top(value: Int): LinearLayout.LayoutParams = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT,
    ).apply { topMargin = dp(value) }

    private fun left(value: Int): LinearLayout.LayoutParams = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT,
        dp(42),
    ).apply { marginStart = dp(value) }

    private fun weight(startMargin: Int = 0): LinearLayout.LayoutParams = LinearLayout.LayoutParams(
        0,
        dp(56),
        1f,
    ).apply { marginStart = dp(startMargin) }

    private fun dp(value: Int): Int = (value * density).toInt()

    companion object {
        const val EXTRA_OPEN_STUDIO = "RAVEN_OPEN_STUDIO"
    }
}
