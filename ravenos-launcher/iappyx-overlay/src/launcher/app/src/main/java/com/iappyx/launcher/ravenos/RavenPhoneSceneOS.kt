package com.iappyx.launcher.ravenos

import android.content.Context

/** Deterministic rolling scene model built only from already-authorized RavenOS markers. */
object RavenPhoneSceneOS {
    data class Scene(
        val activeApp: String?,
        val screen: String,
        val mediaHot: Boolean,
        val mediaTitle: String?,
        val mediaArtist: String?,
        val recentSwitches: Int,
        val events60s: Int,
        val notificationSource: String?,
        val notificationBurst: Int,
        val notificationAlerting: Boolean,
        val goblinEyeActive: Boolean,
        val lastVisualMotion: Int?,
        val recentKeys: List<String>,
    ) {
        fun compact(): String = buildString {
            append("FOCUS=").append(activeApp ?: "?")
            append(" · SCREEN=").append(screen)
            append(" · MUSIC=").append(if (mediaHot) "HOT" else "QUIET")
            mediaTitle?.let { append(" · TRACK=").append(it.take(34)) }
            append(" · SWITCHES30=").append(recentSwitches)
            append(" · EVENTS60=").append(events60s)
            notificationSource?.let { append(" · PING=").append(it) }
            if (notificationBurst > 1) append("×").append(notificationBurst)
            if (notificationAlerting) append("!")
            append(" · EYE=").append(if (goblinEyeActive) "ON" else "OFF")
            lastVisualMotion?.let { append(" · MOTION=").append(it).append('%') }
        }
    }

    fun snapshot(context: Context, now: Long = System.currentTimeMillis()): Scene {
        val recent = RavenMarkerBus.recent(context, 64).filter { it.at >= 0L && it.at <= now }.distinctBy { it.id }
        val focusMarker = RavenSceneFreshness.focus(recent, now)
        val focus = when (focusMarker?.key) {
            "APP_ENTER", "WINDOW_CHANGE" -> appLabel(focusMarker)
            "HOME_ENTER" -> "RavenOS Home"
            "SYSTEM_DECK_OPENED" -> "System Deck"
            "SEARCH_OPENED" -> "Search"
            "APP_UNIVERSE_OPENED" -> "App Universe"
            else -> null
        }
        val screenMarker = recent.asReversed().firstOrNull {
            it.key == "DEVICE" || it.key == "NIGHT" || it.detail.contains("screen:", true)
        }
        val screen = when {
            screenMarker?.detail?.contains("screen:off", true) == true -> "OFF"
            screenMarker?.detail?.contains("screen:on", true) == true -> "ON"
            else -> "?"
        }

        val session = recent.asReversed().firstOrNull { it.key == "MEDIA_SESSION" }
        val simpleMedia = recent.asReversed().firstOrNull { it.key == "MEDIA_ACTIVE" || it.key == "MEDIA_IDLE" }
        val sessionState = session?.let { field(it.detail, "state") }
        val mediaSource = RavenSceneFreshness.media(session?.at, simpleMedia?.at, now)
        val mediaHot = when (mediaSource) {
            "SESSION" -> sessionState == "PLAYING" || sessionState == "BUFFERING"
            "SIMPLE" -> simpleMedia?.key == "MEDIA_ACTIVE"
            else -> false
        }
        val activeSession = session?.takeIf { mediaSource == "SESSION" && mediaHot }

        val switches = if (screen == "OFF") 0 else RavenSceneFreshness.appSwitches(recent, now, 30_000L)
        val events = recent.count { now - it.at <= 60_000L }
        val notifMarker = recent.asReversed().firstOrNull {
            it.key == "NOTIFICATION_POSTED" && now - it.at <= 2 * 60_000L
        }
        val eyeActive = RavenScreenWatchService.isActive(context)
        val currentMotion = if (eyeActive && screen != "OFF") RavenScreenWatchService.latestMotion(context) else null
        return Scene(
            activeApp = focus.takeUnless { screen == "OFF" },
            screen = screen,
            mediaHot = mediaHot,
            mediaTitle = activeSession?.let { field(it.detail, "title") },
            mediaArtist = activeSession?.let { field(it.detail, "artist") },
            recentSwitches = switches,
            events60s = events,
            notificationSource = notifMarker?.let(::appLabel),
            notificationBurst = notifMarker?.let { field(it.detail, "burst")?.toIntOrNull() } ?: 0,
            notificationAlerting = notifMarker?.let { field(it.detail, "alerting") == "true" } ?: false,
            goblinEyeActive = eyeActive,
            lastVisualMotion = currentMotion,
            recentKeys = recent.takeLast(7).map { it.key },
        )
    }

