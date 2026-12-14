package com.iappyx.launcher.ravenos

/** Presentation policy for the existing Meta Goblin overlay; no sensing or effect authority. */
internal object RavenOrbPresentation {
    private val kyuFaces = intArrayOf(1, 14, 3, 6, 2, 9, 15, 13, 10, 0)
    fun kyuIdleFace(step: Int) = kyuFaces[Math.floorMod(step, kyuFaces.size)]
    fun kyuPosition(pixel: Int, extent: Int, size: Int) = pixel.coerceIn(0, (extent - size).coerceAtLeast(0))
    fun embeddedKyu(standalone: Boolean, legacyOrb: Boolean, speaker: String) =
        !standalone && (legacyOrb || speaker == "KYU")

    enum class FollowStyle { META_GOBLIN, OFFICE, ORB }
    fun followStyle(stored: String?): FollowStyle =
        FollowStyle.values().firstOrNull { it.name == stored } ?: FollowStyle.META_GOBLIN
    fun bodyOwner(idle: Boolean, speaker: String, style: FollowStyle): String =
        if (style == FollowStyle.ORB) "KYU" else bodyOwner(idle, speaker)
    fun pureOrb(style: FollowStyle, idle: Boolean, mounted: Boolean, eyeActive: Boolean): Boolean =
        style == FollowStyle.ORB && idle && mounted && !eyeActive
    fun bodyOwner(idle: Boolean, speaker: String): String = if (idle) "KYU" else speaker
    fun motionAllowed(attached: Boolean, visible: Boolean, interactive: Boolean, unlocked: Boolean,
        animationsEnabled: Boolean, powerSave: Boolean, preview: Boolean, thermalPressure: Boolean = false): Boolean =
        attached && visible && interactive && unlocked && animationsEnabled && !powerSave && !preview && !thermalPressure

    // Ambient presentation budget is distinct from sensing and explicit user actions.
    const val AMBIENT_GAP_MS = 10_000L
    fun ambientGapAllows(last: Long, now: Long): Boolean =
        now >= 0L && (last <= 0L || (now >= last && now - last >= AMBIENT_GAP_MS))
    fun commentDwellMs(lifetimeMs: Long, visibleChars: Int): Long =
        maxOf(lifetimeMs.coerceIn(8_000L, 9_500L), 8_000L + visibleChars.coerceIn(0, 200) * 7L)

    // The idle Kyu body and the last speaking member are separate identities.
    fun chipOwnerLine(ownerLine: String, orbMounted: Boolean, speaker: String): String =
        if (orbMounted && speaker != "KYU") "Last: $ownerLine" else ownerLine
    fun admitAmbient(hasDialogue: Boolean, first: Boolean, expanded: Boolean, ageMs: Long): Boolean =
        !expanded && (first || (hasDialogue && ageMs >= AMBIENT_GAP_MS))

    fun captureSize(width: Int, height: Int): Pair<Int, Int> {
        require(width > 0 && height > 0)
        val scale = minOf(1.0, 720.0 / minOf(width, height), 1600.0 / maxOf(width, height))
        return (width * scale).toInt().coerceAtLeast(1) to (height * scale).toInt().coerceAtLeast(1)
    }

    /** Keep ambient capture responsive at normal power; reduce analysis work under pressure. */
    fun captureIntervalMs(haunt: String, constrained: Boolean): Long {
        val normal = when (haunt) {
            "CALM" -> 3_000L
            "LIVED_IN" -> 2_200L
            else -> 1_500L
        }
        return if (constrained) maxOf(normal, 5_000L) else normal
    }

    /** Stable coarse pixels reduce analyzer work; explicit snapshot requests bypass this budget. */
    fun captureIntervalMs(haunt: String, constrained: Boolean, stableSamples: Int): Long {
        val normal = captureIntervalMs(haunt,constrained)
        return if (!constrained && stableSamples >= 3) minOf(5000L, normal * 2) else normal
    }

    fun idleDelayMs(haunt: String): Long = when (haunt) {
        "APOCALYPSE" -> 8_000L
        "FERAL" -> 12_000L
        else -> 20_000L
    }

    // Pilot 005/006: bounded expressive idle beats; the native atlas is not a layered rig.
    // Idle behavior is fictional presentation, not an inference about the user's feelings.
    data class IdleBeat(val cell: Int?,val holdMs: Long,val liftDp: Int)
    fun idleBeat(ordinal: Long, playbackReported: Boolean): IdleBeat {
        if (ordinal <= 0) return IdleBeat(null,1600,0)
        return when (ordinal % 4) {
            1L -> IdleBeat(null,1600,0)
            2L -> IdleBeat(14,1400,2) // playful wink, original 006 duration
            3L -> if (playbackReported) IdleBeat(1,1600,3) else IdleBeat(10,2400,0)
            else -> IdleBeat(0,1600,0)
        }
    }

    // Pilot 008: interpolate only between source-bound beat timestamps.
    // A playback clock or a title by itself is not a rhythm map.
    internal class BeatMap(private val beatsMs: LongArray, private val excerptEndMs: Long) {
        private val beats = beatsMs.copyOf()
        init {
            require(excerptEndMs in 1..3_600_000L && beats.size in 2..16384)
            require(beats.first()>=0 && beats.last()<=3_601_000L &&
                (1 until beats.size).all { beats[it]>beats[it-1] })
        }
        fun phase(positionMs: Long): Double? {
            if (positionMs<0 || positionMs>=excerptEndMs) return null
            val i=beats.binarySearch(positionMs)
            if(i>=0) return if(i<beats.lastIndex) 0.0 else null
            val next=-i-1
            if(next<=0 || next>=beats.size) return null
            return (positionMs-beats[next-1]).toDouble()/(beats[next]-beats[next-1])
        }
    }
    // Row-major atlas order from the two original MemberOS expression sheets.
    fun expressionCell(owner: String, state: String, hasDialogue: Boolean): Int? {
        if (owner != "KYU" || !hasDialogue) return null
        return when (state) {
            "HI" -> 1 // happy greeting
            "ON_IT" -> 13 // determined, not a victory claim
            "BONK" -> 8 // annoyed presentation, not a claim of anger
            "SUS" -> 9 // confused / attention
            "HEHE" -> 12 // laughing
            else -> 0 // neutral, no invented emotional event
        }
    }

    // Pilot 006 conservatively maps unconfirmed LETS_GO, BONK and SUS to attention.
    // A reaction packet does not carry the canonical ChatOS claim class: never infer victory.
    fun attentionPulse(owner: String, state: String, hasDialogue: Boolean): Boolean =
        owner == "KYU" && hasDialogue && state in setOf("HI", "ON_IT", "LETS_GO", "BONK", "SUS")
}
