package com.iappyx.launcher.ravenos

import android.content.Context

/** One-shot chat-only Android observation; never use the persisted marker ring for live playback.
 * Caller must explicitly enable local media context. No capture, controls, storage or network.
 */
internal fun RavenPhoneSceneOS.readSharedMedia(context: Context, consent: Boolean): RavenLocalChatSession.Media? {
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

