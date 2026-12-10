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
        val recent = RavenMarkerBus.recent(context, 64).filter { it.at >= 0L && it.at <= now }
        val focusMarker = recent.asReversed().firstOrNull {
            it.key == "APP_ENTER" || it.key == "HOME_ENTER" || it.key == "SYSTEM_DECK_OPENED" ||
                it.key == "SEARCH_OPENED" || it.key == "APP_UNIVERSE_OPENED"
        }
        val focus = when (focusMarker?.key) {
            "APP_ENTER" -> appLabel(focusMarker)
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

        val switches = recent.count { it.key == "APP_ENTER" && now - it.at <= 30_000L }
        val events = recent.count { now - it.at <= 60_000L }
        val notifMarker = recent.asReversed().firstOrNull {
            it.key == "NOTIFICATION_POSTED" && now - it.at <= 2 * 60_000L
        }
        val eyeActive = RavenScreenWatchService.isActive(context)
        val visual = recent.asReversed().firstOrNull {
            it.key == "SCREEN_VISUAL" && it.detail.contains("state:changed") && RavenSceneFreshness.within(it.at, now, 120_000L)
        }
        return Scene(
            activeApp = focus,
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
            lastVisualMotion = visual?.takeIf { eyeActive && screen != "OFF" }?.let { field(it.detail, "motion")?.toIntOrNull() },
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
