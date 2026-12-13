package com.iappyx.launcher.ravenos

/** Historical screen-topic vocabulary, now restricted to an explicit local secure snapshot.
 * Stateless: no OCR retention, no automatic read, no provider, no marker emission.
 */
internal object RavenDialogueContextOS {
    private val topics = linkedMapOf(
        "Goblin Vision / Follow Me" to listOf("goblin vision", "meta goblin", "follow me", "follow-me", "ravenos launcher"),
        "Dialogue behavior" to listOf("dialogue bank", "dialogue", "commentary"),
        "Screen awareness" to listOf("screen awareness", "ocr", "visible text", "screen context"),
        "Permissions" to listOf("permission", "accessibility", "appear on top", "notification access"),
        "Build work" to listOf("commit", "compile", "apk", "kotlin", "github", "branch", "build"),
        "Music" to listOf("music", "track", "song", "album")
    )
    fun topicsForSnapshot(text: String): List<String> {
        val limited = text.take(600).lowercase(java.util.Locale.ROOT)
        return topics.entries.filter { (_, words) -> words.any { word ->
            Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(word) + "(?![\\p{L}\\p{N}])").containsMatchIn(limited)
        } }.map { it.key }.take(2)
    }
}
