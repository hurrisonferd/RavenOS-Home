package com.iappyx.launcher.ravenos

/** Optional movement budget for the existing Kyu policy. Does not stop baseline animation. */
internal class RavenKyuPacing {
    enum class Attention { UNKNOWN, OPEN, ENGAGED, REST }
    enum class Mode { SUPPRESSED, SETTLING, OPEN, ATTENTIVE, RESTING }
    enum class Extra { ROAM, SPONTANEOUS }
    private var attention = Attention.UNKNOWN
    private var eligible = false
    private var since = -1L
    private var lastTouch = -1L
    private var lastExtra = -1L
    private var lastRoam = -1L
    private var clock = -1L
    private fun valid(now: Long) = now >= 0 && now >= clock
    fun observe(now: Long, allowed: Boolean, value: Attention) {
        // Denial is immediate, including when a late callback arrives.
        if (!allowed) { if (valid(now)) clock = now; eligible = false; attention = Attention.UNKNOWN; since = -1; lastTouch = -1; return }
        if (!valid(now)) return
        clock = now
        if (!eligible || attention != value) { since = now; lastTouch = -1 }
        eligible = true; attention = value
    }
    fun touch(now: Long) {
        if (!eligible || !valid(now)) return
        clock = now; lastTouch = now
    }
    fun mode(now: Long): Mode {
        if (!eligible || !valid(now) || attention == Attention.UNKNOWN) return Mode.SUPPRESSED
        if (attention == Attention.REST) return Mode.RESTING
        val age = now-since
        if (age < 15000L) return Mode.SETTLING
        if (attention == Attention.ENGAGED) return Mode.ATTENTIVE
        if (now-maxOf(since,lastTouch) >= 120000L) return Mode.RESTING
        return Mode.OPEN
    }
    fun permits(now: Long, extra: Extra): Boolean {
        val m = mode(now)
        if (m != Mode.OPEN && m != Mode.ATTENTIVE) return false
        if (extra == Extra.ROAM && m != Mode.OPEN) return false
        val gap = if (m == Mode.ATTENTIVE) 90000L else 30000L
        if (m == Mode.ATTENTIVE && now-since < gap) return false
        if (lastExtra >= 0 && now-lastExtra < gap) return false
        if (extra == Extra.ROAM && lastRoam >= 0 && now-lastRoam < 45000L) return false
        return true
    }
    /** Commit only after the existing policy accepts an optional beat or route. */
    fun claim(now: Long, extra: Extra): Boolean {
        if (!permits(now,extra)) return false
        clock = now; lastExtra = now
        if (extra == Extra.ROAM) lastRoam = now
        return true
    }
}
