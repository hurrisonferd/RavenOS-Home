package com.iappyx.launcher.ravenos

import org.json.JSONArray
import org.json.JSONObject

/** Optional llama-server pilot. Installation is explicit, session-only and defaults to OFF. */
internal object RavenLlamaLocalProvider : RavenLocalIntelligence {
    override val id = "llama-loopback"
    override val capabilities = setOf(RavenIntelligenceCapability.CHAT)
    private val transport = RavenLoopbackChat()
    private val inferenceLock = java.util.concurrent.locks.ReentrantLock()
    // Configured does not mean healthy. An unavailable server falls back without a retry.
    override fun isAvailable() = true
    override fun run(request: RavenIntelligenceRequest): RavenIntelligenceResult {
        fun failed() = RavenIntelligenceResult(false, provider = id, error = "local_model_unavailable_or_invalid")
        if (request.capability !in capabilities || request.context.isNotEmpty()) return failed()
        val interactive = request.messages.isNotEmpty()
        if (interactive && !request.validChatMessages()) return failed()
        if (!inferenceLock.tryLock()) return failed()
        return try {
            val messages = JSONArray()
            if (interactive) request.messages.forEach { message ->
                messages.put(JSONObject().put("role", message.role.name.lowercase(java.util.Locale.ROOT))
                    .put("content", message.text))
            } else messages.put(JSONObject().put("role", "user").put("content", request.prompt))
            val payload = JSONObject().put("messages", messages).put("stream", false)
                .put("max_tokens", 48).put("temperature", 0.7).toString()
            val raw = transport.post(payload, interactive) ?: return failed()
            val choice = JSONObject(raw).getJSONArray("choices").getJSONObject(0)
            val message = choice.getJSONObject("message")
            if (message.optString("role") != "assistant" || message.has("tool_calls")) return failed()
            val text = message.opt("content") as? String ?: return failed()
            RavenIntelligenceResult(true, text, id)
        } catch (_: Exception) { failed() } finally { inferenceLock.unlock() }
    }
}
