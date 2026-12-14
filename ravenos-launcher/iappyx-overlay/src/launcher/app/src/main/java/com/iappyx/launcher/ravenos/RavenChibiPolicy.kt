package com.iappyx.launcher.ravenos

/** Opt-in, cinema-family hover pilot. No sensing, persistence or effect authority. */
internal class RavenChibiPolicy {
    companion object {
        const val IDLE = 6001
        const val FRAME_MS = 100L
        const val LOOP_MS = 1600L
        const val ROAM_GAP_MS = 30_000L
        fun frame(elapsed: Long) = ((elapsed.coerceAtLeast(0L) % LOOP_MS) / FRAME_MS).toInt()
        fun size(usableWidth: Int, usableHeight: Int): Int =
            (usableWidth.coerceAtLeast(1) / 4).coerceAtLeast(1).coerceAtMost(usableHeight.coerceAtLeast(1))
        fun target(x: Int, width: Int, height: Int, size: Int): Pair<Int, Int>? {
            val maxX = (width - size).coerceAtLeast(0)
            val maxY = (height - size).coerceAtLeast(0)
            if (size <= 0 || maxX < size || maxY < size) return null
            val inset = (maxX * .08f).toInt()
            val destX = if (x < maxX / 2) maxX - inset else inset
            return destX to (maxY * .62f).toInt()
        }
    }
    private var lastStart: Long? = null
    // First eligible excursion may start immediately; subsequent starts are spaced by 30s.
    fun arm(now: Long) { if (lastStart == null && now >= 0) lastStart = now - ROAM_GAP_MS }
    fun due(now: Long): Boolean = lastStart?.let { now >= 0 && now >= it && now - it >= ROAM_GAP_MS } ?: false
    fun claim(now: Long, eligible: Boolean): Boolean {
        if (!eligible || !due(now)) return false
        lastStart = now
        return true
    }
}
