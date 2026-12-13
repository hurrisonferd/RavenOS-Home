package com.iappyx.launcher.ravenos

/** Local replacement candidate; NOT wired to Android, GridMCP or a provider.
 * Only trusted host code may implement OwnerVerifier and Transport. No grant issuer here.
 */
class RavenLiveSessionGate(
    private val nowMs: () -> Long,
    private val verifier: OwnerVerifier,
    private val transport: Transport
) {
    enum class Media { SEMANTIC, AUDIO_PCM, SCREEN_JPEG, SYNC_METADATA }
    data class Scope(val session: String, val member: String, val provider: String,
        val sourceRevision: String, val roleContextHash: String, val voiceProfile: String,
        val mode: String, val consentId: String, val revocationEpoch: Long,
        val expiresAt: Long, val microphoneAllowed: Boolean, val captureScope: String?,
        val metadataAllowed: Boolean, val audience: String)
    data class Request(val id: String, val scope: Scope, val expiresAt: Long)
    data class Reply(val id: String, val scope: Scope, val text: String)
    // Only the settled Chat Sync v2 coordinate is permitted across this lane.
    data class SyncCoordinate(val settledHead: String, val syncDigest: String)

    /** Must verify exact signed owner claims, key trust, purpose/audience and provider authentication.
     * Return null for stale/unavailable revocation state, invalid signature or session binding.
     * Production implementation remains HOLD; fixture implements real signatures using a test key.
     */
    interface OwnerVerifier {
        fun verify(signedGrant: ByteArray): Scope?
        fun currentEpoch(consentId: String): Long?
        // Independent owner read, scoped to this authenticated grant. No candidate cursor.
        fun settledSync(scope: Scope): SyncCoordinate? = null
    }
    /** Host must close media socket, cancel queued frames and callbacks before returning true.
     * open must obtain fresh provider session binding; no reuse of previous transport.
     */
    interface Transport {
        fun closeAndDrain(): Boolean
        fun open(scope: Scope): Boolean
        fun send(scope: Scope, media: Media, captureScope: String?, bytes: ByteArray): Boolean
    }
    private var scope: Scope? = null
    private var grant: ByteArray? = null
    private var pending: Request? = null
    private var lastScreenAt: Long? = null
    private val usedSessions = mutableSetOf<String>() // process-local; durable replay protection is owner-side
    private val maxSessions = 1024 // fail closed instead of unbounded growth or evicting replay evidence
    private fun valid(s: Scope) = s.session.isNotBlank() && s.member == "KYU" &&
        s.provider in setOf("gemini","openai","local") && s.sourceRevision.matches(Regex("[0-9a-f]{40}")) &&
        s.roleContextHash.matches(Regex("[0-9a-f]{64}")) && s.voiceProfile.isNotBlank() &&
        s.mode in setOf("LIVE_VISION","LIVE_VOICE","AMBIENT","LOUNGE","COMPANION") &&
        s.consentId.isNotBlank() && s.revocationEpoch >= 0 && s.expiresAt > nowMs() &&
        s.audience == "ravenos-live-launcher" && (s.captureScope == null || s.captureScope.isNotBlank())
    private fun verified(bytes: ByteArray): Scope? = try { verifier.verify(bytes.copyOf()) } catch (_: Exception) { null }
    private fun epoch(s: Scope): Long? = try { verifier.currentEpoch(s.consentId) } catch (_: Exception) { null }
    private fun invalidate(): Boolean {
        scope = null; grant?.fill(0); grant = null; pending = null; lastScreenAt = null
        return try { transport.closeAndDrain() } catch (_: Exception) { false }
    }
    @Synchronized fun stop(): Boolean = invalidate()
    @Synchronized fun arm(expected: Scope, signedGrant: ByteArray): Boolean {
        // Failed teardown prevents any new open, including when the new grant is invalid.
        if (!invalidate()) return false
        val bytes = signedGrant.copyOf()
        val s = verified(bytes) ?: return false
        if (s != expected || !valid(s) || epoch(s) != s.revocationEpoch || usedSessions.size >= maxSessions || !usedSessions.add(s.session)) return false
        if (!try { transport.open(s) } catch (_: Exception) { false }) { invalidate(); return false }
        scope = s; grant = bytes
        if (active() == null) return false
        return true
    }
    private fun active(): Scope? {
        val s = scope ?: return null
        val b = grant ?: return null
        if (!valid(s) || epoch(s) != s.revocationEpoch || verified(b) != s) { invalidate(); return null }
        return s
    }
    @Synchronized fun send(expected: Scope, media: Media, captureScope: String?, bytes: ByteArray): Boolean {
        val s = active() ?: return false
        if (s != expected || bytes.isEmpty()) return false
        val allowed = when (media) {
            Media.SEMANTIC -> captureScope == null
            Media.AUDIO_PCM -> s.microphoneAllowed && captureScope == null
            Media.SCREEN_JPEG -> s.captureScope != null && s.captureScope == captureScope
            Media.SYNC_METADATA -> false // no arbitrary bytes on metadata lane
        }
        if (!allowed) return false
        // Bounded ingress only; JPEG markers are not a decoder or content attestation.
        val admitted = when (media) {
            Media.SEMANTIC -> bytes.size <= 8192
            Media.AUDIO_PCM -> bytes.size <= 6400 && bytes.size % 2 == 0
            Media.SCREEN_JPEG -> bytes.size in 4..524288 &&
                bytes[0] == 0xff.toByte() && bytes[1] == 0xd8.toByte() &&
                bytes[bytes.size - 2] == 0xff.toByte() && bytes.last() == 0xd9.toByte()
            Media.SYNC_METADATA -> false
        }
        if (!admitted) return false
        if (media == Media.SCREEN_JPEG) {
            val now = nowMs()
            val prior = lastScreenAt
            if (prior != null && (now < prior || now - prior < 1000L)) return false
            lastScreenAt = now
        }
        // Transport must independently reject queued media after revocation; this is the local synchronous boundary only.
        val sent = try { transport.send(s,media,captureScope,bytes.copyOf()) } catch (_: Exception) { false }
        if (!sent) invalidate()
        return sent
    }
    /** Owner event / scheduled host heartbeat must call this even when media is idle.
     * A false result means no active verified session, not a successful transport drain.
     */
    @Synchronized fun poll(): Boolean = active() != null
    @Synchronized fun sendSettledSync(expected: Scope, coordinate: SyncCoordinate): Boolean {
        val s = active() ?: return false
        if (s != expected || !s.metadataAllowed || !coordinate.settledHead.matches(Regex("[0-9a-f]{40}")) ||
            !coordinate.syncDigest.matches(Regex("[0-9a-f]{64}"))) return false
        val trusted = try { verifier.settledSync(s) } catch (_: Exception) { null }
        if (trusted != coordinate || active() != s) return false
        // Fixed two-field JSON; no arbitrary strings or transcript can enter the wire payload.
        val payload = ("{\"settled_head\":\"" + coordinate.settledHead + "\",\"sync_digest\":\"" + coordinate.syncDigest + "\"}").toByteArray(Charsets.UTF_8)
        val sent = try { transport.send(s, Media.SYNC_METADATA, null, payload) } catch (_: Exception) { false }
        if (!sent) invalidate()
        return sent
    }
    @Synchronized fun request(): Request? {
        val s = active() ?: return null
        val now = nowMs(); if (pending?.let { now < it.expiresAt } == true) return null
        return Request(java.util.UUID.randomUUID().toString(),s,minOf(s.expiresAt,now+30_000)).also { pending = it }
    }
    @Synchronized fun accept(reply: Reply): String? {
        val s = active() ?: return null
        val p = pending ?: return null
        if (nowMs() >= p.expiresAt) { pending = null; return null }
        if (reply.id != p.id || reply.scope != s || p.scope != s || reply.text.isBlank() || reply.text.length > 2000) return null
        pending = null; return reply.text
    }
    @Synchronized fun interrupt() { pending = null }
}