    private fun appLabel(marker: RavenMarkerBus.Marker): String? {
        val named = field(marker.detail, "app")
        if (!named.isNullOrBlank()) return named.take(40)
        return field(marker.detail, "package")?.substringAfterLast('.')?.take(40)?.takeIf { it.isNotBlank() }
    }

    private fun field(detail: String, name: String): String? =
        Regex("(?:^|\\|)${Regex.escape(name)}:([^|]*)").find(detail)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
}

/** Scene facts must describe the current observation window, not future or stale events. */
internal object RavenSceneFreshness {
    fun within(at: Long, now: Long, maxAge: Long): Boolean =
        at >= 0L && now >= at && now - at <= maxAge

    // Marker observations are historical evidence, not an assertion about the OS foreground now.
    private val focusKeys = setOf("APP_ENTER", "WINDOW_CHANGE", "HOME_ENTER", "SYSTEM_DECK_OPENED",
        "SEARCH_OPENED", "APP_UNIVERSE_OPENED")
    internal fun foregroundGap(key: String): Boolean = key == "FOREGROUND_UNAVAILABLE" || key == "USER_PRESENT"

    private fun off(marker: RavenMarkerBus.Marker): Boolean =
        marker.key in setOf("DEVICE", "NIGHT") &&
            marker.detail.split('|').any { it.equals("screen:off", ignoreCase = true) }

    fun focus(recent: List<RavenMarkerBus.Marker>, now: Long): RavenMarkerBus.Marker? {
        val latest = recent.asReversed().firstOrNull {
            within(it.at, now, 30_000L) && (it.key in focusKeys || foregroundGap(it.key) || off(it))
        }
        return latest?.takeUnless { off(it) || foregroundGap(it.key) }
    }

    /** Count observed distinct package transitions, not duplicate callbacks or initial entry.
     * A launcher visit, missing package, or screen-off breaks the observed sequence.
     */
    fun appSwitches(recent: List<RavenMarkerBus.Marker>, now: Long, maxAge: Long): Int {
        var previous: String? = null
        var switches = 0
        for (marker in recent.filter { within(it.at, now, maxAge) }.distinctBy { it.id }) {
            if (foregroundGap(marker.key) || off(marker) || marker.key in focusKeys && marker.key !in setOf("APP_ENTER", "WINDOW_CHANGE")) {
                previous = null
                continue
            }
            if (marker.key != "APP_ENTER" && marker.key != "WINDOW_CHANGE") continue
            val pkg = marker.detail.split('|').filter { it.startsWith("package:") }.singleOrNull()
                ?.substringAfter(':')?.takeIf { it.matches(Regex("[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+")) }
            if (previous != null && pkg != null && previous != pkg) switches++
            previous = pkg
        }
        return switches
    }

    fun media(sessionAt: Long?, simpleAt: Long?, now: Long): String {
        val session = sessionAt?.takeIf { within(it, now, 600_000L) }
        val simple = simpleAt?.takeIf { within(it, now, 600_000L) }
        return when {
            simple != null && (session == null || simple >= session) -> "SIMPLE"
            session != null -> "SESSION"
            else -> "NONE"
        }
    }
}
