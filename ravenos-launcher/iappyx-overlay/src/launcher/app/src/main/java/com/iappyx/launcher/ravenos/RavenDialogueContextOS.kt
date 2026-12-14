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
    // Restricted ambient vocabulary, not unrestricted OCR or model interpretation.
    // A single overlay header ("META GOBLIN") never establishes a subject.
    private fun matches(text: String, word: String): Boolean =
        Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(word) + "(?![\\p{L}\\p{N}])").containsMatchIn(text)
    fun ambientTopic(text: String): String? {
        val v = text.take(1200).lowercase(java.util.Locale.ROOT)
        fun any(words: List<String>) = words.any { matches(v,it) }
        if (any(listOf("password","passcode","verification code","secret key","credit card","bank account","medical record","private key","recovery phrase"))) return null
        val project = any(listOf("goblinvision","goblin vision","meta goblin","ravenos launcher","ravenos"))
        val build = any(listOf("apk","kotlin","compile","gradle","build"))
        val dialogue = any(listOf("dialogue","commentary","showrunner","sitcom"))
        val music = any(listOf("playlist","album","now playing","track"))
        if (project && (dialogue || any(listOf("orb","follow me","goblin eye")))) return "GOBLIN"
        if (build && any(listOf("commit","github","regression","apk","kotlin","gradle")) &&
            listOf("apk","kotlin","compile","gradle","build","commit","github","regression").count { matches(v,it) } >= 2) return "BUILD"
        if (music && any(listOf("music","song","playlist","album","track")) &&
            listOf("music","song","playlist","album","track","now playing").count { matches(v,it) } >= 2) return "MUSIC"
        if (dialogue && any(listOf("character","personality","jokes","showrunner","sitcom"))) return "DIALOGUE"
        if (any(listOf("spritesheet","sprite sheet","animation","keyframe","gif")) &&
            any(listOf("transparent","frames","loop","wings","rig","idle"))) return "ANIMATION"
        if (any(listOf("inventory","quest","checkpoint","respawn","boss")) &&
            any(listOf("game","level","stamina","xp","mana","loot"))) return "GAME"
        if (any(listOf("episode","season","subtitles","trailer")) &&
            any(listOf("watch","episodes","anime","series","streaming"))) return "SHOW"
        return null
    }
    fun topicsForSnapshot(text: String): List<String> {
        val limited = text.take(600).lowercase(java.util.Locale.ROOT)
        return compiled.entries.filter { (_, patterns) -> patterns.any { it.containsMatchIn(limited) } }.map { it.key }.take(2)
    }
}
