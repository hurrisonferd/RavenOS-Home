package com.iappyx.launcher.ravenos

import android.content.Context

/**
 * Bounded process-session callback memory for Goblin Vision.
 *
 * This is deliberately small and local: it remembers recurring app/source/track patterns only long
 * enough to earn callbacks. It does not persist a transcript or arbitrary screen text.
 * App-return claims use the existing bounded ComplexEventOS evidence, not an independent counter.
 */
object RavenCallbackMemoryOS {
    data class Callback(val text: String, val family: String)

    @Synchronized
    fun observe(
        context: Context,
        marker: RavenMarkerBus.Marker,
        complex: RavenComplexEventOS.Result,
    ): Callback {
        if (complex.occurrence <= 0 || "BOUNDARY" in marker.tags) return Callback("", "")
        if (marker.key == "APP_ENTER") {
            val visits = complex.occurrence
            if ("RETURN_LOOP" !in complex.tags || visits !in setOf(3, 5, 8)) return Callback("", "")
            val pkg = marker.detail.split('|').filter { it.startsWith("package:") }.singleOrNull()
                ?.substringAfter(':')?.takeIf { it.matches(Regex("[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+")) }
                ?: return Callback("", "")
            val app = pkg.substringAfterLast('.').take(48)
            return Callback("$app again: $visits reported visits in the recent marker window.", "CALLBACK_APP_RETURN")
        }
        // Recomposition must not create evidence. Use the admitted bounded count only.
        val count = complex.occurrence
        if (count in setOf(3, 5, 8, 13, 21)) {
            return Callback("$count related reports in the recent marker window.", "CALLBACK_RECURRENCE")
        }
        return Callback("", "")
    }

    // Compatibility with existing session reset callers; no independent counter remains.
    @Synchronized
    fun clear() = Unit
}
