package com.iappyx.launcher.ravenos

import java.util.UUID

/** In-memory CarrierOS request/return boundary. No networking, storage or permission grant.
 * Consent and authentication must be independently verified by the caller, not model text.
 * The media transport must check current scope before each send and close on revocation.
 */
class RavenLiveSessionGate(private val nowMs: () -> Long) {
    enum class Mode { LIVE_VISION, LIVE_VOICE, AMBIENT, LOUNGE, COMPANION }
    enum class Privacy { SEMANTIC_ONLY, RAW_STREAM_AUTHORIZED }
    enum class Media { SEMANTIC, AUDIO_PCM, SCREEN_JPEG }
    data class Scope(val session: String, val member: String, val provider: String,
                     val sourceRevision: String, val roleContextHash: String,
                     val voiceProfile: String, val mode: Mode, val privacy: Privacy,
                     val consentId: String, val microphoneAllowed: Boolean,
                     val expiresAt: Long)
    data class Request(val id: String, val scope: Scope, val expiresAt: Long)
    data class Reply(val id: String, val session: String, val member: String,
                     val provider: String, val sourceRevision: String,
                     val roleContextHash: String, val text: String)
    private var scope: Scope? = null
    private var pending: Request? = null

    @Synchronized fun arm(next: Scope, consent: Boolean, authenticated: Boolean): Boolean {
        stop()
        if (!consent || !authenticated || next.session.isBlank() || next.member.isBlank() ||
            next.provider !in setOf("gemini", "openai", "local") ||
            !next.sourceRevision.matches(Regex("[0-9a-f]{40}")) ||
            !next.roleContextHash.matches(Regex("[0-9a-f]{64}")) ||
            next.voiceProfile.isBlank() || next.consentId.isBlank() || next.expiresAt <= nowMs()) return false
        scope = next
        return true
    }

    @Synchronized fun allowsMedia(expected: Scope, media: Media, consent: Boolean, authenticated: Boolean): Boolean {
        if (!consent || !authenticated || scope?.let { nowMs() >= it.expiresAt } == true) { stop(); return false }
        val current = scope ?: return false
        return current == expected && when (media) {
            Media.SEMANTIC -> true
            Media.AUDIO_PCM -> current.microphoneAllowed
            Media.SCREEN_JPEG -> current.privacy == Privacy.RAW_STREAM_AUTHORIZED
        }
    }

    @Synchronized fun request(consent: Boolean, authenticated: Boolean): Request? {
        if (!consent || !authenticated) { stop(); return null }
        val current = scope ?: return null
        val now = nowMs()
        if (now >= current.expiresAt) { stop(); return null }
        if (pending?.let { now < it.expiresAt } == true) return null
        return Request(UUID.randomUUID().toString(), current, minOf(current.expiresAt, now + 30_000L))
            .also { pending = it }
    }

    @Synchronized fun accept(reply: Reply, consent: Boolean, authenticated: Boolean): String? {
        if (!consent || !authenticated) { stop(); return null }
        val expected = pending ?: return null
        val current = scope ?: return null
        if (nowMs() >= expected.expiresAt || nowMs() >= current.expiresAt) { pending = null; return null }
        if (reply.id != expected.id || reply.session != current.session || reply.member != current.member ||
            reply.provider != current.provider || reply.sourceRevision != current.sourceRevision ||
            reply.roleContextHash != current.roleContextHash) return null
        if (reply.text.isBlank() || reply.text.length > 2_000) return null
        pending = null
        return reply.text
    }

    @Synchronized fun interrupt() { pending = null }
    @Synchronized fun stop() { pending = null; scope = null }
}
