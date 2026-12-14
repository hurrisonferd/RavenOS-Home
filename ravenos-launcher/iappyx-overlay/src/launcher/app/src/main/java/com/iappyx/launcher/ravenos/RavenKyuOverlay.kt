package com.iappyx.launcher.ravenos

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.KeyguardManager
import android.content.*
import android.graphics.*
import android.graphics.drawable.AnimatedImageDrawable
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.ImageView
import android.widget.Toast
import java.nio.ByteBuffer
import kotlin.math.roundToInt

/** Independently opted-in, local artwork only. No Office routing or screen access. */
internal object RavenKyuOverlay {
    private val main = Handler(Looper.getMainLooper())
    private var window: Orb? = null
    private var listening = false
    private fun prefs(c: Context) = c.getSharedPreferences("ravenos_follow_me_kyu", Context.MODE_PRIVATE)
    fun enabled(c: Context) = prefs(c).getBoolean("enabled", false)
    fun mounted() = window != null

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
        val view = ImageView(c).apply {
            contentDescription = "Kyu. Tap for another face or drag to move."
            scaleType = ImageView.ScaleType.FIT_CENTER
            val pad = (5 * density).roundToInt()
            setPadding(pad, pad, pad, pad)
        }
        private fun bytes(name: String) = RavenVisualAssetStore.openOrb(c, name).use { RavenOrbPack.readAsset(name, it) }
        private val hover = ImageDecoder.decodeDrawable(ImageDecoder.createSource(
            ByteBuffer.wrap(bytes("kyu-orb-hover.webp")))) as AnimatedImageDrawable
        private val atlas = bytes("kyu-orb-expressions.png").let {
            requireNotNull(BitmapFactory.decodeByteArray(it, 0, it.size))
        }
        private val float = ObjectAnimator.ofFloat(view, View.TRANSLATION_Y, -4f*density, 4f*density).apply {
            duration = 2400L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
        }
        private var face = -1
        private var ordinal = 0
        private var active = false
        private var dragging = false
        private val check = Runnable { if (window === this) reconcile(c) }
        private val change = Runnable {
            if (window === this && active) {
                if (face == -1) setFace(RavenOrbPresentation.kyuIdleFace(ordinal++))
                else setFace(-1)
            }
        }

        private fun setFace(cell: Int) {
            main.removeCallbacks(change)
            face = cell
            hover.stop()
            if (cell == -1) {
                view.setImageDrawable(hover)
                if (active) hover.start()
            } else view.setImageBitmap(Bitmap.createBitmap(atlas, cell % 4 * 128, cell / 4 * 128, 128, 128))
            if (active) main.postDelayed(change, if (cell == -1) 10400L else 4200L)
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
            hover.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
            setFace(0)
            view.setOnClickListener { setFace((face + 1) % 16) }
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
                if (active) {
                    float.start()
                    setFace(-1)
                } else {
                    float.cancel()
                    view.translationY = 0f
                    setFace(0)
                }
            }
            main.postDelayed(check, if (view.isAttachedToWindow) 1500L else 250L)
        }

        fun close() {
            main.removeCallbacks(check)
            main.removeCallbacks(change)
            float.cancel()
            hover.stop()
            view.setImageDrawable(null)
            runCatching { wm.removeViewImmediate(view) }
        }
    }
}
