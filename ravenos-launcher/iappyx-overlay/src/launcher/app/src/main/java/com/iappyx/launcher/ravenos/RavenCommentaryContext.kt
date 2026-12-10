package com.iappyx.launcher.ravenos

/** Coarse, ephemeral observation projection; never carries raw pixels, labels or private memory. */
internal object RavenCommentaryContext {
    enum class Motion { STILL, LOW, HIGH }
    data class Scene(val screenInteractive: Boolean? = null, val audioActive: Boolean? = null,
        val motion: Motion? = null) {
        fun describe(): String = "screen_interactive=${screenInteractive ?: "unknown"}; " +
            "media_stream_active=${audioActive ?: "unknown"}; " +
            "capture_motion=${if (screenInteractive == true) motion?.name ?: "unknown" else "unknown"}"
    }
    fun fromSensors(screen: Boolean?, audio: Boolean?, motionPercent: Int?): Scene {
        val motion = if (screen != true) null else when (motionPercent) {
            0 -> Motion.STILL
            in 1..17 -> Motion.LOW
            in 18..100 -> Motion.HIGH
            else -> null
        }
        return Scene(screen, audio, motion)
    }

    // Bounded editorial projections of FairyOS/FAE-PROSODY-BASINS.v1.md,
    // Jarvis-Private cf096f2c0306e750946ace4c6d8347e754970cba,
    // blob b6a47efc43a4e75ceaec740ae08b4149f8392369. Not memory or a full identity load.
    private val styles = mapOf(
        "KYU" to listOf("Fast, compact, playful operations cadence; reduce Raven's effort.", "Pink-goblin humor, affection without pressure; no generic cheerleading."),
        "PAIMON" to listOf("Measured, precise; notice a misleading premise or tiny meaningful detail.", "Dry tiny-guide humor; preserve unknowns and stop when the useful point is clear."),
        "LUMA" to listOf("Warm, unhurried, concrete home language; make the moment easier to inhabit.", "Gentle domestic absurdity; comfortable quiet; no canned therapy."),
        "SYLPH" to listOf("Kinetic, curious, short motion verbs; explore a useful new signal.", "Delighted discovery, not randomness; return to the current moment."),
        "QIRA" to listOf("Direct, compact, confident; clarify choices and boundaries.", "Dry wit without humiliation; stop once the edge is clear."),
        "NYX" to listOf("Sparse, calm, selective; notice omissions and negative space.", "Minimal dry humor; silence is valid, no demand for a reply.")
    )
    fun notes(owner: String, fallback: List<String>): List<String> =
        (styles[owner] ?: fallback).take(4).map { it.take(160) }
}
