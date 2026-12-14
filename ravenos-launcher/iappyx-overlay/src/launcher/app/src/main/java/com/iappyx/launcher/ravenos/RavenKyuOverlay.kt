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
import com.iappyx.launcher.ravenos.RavenKyuChibiPolicy.Activity
import com.iappyx.launcher.ravenos.RavenKyuChibiPolicy.Pose
import com.iappyx.launcher.ravenos.RavenKyuChibiPolicy.Kind
import com.iappyx.launcher.ravenos.RavenKyuChibiPolicy.Clip

/** Independent orb. Only coarse categories from existing posted events, no screen content. */
internal object RavenKyuOverlay {
    private val main = Handler(Looper.getMainLooper())
    private var window: Orb? = null
    private var listening = false
    // Own launcher window lifecycle only; no retained Activity, window content or new permission.
    private var focusedHome: Any? = null
    fun homeFocus(owner: Any, visible: Boolean) {
        if (visible) focusedHome = owner
        else if (focusedHome === owner) focusedHome = null
        else return
        if (!visible) window?.takeIf { it.chibi }?.homeFocusLost()
    }
    private fun prefs(c: Context) = c.getSharedPreferences("ravenos_follow_me_kyu", Context.MODE_PRIVATE)
    fun enabled(c: Context) = prefs(c).getBoolean("enabled", false)
    fun mounted() = window != null
    fun chibiSelected(c: Context) = prefs(c).getBoolean("chibi", false)
    fun chibiMounted() = window?.chibi == true
    fun chibiRoaming(c: Context) = prefs(c).getBoolean("chibi_roam", false)
    fun setChibiRoaming(c: Context, on: Boolean) {
        prefs(c).edit().putBoolean("chibi_roam", on).apply()
        if (!on) window?.cancelTravel()
    }
    fun chibiActivity(): String = window?.takeIf { it.chibi }?.activityLabel() ?: "UNKNOWN"
    fun observeForeground(c: Context, activity: Activity) {
        if (!RavenHauntModeStore.get(c).foregroundRouting) return
        window?.takeIf { it.chibi && it.active }?.foreground(activity, SystemClock.uptimeMillis())
    }
    fun clearForeground() { window?.takeIf { it.chibi }?.foreground(Activity.UNKNOWN, SystemClock.uptimeMillis()) }

    fun posted(event: String, tags: Set<String>, visual: String, burst: Boolean,
               trusted: Boolean, quiet: Boolean, spoken: Boolean) {
        window?.let { orb ->
            if (!orb.chibi && orb.active && !orb.dragging)
                orb.cycle.cue(SystemClock.uptimeMillis(),event,tags,visual,burst,trusted,quiet,spoken)?.let(orb.view::select)
        }
    }
    fun previewWaiting(waiting: Boolean) {
        window?.let { orb ->
            if (orb.chibi || !orb.active || orb.dragging) return
            val now = SystemClock.uptimeMillis()
            (if (waiting) orb.cycle.waiting(now) else orb.cycle.ready(now))?.let(orb.view::select)
        }
    }

    fun enable(c: android.app.Activity) = enableForm(c, false)

    fun enableChibi(c: android.app.Activity) {
        if (!RavenKyuPlayer.chibiAvailable(c)) {
            Toast.makeText(c, "Chibi pilot artwork unavailable. Orb unchanged.", Toast.LENGTH_LONG).show()
            return
        }
        enableForm(c, true)
    }

