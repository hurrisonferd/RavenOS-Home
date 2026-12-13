package com.iappyx.launcher.ravenos

/** Presentation policy for the existing Meta Goblin overlay; no sensing or effect authority. */
internal object RavenOrbPresentation {
    fun bodyOwner(idle: Boolean, speaker: String): String = if (idle) "KYU" else speaker
    fun motionAllowed(attached: Boolean, visible: Boolean, interactive: Boolean, unlocked: Boolean,
        animationsEnabled: Boolean, powerSave: Boolean, preview: Boolean, thermalPressure: Boolean = false): Boolean =
        attached && visible && interactive && unlocked && animationsEnabled && !powerSave && !preview && !thermalPressure

    fun idleDelayMs(haunt: String): Long = when (haunt) {
        "APOCALYPSE" -> 8_000L
        "FERAL" -> 12_000L
        else -> 20_000L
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
