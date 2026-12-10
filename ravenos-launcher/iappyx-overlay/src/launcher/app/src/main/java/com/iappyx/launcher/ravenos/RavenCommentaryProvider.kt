package com.iappyx.launcher.ravenos

/** Local provider seam. No installed provider means the existing deterministic path. */
internal object RavenCommentaryProvider {
    data class Request(val owner: String, val event: String, val lane: String, val notes: List<String>,
        val scene: RavenCommentaryContext.Scene = RavenCommentaryContext.Scene())
    data class Proposal(val owner: String, val dialogue: String?)
    fun interface LocalModel { fun infer(request: Request): Proposal? }

    class Binding internal constructor(val model: LocalModel)
    @Volatile private var binding: Binding? = null
    // Only an app-owned, explicitly configured local runtime may install a provider.
    fun installLocal(provider: LocalModel?) { binding = provider?.let(::Binding) }
    fun current(): LocalModel? = binding?.model
    fun snapshot(): Binding? = binding
    fun isCurrent(expected: Binding): Boolean = binding === expected

    /** Null = invalid/unavailable (fallback); empty = explicit silence; text = dialogue. */
    fun accept(request: Request, proposal: Proposal?): String? {
        if (proposal == null || proposal.owner != request.owner) return null
        val text = proposal.dialogue ?: return null
        if (text.any { it.isISOControl() && it != '\n' && it != '\t' }) return null
        val clean = text.replace(Regex("\\s+"), " ").trim()
        if (clean == "[SILENCE]") return ""
        if (clean.startsWith("[SILENCE]", ignoreCase = true)) return null
        return clean.takeIf { it.isNotEmpty() && it.length <= 196 }
    }
}
