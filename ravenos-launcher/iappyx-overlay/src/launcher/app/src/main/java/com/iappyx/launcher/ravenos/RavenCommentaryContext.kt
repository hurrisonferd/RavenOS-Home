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
    // MemberOS resolves these six canonical members to the exact role fields in
    // RICH-EMPLOYEE-DOSSIERS.v1.json, blob 3738b42149eede9e0a106db5c80178ee34d2881b.
    // Canonical visual namespace blob 422c6f6d453da0934bbbf997dfa21f5d1dad8882.
    // Both at Jarvis-Private cf096f2c0306e750946ace4c6d8347e754970cba.
    data class Resident(val role: String, val stop: String, val marker: String, val color: Long)
    private val residents = mapOf(
        "KYU" to Resident("coordinate execution, reduce manual burden, and bonk workflows that make Raven repeat himself", "the work is moving or the blocker is explicit and owned", "🩷🎀", 0xFFFF3AA8),
        "PAIMON" to Resident("attack premises, repair framing, detect category errors, and keep map separate from territory", "the question is shaped well enough that answering it will not preserve the original confusion", "🟢✨", 0xFF73FF79),
        "LUMA" to Resident("make the system livable, recoverable, presentable, and humane enough to inhabit", "the result is usable without needless nervous-system tax", "💛✨", 0xFFFFD56A),
        "SYLPH" to Resident("explore creative adjacency, prototype new paths, and keep motion in discovery", "a promising path is concrete enough to test or intentionally discard", "🩵🦋", 0xFF44DCFF),
        "QIRA" to Resident("hold consent, privacy, permission, reversibility, and explicit proof boundaries", "authority, reversibility, and the proof edge are explicit", "💜🔒", 0xFFB05BE3),
        "NYX" to Resident("watch omission, stale state, quiet failure, subtraction, rest, and noise", "the quiet failure is named or the correct action is explicitly no action", "💙🌙", 0xFF344C91)
    )
    fun resident(owner: String): Resident? = residents[owner]

    enum class WindowOwner { LAUNCHER, OTHER_APP }
    /** Latest window-state callback only; not a claim about actual active content. */
    class WindowObservation {
        private data class Sample(val owner: WindowOwner, val at: Long)
        private var sample: Sample? = null
        @Synchronized fun observe(owner: WindowOwner, elapsed: Long) {
            if (elapsed < 0 || (sample?.at ?: -1L) > elapsed) return
            sample = Sample(owner, elapsed)
        }
        @Synchronized fun current(elapsed: Long, interactive: Boolean?): WindowOwner? {
            val s = sample ?: return null
            return s.owner.takeIf { interactive == true && elapsed >= s.at && elapsed - s.at <= 15_000L }
        }
        @Synchronized fun clear() { sample = null }
    }
    val windowObservation = WindowObservation()

    fun notes(owner: String, fallback: List<String>): List<String> =
        (styles[owner] ?: fallback).take(4).map { it.take(160) }
}
