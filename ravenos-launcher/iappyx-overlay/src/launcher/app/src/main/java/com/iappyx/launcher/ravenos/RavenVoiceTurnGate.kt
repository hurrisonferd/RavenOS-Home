package com.iappyx.launcher.ravenos

/** Session-local voice ingress/egress guard. Android owns permission and actual audio. */
internal class RavenVoiceTurnGate {
    private var serial = 0L
    private var listening: Long? = null
    private var closed = false
    private var speech = false
    fun start(foreground: Boolean, permitted: Boolean, idle: Boolean): Long? {
        if (closed || !foreground || !permitted || !idle || listening != null) return null
        return (++serial).also { listening = it }
    }
    fun accept(ticket: Long, raw: String?, foreground: Boolean, permitted: Boolean): String? {
        if (closed || listening != ticket) return null
        listening = null
        return raw?.takeIf { foreground && permitted && it.isNotBlank() && it.length <= 400 &&
            it.none { c -> c.isISOControl() && c != '\n' && c != '\t' } }
    }
    fun cancel() { listening = null }
    fun setSpeech(enabled: Boolean) { speech = enabled && !closed }
    fun canSpeak(text: String, foreground: Boolean): Boolean = !closed && speech && foreground &&
        listening == null && text.isNotBlank() && text.length <= 600 && text != "[SILENCE]" &&
        text.none { it.isISOControl() && it != '\n' && it != '\t' }
    fun pause() { cancel(); setSpeech(false) }
    fun close() { pause(); closed = true }
}
