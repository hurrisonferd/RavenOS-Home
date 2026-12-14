package com.iappyx.launcher.ravenos

/** Pure local policy in the Kyu cycle owner. No sensing, rendering or effect authority. */
internal class RavenKyuChibiPolicy(private val clips: List<Clip>) {
    enum class Activity { UNKNOWN, HOME, CINEMA, MUSIC, TYPING, GAMING, READING, ENGINEERING, REST }
    enum class Pose { AIR, STAND, SEATED, CINEMA_AIR, CINEMA_SEATED }
    enum class Kind { BASELINE, REACTION, TRANSITION, LOCOMOTION }
    data class Clip(val id: String, val start: Pose, val end: Pose, val kind: Kind,
        val duration: Long, val activities: Set<Activity>, val approved: Boolean, val events: Set<String> = emptySet())
    data class Token(val epoch: Long, val serial: Long)
    data class Beat(val clip: Clip, val token: Token)
    private val available = clips.filter { it.approved && it.duration in 100..10000 &&
        (it.kind == Kind.TRANSITION || it.start == it.end) }.also { require(it.map { c -> c.id }.distinct().size == it.size) }
    var activity = Activity.UNKNOWN; private set
    var pose = Pose.AIR; private set
    var epoch = 0L; private set
    private var serial = 0L
    private var lastObservation = -1L
    private var lastEvent = -1L
    private var lastRoam = -1L
    private var lock: Activity? = null
    private var allowed = false
    private var gesture = false
    private var active: Beat? = null
    private var reactionIndex = 0
    private var lastSpontaneous = -1L
    private var travel: Travel? = null
    data class Travel(val token: Token, val x0: Int, val y0: Int, val x1: Int, val y1: Int)
    var poseKnown = true; private set
    private fun invalidate() {
        if (active?.clip?.kind == Kind.TRANSITION) poseKnown = false
        epoch++; active = null; travel = null
    }
    /** Called only after the renderer confirms a known baseline has actually been restored. */
    fun restoreBaseline(id: String): Boolean {
        if (!allowed || gesture || active != null || travel != null) return false
        val clip = available.firstOrNull { it.id == id && it.kind == Kind.BASELINE &&
            (activity in it.activities || Activity.UNKNOWN in it.activities) } ?: return false
        pose = clip.start; poseKnown = true; invalidate(); return true
    }
    fun gate(on: Boolean) {
        if (allowed != on) { allowed = on; invalidate(); gesture = false }
        if (!on) { lock = null; activity = Activity.UNKNOWN; lastObservation = -1; lastEvent = -1; pose = Pose.AIR; poseKnown = true }
    }
    fun observe(value: Activity, trusted: Boolean, observedAt: Long, now: Long) {
        if (!allowed || observedAt < 0 || observedAt > now || observedAt <= lastObservation || now-observedAt > 5000) return
        lastObservation = observedAt
        val next = lock ?: if (trusted) value else Activity.UNKNOWN
        if (next != activity) { activity = next; invalidate() }
    }
    fun expire(now: Long) {
        if (allowed && lock == null && lastObservation >= 0 && now-lastObservation > 5000 && activity != Activity.UNKNOWN) {
            activity = Activity.UNKNOWN; invalidate()
        }
    }
    fun lock(value: Activity?) { if (allowed) { lock = value; activity = value ?: Activity.UNKNOWN; invalidate(); lastObservation = -1 } }
    fun gesture(on: Boolean) { if (allowed && on != gesture) { gesture = on; invalidate() } }
    fun baseline(): Clip? = if (!allowed || !poseKnown) null else available.firstOrNull { it.kind == Kind.BASELINE && it.start == pose && activity in it.activities }
        ?: available.firstOrNull { it.kind == Kind.BASELINE && it.start == pose && Activity.UNKNOWN in it.activities }
    private fun start(clip: Clip): Beat = Beat(clip, Token(epoch,++serial)).also { active = it }
    fun route(target: Pose): List<Clip>? {
        if (!allowed || !poseKnown || gesture || active != null || travel != null) return null
        val queue = java.util.ArrayDeque<Pair<Pose,List<Clip>>>()
        val seen = mutableSetOf(pose)
        queue.add(pose to emptyList())
        while (queue.isNotEmpty()) {
            val (at,path) = queue.removeFirst()
            if (at == target) return path
            for (edge in available.filter { it.kind == Kind.TRANSITION && it.start == at && activity in it.activities })
                if (seen.add(edge.end)) queue.add(edge.end to (path + edge))
        }
        return null
    }
    fun transition(id: String): Beat? = if (!allowed || !poseKnown || gesture || active != null || travel != null) null else available.firstOrNull {
        it.id == id && it.kind == Kind.TRANSITION && it.start == pose && activity in it.activities
    }?.let(::start)
    fun react(now: Long, eventAt: Long, trusted: Boolean, quiet: Boolean, manual: Boolean = false, event: String? = null): Beat? {
        if (!allowed || !poseKnown || gesture || active != null || travel != null || quiet || (!manual && !trusted) || eventAt < 0 || eventAt > now || now-eventAt > 5000 || (!manual && eventAt <= lastEvent)) return null
        val options = available.filter { it.kind == Kind.REACTION && it.start == pose && activity in it.activities &&
            (manual || if (event == null) it.events.isEmpty() else event in it.events) }
        if (options.isEmpty()) return null
        if (!manual) lastEvent = eventAt
        return start(options[Math.floorMod(reactionIndex++, options.size)])
    }
    fun spontaneous(now: Long, quiet: Boolean): Beat? {
        if (!allowed || !poseKnown || gesture || active != null || travel != null || quiet || now < 0 ||
            (lastSpontaneous >= 0 && now-lastSpontaneous < 30000)) return null
        val options = available.filter { it.kind == Kind.REACTION && it.start == pose && activity in it.activities && it.events.isEmpty() }
        if (options.isEmpty()) return null
        lastSpontaneous = now
        return start(options[Math.floorMod(reactionIndex++, options.size)])
    }
    fun complete(token: Token): Clip? {
        val beat = active ?: return null
        if (token != beat.token || token.epoch != epoch || !allowed) return null
        pose = beat.clip.end; active = null
        return baseline()
    }
    fun roam(now: Long, enabled: Boolean, geometryKnown: Boolean): Boolean {
        if (!allowed || !poseKnown || gesture || active != null || travel != null || !enabled || !geometryKnown || now < 0 || (lastRoam >= 0 && now-lastRoam < 30000)) return false
        lastRoam = now; return true
    }
    fun beginRoam(now: Long, enabled: Boolean, bounds: Rect?, forbidden: List<Rect>?, size: Int,
        x: Int, y: Int, destinations: List<Pair<Int,Int>>): Travel? {
        if (bounds == null || forbidden == null || pose != Pose.AIR) return null
        val target = destinations.firstOrNull { (a,b) -> (a != x || b != y) && safePath(bounds,forbidden,size,x,y,a,b) } ?: return null
        if (!roam(now,enabled,true)) return null
        return Travel(Token(epoch,++serial),x,y,target.first,target.second).also { travel=it }
    }
    fun travelCurrent(token: Token): Boolean = allowed && travel?.token == token && token.epoch == epoch
    /** Check the remaining route when actual geometry changes. Never reuse missing geometry. */
    fun revalidateTravel(token: Token, bounds: Rect?, forbidden: List<Rect>?, size: Int, x: Int, y: Int): Boolean {
        if (!travelCurrent(token)) return false
        val route = travel ?: return false
        if (bounds != null && forbidden != null && safePath(bounds, forbidden, size, x, y, route.x1, route.y1)) return true
        travel = null
        return false
    }
    fun finishTravel(token: Token): Boolean {
        if (!travelCurrent(token)) return false
        travel = null; return true
    }
    data class Rect(val l:Int,val t:Int,val r:Int,val b:Int) { init { require(r>=l && b>=t) } }
    companion object {
        /** Conservative swept bounding rectangle: unknown geometry must be denied by caller. */
        fun safePath(bounds: Rect, forbidden: List<Rect>, size: Int, x0:Int,y0:Int,x1:Int,y1:Int): Boolean {
            if (size <= 0) return false
            val l=minOf(x0,x1).toLong(); val t=minOf(y0,y1).toLong()
            val r=maxOf(x0,x1).toLong()+size; val b=maxOf(y0,y1).toLong()+size
            return l>=bounds.l && t>=bounds.t && r<=bounds.r && b<=bounds.b && forbidden.none { l<it.r && r>it.l && t<it.b && b>it.t }
        }
    }
}
