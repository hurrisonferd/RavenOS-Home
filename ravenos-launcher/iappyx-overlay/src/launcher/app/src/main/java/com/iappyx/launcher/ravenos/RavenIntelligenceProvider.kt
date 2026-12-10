package com.iappyx.launcher.ravenos

/**
 * Provider-neutral IntelligenceOS contract.
 * RavenOS Launcher must remain fully usable when the selected provider is NONE.
 */
enum class RavenIntelligenceCapability {
    CHAT,
    SURFACE_GENERATION,
    WALLPAPER_GENERATION,
    LAYOUT_PLANNING,
    CODE,
    VISION,
}

enum class RavenChatRole { SYSTEM, USER, ASSISTANT }
data class RavenChatMessage(val role: RavenChatRole, val text: String)

data class RavenIntelligenceRequest(
    val capability: RavenIntelligenceCapability,
    val prompt: String,
    val context: Map<String, String> = emptyMap(),
    val messages: List<RavenChatMessage> = emptyList(),
) {
    /** Explicit conversation only: system, up to two complete exchanges, latest user. */
    fun validChatMessages(): Boolean = messages.size in 2..6 && messages.size % 2 == 0 &&
        messages[0].role == RavenChatRole.SYSTEM && messages.withIndex().all { (i, message) ->
            val expected = when { i == 0 -> RavenChatRole.SYSTEM; i % 2 == 1 -> RavenChatRole.USER; else -> RavenChatRole.ASSISTANT }
            val limit = when (expected) { RavenChatRole.SYSTEM -> 4096; RavenChatRole.USER -> 400; RavenChatRole.ASSISTANT -> 600 }
            message.role == expected && message.text.isNotBlank() && message.text.length <= limit &&
                message.text.none { it.isISOControl() && it != '\n' && it != '\t' }
        }
}

data class RavenIntelligenceResult(
    val ok: Boolean,
    val text: String = "",
    val provider: String,
    val error: String? = null,
)

interface RavenIntelligenceProvider {
    val id: String
    val capabilities: Set<RavenIntelligenceCapability>
    fun isAvailable(): Boolean
    fun run(request: RavenIntelligenceRequest): RavenIntelligenceResult
}

object RavenNoIntelligenceProvider : RavenIntelligenceProvider {
    override val id: String = "none"
    override val capabilities: Set<RavenIntelligenceCapability> = emptySet()
    override fun isAvailable(): Boolean = true
    override fun run(request: RavenIntelligenceRequest): RavenIntelligenceResult =
        RavenIntelligenceResult(
            ok = false,
            provider = id,
            error = "No intelligence provider selected; deterministic launcher functions remain available.",
        )
}

/** Manual ferry mode: Studio can emit prompts and accept returned artifacts without an API key. */
object RavenManualIntelligenceProvider : RavenIntelligenceProvider {
    override val id: String = "manual"
    override val capabilities: Set<RavenIntelligenceCapability> = RavenIntelligenceCapability.entries.toSet()
    override fun isAvailable(): Boolean = true
    override fun run(request: RavenIntelligenceRequest): RavenIntelligenceResult =
        RavenIntelligenceResult(
            ok = true,
            provider = id,
            text = request.prompt,
        )
}
