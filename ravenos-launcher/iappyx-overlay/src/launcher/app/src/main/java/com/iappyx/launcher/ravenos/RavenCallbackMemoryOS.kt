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

    private val counts = linkedMapOf<String, Int>()
    private const val MAX_KEYS = 96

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
        // Player metadata alone cannot establish uninterrupted playback across foreground changes.
        val key = "${marker.source}|${marker.key}|${identity(marker)}"
        val count = bump(counts, key)

        if (count in setOf(3, 5, 8, 13, 21) && complex.occurrence >= count) {
            val noun = when {
                marker.key.startsWith("NOTIFICATION") -> "ping pattern"
                marker.key == "WINDOW_CHANGE" -> "window move"
                marker.key == "SCREEN_VISUAL" -> "visual move"
                marker.key == "SCREEN_TEXT" -> "visible-text beat"
                marker.key.startsWith("MEDIA") -> "media move"
                marker.key == "APP_ENTER" -> "foreground move"
                else -> "bit"
            }
            return Callback(
                text = when (count) {
                    3 -> "Third $noun. Callback privileges unlocked."
                    5 -> "Fifth $noun. This joke has receipts now."
                    8 -> "Eight $noun sightings. The goblin has started a spreadsheet."
                    13 -> "Thirteen $noun sightings. Management has been informed; management is unfortunately us."
                    else -> "Twenty-one $noun sightings. Local mythology confirmed."
                },
                family = "CALLBACK_RECURRENCE",
            )
        }

        return Callback("", "")
    }

    @Synchronized
    fun clear() {
        counts.clear()
    }

    private fun identity(marker: RavenMarkerBus.Marker): String {
        val detail = marker.detail
        fun field(name: String): String? = Regex("(?:^|\\|)${Regex.escape(name)}:([^|]*)")
            .find(detail)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
        return field("package")
            ?: field("title")
            ?: field("state")
            ?: field("app")
            ?: detail.substringBefore('|').take(64)
    }

    private fun bump(map: LinkedHashMap<String, Int>, key: String): Int {
        val next = (map[key] ?: 0) + 1
        map.remove(key)
        map[key] = next
        while (map.size > MAX_KEYS) {
            val oldest = map.entries.firstOrNull()?.key ?: break
            map.remove(oldest)
        }
        return next
    }
}
