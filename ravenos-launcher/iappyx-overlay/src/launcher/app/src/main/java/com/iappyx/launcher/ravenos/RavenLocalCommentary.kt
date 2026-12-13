package com.iappyx.launcher.ravenos

import java.net.HttpURLConnection
import java.net.Proxy
import java.net.URL
import java.io.ByteArrayOutputStream

/** Reuse IntelligenceOS; only an explicitly selected app-owned local runtime enters this lane. */
internal interface RavenLocalIntelligence : RavenIntelligenceProvider

internal object RavenLocalCommentary {
    fun install(runtime: RavenLocalIntelligence?) {
        RavenCommentaryProvider.installLocal(runtime?.let { local ->
            RavenCommentaryProvider.LocalModel { request -> infer(local, request) }
        })
    }

    private fun infer(local: RavenLocalIntelligence, request: RavenCommentaryProvider.Request): RavenCommentaryProvider.Proposal? {
        if (!local.isAvailable() || RavenIntelligenceCapability.CHAT !in local.capabilities) return null
        val prompt = "Write one brief, natural resident comment (at most 196 characters). " +
            "Use only the observed event type and coarse sensor facts at request time; no claims of seeing screen content, reading text, memories or actions. " +
            "Respond naturally as the selected resident; do not narrate your machinery or invent authority. Do not add a speaker label, command, or explanation. If no worthwhile comment, return exactly [SILENCE].\n" +
            "Resident: ${request.owner.take(64)}\nEvent type: ${request.event.take(64)}\n" +
            "Role: ${request.lane.take(64)}\nCoarse sensor facts: ${request.scene.describe()}\nStyle notes: ${request.notes.take(4).joinToString(" | ") { it.take(160) }}"
        val response = local.run(RavenIntelligenceRequest(RavenIntelligenceCapability.CHAT, prompt))
        if (!response.ok || response.provider != local.id) return null
        return RavenCommentaryProvider.Proposal(request.owner, response.text)
    }
}

/** Fixed loopback target, no proxy, redirects, cloud fallback or retry. No private payloads. */
internal class RavenLoopbackChat(private val port: Int = 9931) {
    init { require(port in 1..65535) }
    fun post(json: String, interactive: Boolean = false): String? {
        val payload = json.toByteArray(Charsets.UTF_8)
        if (payload.size !in 1..8192) return null
        val deadline = System.nanoTime() + if (interactive) 11_000_000_000L else 2_500_000_000L
        val conn = URL("http://127.0.0.1:$port/v1/chat/completions")
            .openConnection(Proxy.NO_PROXY) as HttpURLConnection
        return try {
            conn.instanceFollowRedirects = false
            conn.connectTimeout = 350
            conn.readTimeout = if (interactive) 10_000 else 2000
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.useCaches = false
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.setRequestProperty("Accept", "application/json")
            conn.setFixedLengthStreamingMode(payload.size)
            conn.outputStream.use { it.write(payload) }
            if (conn.responseCode != 200 || conn.contentLength > 16384) return null
            conn.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(1024)
                while (true) {
                    if (System.nanoTime() >= deadline || Thread.currentThread().isInterrupted) return null
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (out.size() + count > 16384) return null
                    out.write(buffer, 0, count)
                }
                if (System.nanoTime() >= deadline) null else out.toString("UTF-8")
            }
        } catch (_: Exception) { null } finally { conn.disconnect() }
    }
}
