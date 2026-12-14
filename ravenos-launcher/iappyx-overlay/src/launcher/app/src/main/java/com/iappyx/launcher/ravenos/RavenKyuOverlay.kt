package com.iappyx.launcher.ravenos

import android.animation.ValueAnimator
import android.app.KeyguardManager
import android.content.*
import android.graphics.*
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.Toast
import kotlin.math.roundToInt

/** Independent orb. Only coarse categories from existing posted events, no screen content. */
internal object RavenKyuOverlay {
    private val main = Handler(Looper.getMainLooper())
    private var window: Orb? = null
    private var listening = false
    private fun prefs(c: Context) = c.getSharedPreferences("ravenos_follow_me_kyu", Context.MODE_PRIVATE)
    fun enabled(c: Context) = prefs(c).getBoolean("enabled", false)
    fun mounted() = window != null

    fun posted(event: String, tags: Set<String>, visual: String, burst: Boolean,
               trusted: Boolean, quiet: Boolean, spoken: Boolean) {
        window?.let { orb ->
            if (orb.active && !orb.dragging)
                orb.cycle.cue(SystemClock.uptimeMillis(),event,tags,visual,burst,trusted,quiet,spoken)?.let(orb.view::select)
        }
    }
    fun previewWaiting(waiting: Boolean) {
        window?.let { orb ->
            if (!orb.active || orb.dragging) return
            val now = SystemClock.uptimeMillis()
            (if (waiting) orb.cycle.waiting(now) else orb.cycle.ready(now))?.let(orb.view::select)
        }
    }

    fun enable(c: android.app.Activity) {
        prefs(c).edit().putBoolean("enabled", true).apply()
        if (!Settings.canDrawOverlays(c)) {
            prefs(c).edit().putBoolean("pending", true).apply()
            RavenPermissionDeck.openOverlayAccess(c)
        } else reconcile(c)
    }

    fun disable(c: Context) {
        prefs(c).edit().putBoolean("enabled", false).putBoolean("pending", false).apply()
        reconcile(c)
    }

    private val events = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) detach(context)
            else reconcile(context)
        }
    }

    private fun detach(c: Context) {
        val old = window ?: return
        window = null
        old.close()
        RavenGoblinVisionOverlay.refreshEye(c.applicationContext)
    }

    fun reconcile(context: Context) {
        val c = context.applicationContext
        val granted = Settings.canDrawOverlays(c)
        if (!enabled(c) || !granted) {
            detach(c)
            if (listening) c.unregisterReceiver(events)
            listening = false
            if (!granted && enabled(c) && !prefs(c).getBoolean("pending", false))
                prefs(c).edit().putBoolean("enabled", false).apply()
            return
        }
        if (!listening) {
            prefs(c).edit().putBoolean("pending", false).apply()
            val filter = IntentFilter(Intent.ACTION_SCREEN_OFF).apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_CONFIGURATION_CHANGED)
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            }
            androidx.core.content.ContextCompat.registerReceiver(c, events, filter,
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
            listening = true
        }
        if (c.getSystemService(PowerManager::class.java)?.isInteractive != true ||
            c.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked != false) {
            detach(c)
            return
        }
        try {
            if (window == null) {
                val orb = Orb(c)
                orb.show()
                window = orb
                RavenGoblinVisionOverlay.refreshEye(c)
            }
            window?.refresh()
        } catch (_: Exception) {
            disable(c)
            Toast.makeText(c, "Kyu unavailable. Check overlay access and bundled artwork.", Toast.LENGTH_LONG).show()
        }
    }

    private class Orb(val c: Context) {
        val wm = c.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val power = c.getSystemService(PowerManager::class.java)
        val density = c.resources.displayMetrics.density
        val size = (88 * density).roundToInt()
        val store = prefs(c)
        val params = WindowManager.LayoutParams(size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.LEFT }
        val view = RavenKyuPlayer(c).apply {
            contentDescription = "Kyu. Tap to cycle animations or drag to move."
        }
        var cycle = RavenKyuCycle()
        var active = false
        var dragging = false
        private val check = Runnable { if (window === this) reconcile(c) }
        private var playing = false
        private val change = object : Runnable {
            override fun run() {
                if (window !== this@Orb || !active) return
                if (!dragging) cycle.tick(SystemClock.uptimeMillis(),playing)?.let(view::select)
                main.postDelayed(this,160L)
            }
        }
        private fun tap() {
            if (active) view.select(cycle.tap(SystemClock.uptimeMillis()))
        }

        private fun relocate(x: Int, y: Int, update: Boolean) {
            val bounds = if (Build.VERSION.SDK_INT >= 30) wm.currentWindowMetrics.run {
                val b = bounds
                val i = windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                Point(b.width() - i.left - i.right, b.height() - i.top - i.bottom)
            } else Point().also { wm.defaultDisplay.getSize(it) }
            val nx = RavenOrbPresentation.kyuPosition(x, bounds.x, size)
            val ny = RavenOrbPresentation.kyuPosition(y, bounds.y, size)
            if (params.x == nx && params.y == ny) return
            params.x = nx
            params.y = ny
            if (update) wm.updateViewLayout(view, params)
        }

        fun show() {
            relocate(store.getInt("x", (16*density).toInt()), store.getInt("y", (260*density).toInt()), false)
            view.setOnClickListener { tap() }
            val slop = ViewConfiguration.get(c).scaledTouchSlop
            var downX = 0f
            var downY = 0f
            var x = 0
            var y = 0
            view.setOnTouchListener { _, e ->
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = e.rawX
                        downY = e.rawY
                        x = params.x
                        y = params.y
                        dragging = false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = e.rawX - downX
                        val dy = e.rawY - downY
                        if (dx*dx + dy*dy > slop*slop) dragging = true
                        if (dragging) try {
                            relocate(x + dx.roundToInt(), y + dy.roundToInt(), true)
                        } catch (_: Exception) { disable(c) }
                    }
                    MotionEvent.ACTION_UP -> {
                        if (dragging) store.edit().putInt("x", params.x).putInt("y", params.y).apply()
                        else view.performClick()
                        dragging = false
                    }
                    MotionEvent.ACTION_CANCEL -> dragging = false
                }
                true
            }
            wm.addView(view, params)
        }

        fun refresh() {
            main.removeCallbacks(check)
            if (!dragging) relocate(params.x, params.y, true)
            val animate = RavenOrbPresentation.motionAllowed(view.isAttachedToWindow, view.isShown,
                power?.isInteractive == true, c.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == false,
                ValueAnimator.areAnimatorsEnabled(), power?.isPowerSaveMode != false, false,
                power == null || power.currentThermalStatus >= PowerManager.THERMAL_STATUS_MODERATE)
            if (animate != active) {
                active = animate
                main.removeCallbacks(change)
                cycle = RavenKyuCycle()
                view.motion(active)
                if (active) main.post(change)
            }
            // Reuse existing media permission and quiet gates. Never retain session text.
            playing = active && RavenOfficeBarService.canReactToMusic(c) &&
                RavenMediaSessionSenseOS.ambientSnapshot(c).let { it.available && it.playing }
            main.postDelayed(check, if (view.isAttachedToWindow) 1500L else 250L)
        }

        fun close() {
            main.removeCallbacks(check)
            main.removeCallbacks(change)
            active = false
            view.close()
            runCatching { wm.removeViewImmediate(view) }
        }
    }
}
