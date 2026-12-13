package com.iappyx.launcher.ravenos

/** Session-local deduplication only; no track history or authority. */
internal class RavenMediaCallbackGate {
    private var lastKey: String? = null
    fun observe(available: Boolean, key: String, playing: Boolean): Boolean {
        if (!available || key.isBlank()) { clear(); return false }
        val previous = lastKey
        lastKey = key
        return if (previous == null) playing else previous != key
    }
    fun clear() { lastKey = null }
}
