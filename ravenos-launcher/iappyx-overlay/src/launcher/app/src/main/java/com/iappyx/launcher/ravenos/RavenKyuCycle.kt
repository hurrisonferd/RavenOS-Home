package com.iappyx.launcher.ravenos

/** Local animation policy. Only clip numbers and elapsed times survive a cue. */
internal class RavenKyuCycle {
    companion object {
        const val IDLE = 5501
        const val MUSIC = 5519
        const val LOOP = 2560L
        const val FRAME = LOOP / 16
        val clips = listOf(5501,4883,5502,5496,5524,5523,5519,5518,5517,5510,
            5507,5522,5525,5509,5498,5494,5506,5505,5513,5503,5504,5515,5516,
            5495,5521,5500,5499,5508,5514,5520)
        private val casual = intArrayOf(4883,5502,5495,5524,5523,5521,5500,5518,5514,5509,5517,5496)
        private val laughs = intArrayOf(5499,5508,5510,5520)
        fun frame(t: Long) = ((t % LOOP) / FRAME).toInt()
    }
    private var tapIndex = 0
    private var idleIndex = 0
    private var laugh = 0
    private var nextCue = 0L
    private var protectedUntil = 0L
    private var due = 0L
    private var current = IDLE
    private var listening = false
    private var nextMusic = 0L
    private var manual = false

    private fun play(id: Int, now: Long, duration: Long = LOOP): Int {
        current = id
        due = now + duration
        return id
    }
    fun tap(now: Long): Int {
        tapIndex = (tapIndex + 1) % clips.size
        protectedUntil = now + LOOP
        manual = true
        return play(clips[tapIndex], now, LOOP * 2)
    }
    fun cue(now: Long, event: String, tags: Set<String>, state: String, burst: Boolean,
            trusted: Boolean, quiet: Boolean, spoken: Boolean): Int? {
        if (!trusted || quiet || !spoken || "BOUNDARY" in tags || now < nextCue || now < protectedUntil) return null
        val clip = when {
            "ERROR" in tags -> 5504
            "RECOVERY" in tags -> 5521
            "SUCCESS" in tags -> 5523
            burst && event == "APP_ENTER" -> 5522
            event == "SYSTEM_DECK_OPENED" -> 5518
            event == "HOME_ENTER" -> 5502
            event == "SEARCH_OPENED" -> 5505
            event == "APP_UNIVERSE_OPENED" -> 5498
            event == "APP_ENTER" -> 5509
            state in setOf("HEHE","BONK","ZOOM") -> laughs[(laugh++ and 3)]
            state in setOf("SUS","HMM") -> 5495
            state in setOf("HI","GOOD_MORNING","HOME") -> 4883
            state in setOf("LETS_GO","SO_COOL","BEAUTIFUL") -> 5496
            else -> return null
        }
        nextCue = now + 10000L
        manual = false
        return play(clip, now)
    }
    fun tick(now: Long, playing: Boolean): Int? {
        if (!playing) {
            if (listening && current == MUSIC && !manual) due = now
            nextMusic = 0
        }
        listening = playing
        if (now < protectedUntil) return null
        if (playing && now >= nextMusic && (current == IDLE || now >= due)) {
            manual = false
            nextMusic = now + LOOP * 6
            return play(MUSIC, now, LOOP * 2)
        }
        if (now < due) return null
        manual = false
        if (current != IDLE || due == 0L) return play(IDLE, now, LOOP * 3)
        val clip = casual[idleIndex]
        idleIndex = (idleIndex + 1) % casual.size
        return play(clip, now)
    }
    fun waiting(now: Long): Int? {
        if (now < protectedUntil || now < nextCue) return null
        manual = false
        nextCue = now + 10000L
        return play(5507,now)
    }
    fun ready(now: Long): Int? = if (current == 5507 && !manual) play(IDLE,now,LOOP*3) else null
}