    private fun enableForm(c: android.app.Activity, chibi: Boolean) {
        if (window?.chibi != null && window?.chibi != chibi) detach(c.applicationContext)
        prefs(c).edit().putBoolean("enabled", true).putBoolean("chibi", chibi).apply()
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
                val orb = Orb(c, chibiSelected(c))
                try { orb.show() } catch (e: Exception) { orb.close(); throw e }
                window = orb
                RavenGoblinVisionOverlay.refreshEye(c)
            }
            window?.refresh()
        } catch (_: Exception) {
            if (chibiSelected(c)) {
                detach(c)
                prefs(c).edit().putBoolean("chibi", false).apply()
                reconcile(c)
                Toast.makeText(c, "Chibi unavailable. Returning to orb.", Toast.LENGTH_LONG).show()
            } else {
                disable(c)
                Toast.makeText(c, "Kyu unavailable. Check overlay access and bundled artwork.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private class Orb(val c: Context, val chibi: Boolean) {
        val wm = c.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val power = c.getSystemService(PowerManager::class.java)
        val density = c.resources.displayMetrics.density
        val store = prefs(c)
        private var orientation = c.resources.configuration.orientation
        private fun positionKey(key: String) = if (chibi) "chibi_${orientation}_$key" else key
        private fun usableBounds(): Point = if (Build.VERSION.SDK_INT >= 30) wm.currentWindowMetrics.run {
            val b = bounds
            val i = windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            Point(b.width() - i.left - i.right, b.height() - i.top - i.bottom)
        } else Point().also { wm.defaultDisplay.getSize(it) }
        private fun chibiSize(fraction: Float): Int {
            val b = usableBounds()
            return (b.x * fraction.coerceIn(.12f,.45f)).roundToInt().coerceIn(1, minOf(b.x,b.y).coerceAtLeast(1))
        }
        private var fraction = if (chibi) store.getFloat(positionKey("width"),.25f).coerceIn(.12f,.45f) else .25f
        var size = if (chibi) chibiSize(fraction) else (88 * density).roundToInt()
        val params = WindowManager.LayoutParams(size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.LEFT }
        val view = RavenKyuPlayer(c, chibi).apply {
            contentDescription = if (chibi) "Chibi Kyu. Drag or pinch to resize. Hover pilot." else "Kyu. Tap to cycle animations or drag to move."
        }
        var cycle = RavenKyuCycle()
        private val policy = RavenKyuChibiPolicy(listOf(Clip("hover",Pose.AIR,Pose.AIR,Kind.BASELINE,1600L,Activity.values().toSet(),true)))
        private val pacing = RavenKyuPacing()
        private var activityLock = false
        private var foreground = Activity.UNKNOWN
        private var foregroundAt = -1L
        private var held = false
        private var homeReady = false
        private var travel: ValueAnimator? = null
        private var travelToken: RavenKyuChibiPolicy.Token? = null
        fun activityLabel() = policy.activity.name + (if (activityLock) " (LOCKED)" else "") + " / " + pacing.mode(SystemClock.uptimeMillis()).name
        fun homeFocusLost() {
            homeReady = false
            pacing.observe(SystemClock.uptimeMillis(),false,RavenKyuPacing.Attention.UNKNOWN)
            cancelTravel()
        }
        fun foreground(value: Activity, at: Long) {
            foreground = value
            foregroundAt = at
            if (value != Activity.HOME) { homeReady = false; cancelTravel() }
        }
        fun cancelTravel() {
            val old = travel
            travel = null
            travelToken?.let { policy.finishTravel(it) }
            travelToken = null
            old?.cancel()
        }
        private fun roamGeometryKnown(): Boolean {
            if (!chibi || !active || held || dragging || !chibiRoaming(c) || !Settings.canDrawOverlays(c) ||
                power?.isInteractive != true || power?.isPowerSaveMode != false ||
                c.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked != false ||
                !ValueAnimator.areAnimatorsEnabled() ||
                (Build.VERSION.SDK_INT >= 29 && (power?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_MODERATE) >= PowerManager.THERMAL_STATUS_MODERATE) ||
                RavenFollowMeOverlay.isEnabled(c) || RavenOfficeBarService.isEnabled(c) ||
                !RavenOfficeBarService.canPresentChibiRoam(c) || RavenScreenWatchService.isActive(c)) return false
            if (Build.VERSION.SDK_INT < 30 || view.rootWindowInsets?.isVisible(WindowInsets.Type.ime()) != false) return false
            return policy.activity == Activity.HOME && homeReady && focusedHome != null &&
                pacing.mode(SystemClock.uptimeMillis()) == RavenKyuPacing.Mode.OPEN
        }
        private fun maybeRoam(now: Long) {
            if (!roamGeometryKnown()) { if (travel != null) cancelTravel(); return }
            val b = usableBounds()
            if (b.x <= 0 || b.y <= 0) { cancelTravel(); return }
            if (travel != null) {
                val token = travelToken
                if (token == null || !policy.revalidateTravel(token,RavenKyuChibiPolicy.Rect(0,0,b.x,b.y),emptyList(),size,params.x,params.y)) cancelTravel()
                return
            }
            if (!pacing.permits(now,RavenKyuPacing.Extra.ROAM)) return
            val maxX = (b.x-size).coerceAtLeast(0)
            val maxY = (b.y-size).coerceAtLeast(0)
            val edge = (maxX*.08f).roundToInt()
            val far = if (params.x < maxX/2) maxX-edge else edge
            val route = policy.beginRoam(now,true,RavenKyuChibiPolicy.Rect(0,0,b.x,b.y),emptyList(),size,params.x,params.y,
                listOf(far to (maxY*.62f).roundToInt(),maxX/2 to maxY/2)) ?: return
            if (!pacing.claim(now,RavenKyuPacing.Extra.ROAM)) { policy.finishTravel(route.token); return }
            val animator = ValueAnimator.ofFloat(0f,1f).apply {
                duration = 1600L
                interpolator = android.view.animation.AccelerateDecelerateInterpolator()
                addUpdateListener { animation ->
                    if (travel !== animation || !policy.travelCurrent(route.token) || !active || held || dragging) {
                        if (travel === animation) cancelTravel()
                        return@addUpdateListener
                    }
                    val t = animation.animatedValue as Float
                    try { relocate((route.x0+(route.x1-route.x0)*t).roundToInt(),(route.y0+(route.y1-route.y0)*t).roundToInt(),true) }
                    catch (_: Exception) { cancelTravel() }
                }
                addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: android.animation.Animator) {
                        if (travel === animation) {
                            policy.finishTravel(route.token)
                            travel = null
                            travelToken = null
                        }
                    }
                })
            }
            travelToken = route.token
            travel = animator
            animator.start()
        }
        var active = false
        var dragging = false
        private val check = Runnable { if (window === this) reconcile(c) }
        private var playing = false
        private val change = object : Runnable {
            override fun run() {
                if (window !== this@Orb || !active) return
                if (chibi) {
                    policy.expire(SystemClock.uptimeMillis())
                    maybeRoam(SystemClock.uptimeMillis())
                } else if (!dragging) cycle.tick(SystemClock.uptimeMillis(),playing)?.let(view::select)
                main.postDelayed(this,160L)
            }
        }
        private fun tap() {
            if (active && !chibi) view.select(cycle.tap(SystemClock.uptimeMillis()))
        }

        private fun relocate(x: Int, y: Int, update: Boolean, force: Boolean = false) {
            val bounds = usableBounds()
            val nx = RavenOrbPresentation.kyuPosition(x, bounds.x, size)
            val ny = RavenOrbPresentation.kyuPosition(y, bounds.y, size)
            if (!force && params.x == nx && params.y == ny) return
            params.x = nx
            params.y = ny
            if (update) wm.updateViewLayout(view, params)
        }

        private fun savePosition() {
            val edit = store.edit().putInt(positionKey("x"),params.x).putInt(positionKey("y"),params.y)
            if (chibi) edit.putFloat(positionKey("width"),fraction)
            edit.apply()
        }
        private fun snapPosition() {
            val b = usableBounds()
            fun snap(v: Int, extent: Int): Int {
                val end = (extent-size).coerceAtLeast(0)
                val gap = (extent*.08f).roundToInt()
                return when { v <= gap -> 0; end-v <= gap -> end; else -> v }
            }
            relocate(snap(params.x,b.x),snap(params.y,b.y),true)
        }
        fun show() {
            relocate(store.getInt(positionKey("x"), (16*density).toInt()), store.getInt(positionKey("y"), (260*density).toInt()), false)
            view.setOnClickListener { tap() }
            val slop = ViewConfiguration.get(c).scaledTouchSlop
            var downX = 0f
            var downY = 0f
            var x = 0
            var y = 0
            var scaled = false
            var longPressed = false
            val longGesture = GestureDetector(c, object : GestureDetector.SimpleOnGestureListener() {
                override fun onDown(e: MotionEvent): Boolean = true
                override fun onLongPress(e: MotionEvent) {
                    if (!chibi || !active || !held || dragging || scaled || !RavenOfficeBarService.canPresentChibiRoam(c)) return
                    longPressed = true
                    activityLock = !activityLock
                    policy.lock(if (activityLock) policy.activity else null)
                    Toast.makeText(c, if (activityLock) "Chibi activity locked: "+policy.activity.name else "Chibi activity automatic", Toast.LENGTH_SHORT).show()
                }
            })
            val scale = ScaleGestureDetector(c, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                    scaled = true
                    dragging = true
                    return true
                }
                override fun onScale(detector: ScaleGestureDetector): Boolean {
                    val f = detector.scaleFactor
                    if (!f.isFinite() || f <= 0f) return false
                    fraction = (fraction*f).coerceIn(.12f,.45f)
                    size = chibiSize(fraction)
                    params.width = size
                    params.height = size
                    relocate(params.x,params.y,true,true)
                    return true
                }
            })
            view.setOnTouchListener { _, e ->
                if (e.actionMasked == MotionEvent.ACTION_DOWN) { scaled = false; longPressed = false }
                if (chibi) { scale.onTouchEvent(e); longGesture.onTouchEvent(e) }
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        if (chibi) { held = true; cancelTravel(); policy.gesture(true); pacing.touch(SystemClock.uptimeMillis()) }
                        downX = e.rawX
                        downY = e.rawY
                        x = params.x
                        y = params.y
                        dragging = false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (scaled) return@setOnTouchListener true
                        val dx = e.rawX - downX
                        val dy = e.rawY - downY
                        if (dx*dx + dy*dy > slop*slop) dragging = true
                        if (dragging) try {
                            relocate(x + dx.roundToInt(), y + dy.roundToInt(), true)
                        } catch (_: Exception) { disable(c) }
                    }
                    MotionEvent.ACTION_UP -> {
                        if (dragging || scaled) {
                            if (chibi) snapPosition()
                            savePosition()
                        } else if (!longPressed) view.performClick()
                        dragging = false
                        if (chibi) { held = false; policy.gesture(false) }
                    }
                    MotionEvent.ACTION_CANCEL -> { if (chibi && scaled) savePosition(); dragging = false; scaled = false; held = false; policy.gesture(false) }
                }
                true
            }
            wm.addView(view, params)
        }

        fun refresh() {
            main.removeCallbacks(check)
            if (!dragging) {
                val next = c.resources.configuration.orientation
                if (chibi && orientation != next) {
                    cancelTravel()
                    policy.gesture(true); policy.gesture(false)
                    orientation = next
                    fraction = store.getFloat(positionKey("width"),.25f).coerceIn(.12f,.45f)
                    size = chibiSize(fraction)
                    params.width = size
                    params.height = size
                    relocate(store.getInt(positionKey("x"),(16*density).toInt()),store.getInt(positionKey("y"),(260*density).toInt()),true,true)
                } else if (chibi && !held && size != chibiSize(fraction)) {
                    cancelTravel()
                    size = chibiSize(fraction)
                    params.width = size
                    params.height = size
                    relocate(params.x,params.y,true,true)
                } else relocate(params.x, params.y, true)
            }
            val animate = RavenOrbPresentation.motionAllowed(view.isAttachedToWindow, view.isShown,
                power?.isInteractive == true, c.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == false,
                ValueAnimator.areAnimatorsEnabled(), power?.isPowerSaveMode != false, preview = false,
                thermalPressure = chibi && Build.VERSION.SDK_INT >= 29 && (power?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_MODERATE) >= PowerManager.THERMAL_STATUS_MODERATE)
            if (animate != active) {
                active = animate
                main.removeCallbacks(change)
                cycle = RavenKyuCycle()
                view.motion(active)
                if (chibi) { policy.gate(active); if (!active) { cancelTravel(); activityLock = false; foregroundAt = -1L; pacing.observe(SystemClock.uptimeMillis(),false,RavenKyuPacing.Attention.UNKNOWN) } }
                if (active) main.post(change)
            }
            if (chibi && active) {
                val now = SystemClock.uptimeMillis()
                val quiet = !RavenOfficeBarService.canPresentChibiRoam(c)
                homeReady = !quiet && focusedHome != null
                if (quiet) {
                    cancelTravel()
                    policy.gate(false)
                    activityLock = false
                    foregroundAt = -1L
                    pacing.observe(now,false,RavenKyuPacing.Attention.UNKNOWN)
                } else {
                    policy.gate(true)
                    val fresh = RavenHauntModeStore.get(c).foregroundRouting && foregroundAt >= 0 && now >= foregroundAt && now-foregroundAt <= 5000L
                    val media = if (RavenOfficeBarService.canReactToMusic(c)) RavenMediaSessionSenseOS.ambientSnapshot(c) else null
                    val mediaPlaying = media?.let { it.available && it.playing } == true
                    val observed = when {
                        fresh && foreground == Activity.CINEMA && !homeReady -> Activity.CINEMA
                        mediaPlaying && media?.packageName != "com.google.android.youtube" -> Activity.MUSIC
                        mediaPlaying -> Activity.UNKNOWN // Playback alone is not evidence of viewing a video.
                        homeReady -> Activity.HOME
                        fresh && foreground != Activity.HOME -> foreground
                        else -> Activity.UNKNOWN
                    }
                    policy.observe(observed,true,now,now)
                    val attention = when {
                        policy.activity == Activity.REST -> RavenKyuPacing.Attention.REST
                        mediaPlaying || policy.activity in setOf(Activity.CINEMA,Activity.MUSIC,Activity.TYPING,Activity.GAMING,Activity.READING,Activity.ENGINEERING) -> RavenKyuPacing.Attention.ENGAGED
                        policy.activity == Activity.HOME && homeReady -> RavenKyuPacing.Attention.OPEN
                        else -> RavenKyuPacing.Attention.UNKNOWN
                    }
                    pacing.observe(now,true,attention)
                }
            }
            // Reuse existing media permission and quiet gates. Never retain session text.
            playing = !chibi && active && RavenOfficeBarService.canReactToMusic(c) &&
                RavenMediaSessionSenseOS.ambientSnapshot(c).let { it.available && it.playing }
            main.postDelayed(check, if (view.isAttachedToWindow) 1500L else 250L)
        }

        fun close() {
            main.removeCallbacks(check)
            main.removeCallbacks(change)
            active = false
            cancelTravel()
            policy.gate(false)
            pacing.observe(SystemClock.uptimeMillis(),false,RavenKyuPacing.Attention.UNKNOWN)
            view.close()
            runCatching { wm.removeViewImmediate(view) }
        }
    }
}
