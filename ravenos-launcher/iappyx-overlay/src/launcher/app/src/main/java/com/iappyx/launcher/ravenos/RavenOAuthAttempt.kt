package com.iappyx.launcher.ravenos

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/** Candidate public OAuth client state. No network, persistent token storage or consent authority. */
class RavenOAuthAttempt(private val elapsedMs: () -> Long) {
    class Launch(val url: String)
    class Exchange(val tokenEndpoint: String, val formBody: String) // never log body
    private class Pending(val state: String, val verifier: String, val client: String,
                          val redirect: String, val start: Long)
    private var pending: Pending? = null
    private val random = SecureRandom()
    private val issuer = "https://sbzuxijvffumsmrdjeik.supabase.co/auth/v1"
    private val redirectUri = "com.ravenos.launcher://oauth2redirect/gridmcp"
    private fun randomUrl() = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also(random::nextBytes))
    private fun encode(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun form(fields: Map<String,String>) = fields.entries.joinToString("&") { encode(it.key)+"="+encode(it.value) }
    @Synchronized fun begin(clientId: String): Launch? {
        pending = null
        val now = elapsedMs()
        if (now < 0 || !clientId.matches(Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))) return null
        val p = Pending(randomUrl(), randomUrl(), clientId, redirectUri, now)
        val challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(p.verifier.toByteArray(Charsets.US_ASCII)))
        pending = p
        return Launch(issuer+"/oauth/authorize?"+form(linkedMapOf("response_type" to "code", "client_id" to clientId, "redirect_uri" to redirectUri, "scope" to "openid", "state" to p.state, "code_challenge" to challenge, "code_challenge_method" to "S256")))
    }
    @Synchronized fun acceptCallback(raw: String): Exchange? {
        val p = pending ?: return null
        // A callback may be used at most once, even on failure.
        pending = null
        val now = elapsedMs()
        if (now < p.start || now-p.start >= 300_000 || raw.length > 8192) return null
        val params = try {
            val uri = URI(raw)
            val expected = URI(p.redirect)
            if (uri.isOpaque || uri.scheme != expected.scheme || uri.rawAuthority != expected.rawAuthority || uri.rawPath != expected.rawPath || uri.rawFragment != null) return null
            val entries = linkedMapOf<String,String>()
            for (part in (uri.rawQuery ?: return null).split('&')) {
                val kv = part.split('=',limit=2)
                if (kv.size != 2) return null
                val k=URLDecoder.decode(kv[0], "UTF-8"); val v=URLDecoder.decode(kv[1], "UTF-8")
                if (entries.put(k,v)!=null) return null
            }
            entries
        } catch (_:Exception) { return null }
        if (params.keys.any { it !in setOf("code","state","iss") } || params["iss"]?.let { it != issuer } == true) return null
        val state = params["state"] ?: return null
        if (!MessageDigest.isEqual(state.toByteArray(),p.state.toByteArray())) return null
        val code = params["code"] ?: return null
        if (code.isBlank() || code.length>2048 || code.any { it.isISOControl() }) return null
        return Exchange(issuer+"/oauth/token",form(linkedMapOf("grant_type" to "authorization_code", "client_id" to p.client,"redirect_uri" to p.redirect,"code" to code,"code_verifier" to p.verifier)))
    }
    @Synchronized fun cancel() { pending = null }
}
