package com.iappyx.launcher.ravenos

import android.content.Context

/** Bounded recurrence/sequence/convergence detector for launcher-local markers. */
object RavenComplexEventOS {
    private const val PREFS = "ravenos_complex_event_v1"
    private const val MAX_MARKERS = 64
    private const val RECURRENCE_MS = 60_000L
    private const val ADMISSION_MS = 5_000L
    private val consumed = linkedSetOf<String>()

    data class Result(
        val occurrence: Int,
        val tags: Set<String>,
        val recentSwitches: Int,
        val signature: String,
    )

    // Lock order: MarkerBus transaction first, then analyzeRecent monitor.
    fun analyze(context: Context, marker: RavenMarkerBus.Marker): Result =
        RavenMarkerBus.admit(context, marker, System.currentTimeMillis())

    /** The ring is a bounded report, not authenticated evidence. Zero occurrence means silence. */
    @Synchronized
    internal fun analyzeRecent(ring: List<RavenMarkerBus.Marker>, marker: RavenMarkerBus.Marker, now: Long): Result {
        val signature = signature(marker)
        val rejected = Result(0, emptySet(), 0, signature)
        val tail = ring.takeLast(MAX_MARKERS)
        if (marker.id.isBlank() || !RavenSceneFreshness.within(marker.at, now, ADMISSION_MS) ||
            tail.lastOrNull() != marker || tail.count { it.id == marker.id } != 1 || marker.id in consumed) return rejected
        consumed.add(marker.id)
        while (consumed.size > MAX_MARKERS) consumed.remove(consumed.first())
        val recent = tail.filter { it.id.isNotBlank() && RavenSceneFreshness.within(it.at, marker.at, RECURRENCE_MS) }
            .distinctBy { it.id }
        // A wall-clock rollback or malformed ordering cannot support a temporal sequence.
        if (recent.zipWithNext().any { (a, b) -> a.at > b.at }) return rejected
        val lastScreen = recent.asReversed().firstNotNullOfOrNull { event ->
            if (event.key !in setOf("DEVICE", "NIGHT")) null else event.detail.split('|')
                .singleOrNull { it.equals("screen:off", true) || it.equals("screen:on", true) }
        }
        val screenOff = lastScreen.equals("screen:off", true)
        val switches = if (screenOff) 0 else RavenSceneFreshness.appSwitches(recent, marker.at, 15_000L)
        val subject = subject(marker)
        val occurrence = if (marker.key == "APP_ENTER") {
            if (subject == null || screenOff) return rejected
            var previous: String? = null
            var visits = 0
            for (event in recent) {
                // An observation gap cannot establish a return across the gap.
                if (RavenSceneFreshness.foregroundGap(event.key)) {
                    visits = 0
                    previous = null
                    continue
                }
                if (event.key in setOf("HOME_ENTER", "SYSTEM_DECK_OPENED", "SEARCH_OPENED", "APP_UNIVERSE_OPENED") ||
                    event.key in setOf("DEVICE", "NIGHT") && event.detail.split('|').any { it.equals("screen:off", true) }) {
                    previous = null
                    continue
                }
                if (event.key !in setOf("APP_ENTER", "WINDOW_CHANGE")) continue
                val pkg = subject(event)
                if (event == marker && previous == pkg) return rejected
                if (event.key == "APP_ENTER" && pkg == subject && previous != pkg && event.source == marker.source) visits++
                previous = pkg
            }
            visits
        } else recent.count { signature(it) == signature }
        if (occurrence == 0) return rejected
        val tags = linkedSetOf<String>()
        if (occurrence >= 2) tags += "RECURRING"
        if (occurrence >= 3) tags += "RUNNING_BIT"
        if (occurrence >= 5) tags += "EMPLOYEE"
        if (occurrence >= 8) tags += "TENANT"
        if (occurrence >= 13) tags += "MANAGEMENT"
        if (occurrence >= 21) tags += "LOCAL_MYTHOLOGY"
        if (occurrence >= 34) tags += "HISTORIC_LANDMARK"
        if (switches >= 4) tags += "APP_SWITCH_BURST"
        if (marker.key == "APP_ENTER" && occurrence >= 3) tags += "RETURN_LOOP"
        // Recovery is a related sequence, never proof that one event caused another.
        if (subject != null && "RECOVERY" in marker.tags && recent.any {
                it.id != marker.id && it.at < marker.at && it.source == marker.source && subject(it) == subject &&
                    "ERROR" in it.tags && "RECOVERY" !in it.tags
            }) tags += "RECOVERY_ARC"
        if ("SUCCESS" in marker.tags && occurrence >= 2) tags += "PAYOFF"
        return Result(occurrence, tags, switches, signature)
    }

    @Synchronized
    fun clear(context: Context) {
        consumed.clear()
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    private fun subject(marker: RavenMarkerBus.Marker): String? = marker.detail.split('|')
        .filter { it.startsWith("package:") }.singleOrNull()?.substringAfter(':')
        ?.takeIf { it.matches(Regex("[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+")) }

    private fun signature(marker: RavenMarkerBus.Marker): String {
        val coarse = subject(marker) ?: marker.detail.substringBefore('|').take(80)
        return "${marker.source}|${marker.key}|$coarse"
    }
}
