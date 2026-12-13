package com.iappyx.launcher.ravenos

/** Session-local voice ingress/egress guard. Android owns permission and actual audio. */
internal class RavenVoiceTurnGate {
    private var serial = 0L
    private var listening: Long? = null
    private var captureReady = false
    private var playback: Long? = null
    private var playbackStarted = false
    private var playbackStopUnconfirmed = false
    enum class Phase { IDLE, LISTENING, SPEAKING }
    fun phase(): Phase = when {
        captureReady -> Phase.LISTENING
        playbackStarted -> Phase.SPEAKING
        else -> Phase.IDLE
    }
    private var closed = false
    private var speech = false
    fun start(foreground: Boolean, permitted: Boolean, idle: Boolean): Long? {
        if (closed || playbackStopUnconfirmed || !foreground || !permitted || !idle || listening != null || playback != null) return null
        return (++serial).also { listening = it }
    }
    fun markListening(ticket: Long, foreground: Boolean, permitted: Boolean): Boolean {
        if (closed || listening != ticket || !foreground || !permitted || captureReady) return false
        captureReady = true
        return true
    }
    fun accept(ticket: Long, raw: String?, foreground: Boolean, permitted: Boolean): String? {
        if (closed || listening != ticket) return null
        cancel()
        return raw?.takeIf { foreground && permitted && it.isNotBlank() && it.length <= 400 &&
            it.none { c -> c.isISOControl() && c != '\n' && c != '\t' } }
    }
    fun cancel() { listening = null; captureReady = false }
    fun setSpeech(enabled: Boolean) {
        speech = enabled && !closed
        if (!speech) stopPlayback()
    }
    fun canSpeak(text: String, foreground: Boolean): Boolean = !closed && !playbackStopUnconfirmed && speech && foreground &&
        listening == null && playback == null && text.isNotBlank() && text.length <= 600 && text != "[SILENCE]" &&
        text.none { it.isISOControl() && it != '\n' && it != '\t' }
    fun queuePlayback(text: String, foreground: Boolean): Long? {
        if (!canSpeak(text, foreground)) return null
        return (++serial).also { playback = it }
    }
    fun markSpeaking(ticket: Long, foreground: Boolean): Boolean {
        if (closed || !speech || !foreground || playback != ticket || playbackStarted) return false
        playbackStarted = true
        return true
    }
    fun isPlayback(ticket: Long): Boolean = !closed && playback == ticket
    fun finishPlayback(ticket: Long): Boolean {
        if (!isPlayback(ticket)) return false
        stopPlayback()
        return true
    }
    fun stopPlayback() { playback = null; playbackStarted = false }
    /** Invalidate callbacks before stopping Android audio. A failed stop holds both lanes. */
    fun beginPlaybackStop() { stopPlayback(); playbackStopUnconfirmed = true }
    fun completePlaybackStop(stopped: Boolean) { playbackStopUnconfirmed = !stopped }
    fun pause() { cancel(); setSpeech(false) }
    fun close() { pause(); closed = true }
}
