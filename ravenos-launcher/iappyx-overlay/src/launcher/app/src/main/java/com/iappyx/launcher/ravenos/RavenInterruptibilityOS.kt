package com.iappyx.launcher.ravenos

import android.content.Context

/** Decides whether Goblin Vision earns spoken/expanded presentation or stays quiet. */
object RavenInterruptibilityOS {
    private const val PREFS = "ravenos_interruptibility_v2"


    // Process-local, user-requested chat lease. No saved preference or continuity write.
    private var quietLease: Any? = null
    private var quietGeneration = 0L
    @Synchronized internal fun beginSessionQuiet(): Any? {
        if (quietLease != null) return null
        return Any().also { quietLease = it; quietGeneration++ }
    }
    @Synchronized internal fun endSessionQuiet(token: Any?) {
        if (token != null && token === quietLease) { quietLease = null; quietGeneration++ }
    }
    @Synchronized internal fun sessionQuietGeneration(): Long = quietGeneration
    @Synchronized internal fun canPostAmbient(generation: Long): Boolean =
        quietLease == null && quietGeneration == generation

    @Synchronized fun allow(
        context: Context,
        marker: RavenMarkerBus.Marker,
        complex: RavenComplexEventOS.Result,
        haunt: RavenHauntMode,
        quiet: Boolean,
    ): Boolean {
        // Rejected temporal evidence never earns a spoken exception, even at high salience.
        if (complex.occurrence <= 0 || quietLease != null) return false
        val lastAmbient = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong("last_spoken", 0L)
        if (!RavenOrbPresentation.ambientGapAllows(lastAmbient, marker.at)) return false
        if (quiet) return marker.salience >= 8
        if ("BOUNDARY" in marker.tags || "ERROR" in marker.tags || "PAYOFF" in complex.tags) return true
        val minimum = when (haunt) {
            RavenHauntMode.CALM -> 7
            RavenHauntMode.LIVED_IN -> 5
            RavenHauntMode.HAUNTED -> if (marker.key == "APP_ENTER") 2 else 3
            RavenHauntMode.FERAL -> 2
            RavenHauntMode.APOCALYPSE -> 0
        }
        if (marker.salience < minimum && "RUNNING_BIT" !in complex.tags) return false

        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = marker.at
        val last = prefs.getLong("last_spoken", 0L)
        val minGap = when (haunt) {
            RavenHauntMode.CALM -> 30_000L
            RavenHauntMode.LIVED_IN -> 18_000L
            RavenHauntMode.HAUNTED -> 9_000L
            RavenHauntMode.FERAL -> 4_000L
            RavenHauntMode.APOCALYPSE -> 1_500L
        }
        if (now - last < minGap && marker.salience < 8) return false

        // A fast launcher should react to change, not repeat the same sentence on a timer. Repeated
        // semantic events stay silent until a recurrence milestone upgrades the running bit.
        val novelty = noveltySignature(marker)
        val lastNovelty = prefs.getString("last_novelty", "").orEmpty()
        val lastNoveltyAt = prefs.getLong("last_novelty_at", 0L)
        val noveltyWindow = when (haunt) {
            RavenHauntMode.CALM -> 180_000L
            RavenHauntMode.LIVED_IN -> 90_000L
            RavenHauntMode.HAUNTED -> 45_000L
            RavenHauntMode.FERAL -> 20_000L
            RavenHauntMode.APOCALYPSE -> 6_000L
        }
        val milestone = complex.occurrence in setOf(2, 3, 5, 8, 13, 21, 34)
        if (!milestone && novelty == lastNovelty && now - lastNoveltyAt < noveltyWindow) return false

        return true
    }

    // One bounded presentation ledger shared by silent and nonempty settled posts.
    private val postedMarkers = linkedSetOf<String>()
    private var postInProgress = false

    /** The presentation owner supplies a synchronous post callback, never arbitrary user code.
     * A normal return is posting evidence, not proof of perception. A thrown callback is not settled.
     */
    @Synchronized internal fun postOnce(context: Context, marker: RavenMarkerBus.Marker,
        generation: Long, postedAt: Long, ambient: Boolean, chargeBudget: Boolean, post: () -> Unit): Boolean {
        if (postInProgress || (chargeBudget && !ambient) || (ambient && !canPostAmbient(generation)) ||
            marker.id.isBlank() || marker.id in postedMarkers || marker.at < 0L ||
            postedAt < marker.at || postedAt - marker.at > 10_000L) return false
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (ambient && !RavenOrbPresentation.ambientGapAllows(prefs.getLong("last_spoken", 0L),postedAt)) return false
        postInProgress = true
        try {
            post()
            postedMarkers.add(marker.id)
            while (postedMarkers.size > 96) postedMarkers.remove(postedMarkers.first())
            if (chargeBudget) prefs.edit().putLong("last_spoken", postedAt)
                .putString("last_novelty", noveltySignature(marker))
                .putLong("last_novelty_at", postedAt).apply()
            return true
        } finally {
            postInProgress = false
        }
    }

    // Compatibility for callers that already hold a posting acknowledgment.
    @Synchronized internal fun settlePosted(context: Context, marker: RavenMarkerBus.Marker,
        generation: Long, postedAt: Long): Boolean = postOnce(context, marker, generation, postedAt, true, true) {}

    @Synchronized fun clear(context: Context) {
        postedMarkers.clear()
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    private fun noveltySignature(marker: RavenMarkerBus.Marker): String {
        val pkg = Regex("(?:^|\\|)package:([^|\\s]+)").find(marker.detail)?.groupValues?.getOrNull(1).orEmpty()
        val app = Regex("(?:^|\\|)app:([^|]+)").find(marker.detail)?.groupValues?.getOrNull(1).orEmpty()
        val coarse = when {
            pkg.isNotBlank() -> pkg
            app.isNotBlank() -> app
            marker.key == "AUDIO" -> marker.detail
                .replace(Regex("media:\\d+"), "media")
                .replace(Regex("ring:\\d+"), "ring")
                .replace(Regex("alarm:\\d+"), "alarm")
            else -> marker.detail.substringBefore('|').take(64)
        }
        return "${marker.key}|$coarse"
    }
}
