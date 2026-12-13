package com.iappyx.launcher.ravenos

/** Presentation policy for the existing Meta Goblin overlay; no sensing or effect authority. */
internal object RavenOrbPresentation {
    fun bodyOwner(idle: Boolean, speaker: String): String = if (idle) "KYU" else speaker
    fun motionAllowed(attached: Boolean, visible: Boolean, interactive: Boolean, unlocked: Boolean,
        animationsEnabled: Boolean, powerSave: Boolean, preview: Boolean): Boolean =
        attached && visible && interactive && unlocked && animationsEnabled && !powerSave && !preview

    // Pilot 006 conservatively maps unconfirmed LETS_GO, BONK and SUS to attention.
    // A reaction packet does not carry the canonical ChatOS claim class: never infer victory.
    fun attentionPulse(owner: String, state: String, hasDialogue: Boolean): Boolean =
        owner == "KYU" && hasDialogue && state in setOf("HI", "ON_IT", "LETS_GO", "BONK", "SUS")
}
