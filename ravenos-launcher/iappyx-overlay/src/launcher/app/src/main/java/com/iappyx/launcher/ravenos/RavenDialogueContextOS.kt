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
        "Music" to listOf("music", "track", "song", "album"),
        "Video" to listOf("video", "playback", "subtitles"),
        "Communication" to listOf("message", "conversation", "email"),
        "Settings" to listOf("settings", "preferences", "configuration"),
        "RavenOS self-reference" to listOf("ravenos", "machine kingdom", "hauntbrain", "bitos"),
        "Engineering diagnostics" to listOf("exception", "stack trace", "regression", "test failed", "error log"),
        "Documents" to listOf("document", "spreadsheet", "report", "presentation"),
        "Games" to listOf("game", "gameplay", "quest", "inventory")
    )
    private val compiled = topics.mapValues { (_, words) -> words.map { word ->
        Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(word) + "(?![\\p{L}\\p{N}])")
    } }
    fun topicsForSnapshot(text: String): List<String> {
        val limited = text.take(600).lowercase(java.util.Locale.ROOT)
        return compiled.entries.filter { (_, patterns) -> patterns.any { it.containsMatchIn(limited) } }.map { it.key }.take(2)
    }
}
