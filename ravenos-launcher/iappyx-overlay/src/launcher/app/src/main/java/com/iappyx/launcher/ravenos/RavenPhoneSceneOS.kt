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
        val currentMotion = if (eyeActive && screen != "OFF") RavenScreenWatchService.latestMotion(context) else null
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
            lastVisualMotion = currentMotion,
            recentKeys = recent.takeLast(7).map { it.key },
        )
    }

    /** One-shot chat-only Android observation; never use the persisted marker ring for live playback.
     * Caller must explicitly enable local media context. No capture, controls, storage or network.
     */
    internal fun readSharedMedia(context: Context, consent: Boolean): RavenLocalChatSession.Media? {
        if (!consent || android.os.Build.VERSION.SDK_INT < 27) return null
        return try {
            fun visible(): Boolean =
                context.getSystemService(android.os.PowerManager::class.java)?.isInteractive == true &&
                    context.getSystemService(android.app.KeyguardManager::class.java)?.isDeviceLocked == false
            if (!visible()) return null
            val notifications = context.getSystemService(android.app.NotificationManager::class.java) ?: return null
            val manager = context.getSystemService(android.media.session.MediaSessionManager::class.java) ?: return null
            val listenerIntent = android.content.Intent("android.service.notification.NotificationListenerService")
                .setPackage(context.packageName)
            val listener = context.packageManager.queryIntentServices(listenerIntent, 0).mapNotNull { resolved ->
                val service = resolved.serviceInfo ?: return@mapNotNull null
                if (service.packageName != context.packageName ||
                    service.permission != "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE") return@mapNotNull null
                android.content.ComponentName(service.packageName, service.name)
            }.distinct().filter { notifications.isNotificationListenerAccessGranted(it) }.singleOrNull() ?: return null
            fun playingControllers() = manager.getActiveSessions(listener).filter {
                it.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING
            }
            val controller = playingControllers().singleOrNull() ?: return null
            val first = controller.metadata ?: return null
            val state = controller.playbackState ?: return null
            if (state.state != android.media.session.PlaybackState.STATE_PLAYING) return null
            val secondController = playingControllers().singleOrNull() ?: return null
            if (secondController.sessionToken != controller.sessionToken) return null
            val second = secondController.metadata ?: return null
            val checkState = secondController.playbackState ?: return null
            if (checkState.state != state.state || checkState.position != state.position ||
                checkState.lastPositionUpdateTime != state.lastPositionUpdateTime ||
                checkState.playbackSpeed != state.playbackSpeed ||
                checkState.activeQueueItemId != state.activeQueueItemId) return null
            val titleKey = android.media.MediaMetadata.METADATA_KEY_TITLE
            val artistKey = android.media.MediaMetadata.METADATA_KEY_ARTIST
            val idKey = android.media.MediaMetadata.METADATA_KEY_MEDIA_ID
            val durationKey = android.media.MediaMetadata.METADATA_KEY_DURATION
            if (listOf(titleKey, artistKey, idKey).any { first.getString(it) != second.getString(it) } ||
                first.getLong(durationKey) != second.getLong(durationKey)) return null
            val title = second.getString(titleKey)?.takeIf { RavenLocalChatSession.Media.clean(it, 96) } ?: return null
            val artist = second.getString(artistKey)?.takeIf { RavenLocalChatSession.Media.clean(it, 80) }
            val mediaId = second.getString(idKey)?.takeIf { RavenLocalChatSession.Media.clean(it, 256) }
            val observedAt = android.os.SystemClock.elapsedRealtime()
            if (!visible() || !notifications.isNotificationListenerAccessGranted(listener)) return null
            RavenLocalChatSession.Media(
                title, artist, secondController.packageName, mediaId, observedAt, checkState.position,
                checkState.lastPositionUpdateTime, checkState.playbackSpeed,
                second.getLong(durationKey).takeIf { it > 0 }, true,
            ).takeIf { it.current(android.os.SystemClock.elapsedRealtime()) }
        } catch (_: Exception) { null }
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
