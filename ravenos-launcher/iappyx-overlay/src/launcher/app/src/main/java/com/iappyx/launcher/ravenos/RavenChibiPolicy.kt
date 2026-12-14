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
    fun arm(now: Long) { lastStart = now }
    fun claim(now: Long, eligible: Boolean): Boolean {
        val last = lastStart ?: return false
        if (!eligible || now < last || now - last < ROAM_GAP_MS) return false
        lastStart = now
        return true
    }
}
