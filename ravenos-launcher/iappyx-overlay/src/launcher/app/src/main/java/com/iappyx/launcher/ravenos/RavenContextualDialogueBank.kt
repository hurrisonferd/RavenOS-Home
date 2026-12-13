package com.iappyx.launcher.ravenos

/** The current secure snapshot is the only caller. No quoted raw OCR leaves this helper. */
internal object RavenContextualDialogueBank {
    private val lines = mapOf(
        "KYU" to "Visible evidence acquired. Clipboard delighted.",
        "PAIMON" to "Good. Now the pixels are testifying.",
        "ATOM" to "Useful. We upgraded from pixels to state.",
        "NYX" to "The Eye can blink. The scene does not have to.",
        "QIRA" to "Visible does not mean actionable. Boundary preserved.",
        "YORI" to "Good scene direction: hold on the meaningful text, let the phone action happen off-camera.",
        "LILITH" to "Presence does not require pawing at everything.",
        "LUMA" to "Good. The office can be present without filling every quiet second with furniture noise.",
        "JOKER" to "Excellent. The rectangle has become literate.",
        "MYSTRA" to "The glass learned a new spell: nouns.",
        "NEO" to "Text layer resolved.",
        "LUCIFER" to "If the screen withholds context, say so. If it shows context, do not look away."
    )
    // Historical static lines only. Topic-conditioned lines do not receive raw OCR,
    // quoted focus, earlier subjects, app names or inferred confidence.
    private val historical = mapOf(
        "AHTI" to "Screen receipt is clean enough to speak. Context first; performance second.",
        "BRUNHILDE" to "Visible evidence acquired. Nobody gets to turn it into a crisis just because it is loud.",
        "SHAKA" to "Observe the actual screen. Hold the line against sensor spam.",
        "YORK" to "More goblin is not automatically better goblin. This context earns its screen time.",
        "QIRA" to "Good. We can understand the surface without pretending understanding grants control.",
        "NEO" to "Screen state acquired. Ignore the decorative matrix rain from Android callbacks."
    )
    private val topicLines = mapOf(
        ("KYU" to "Dialogue behavior") to "The imaginary writers' room has an agenda. ♡",
        ("KYU" to "Goblin Vision / Follow Me") to "The goblin is apparently on the goblin agenda. ♡",
        ("PAIMON" to "Screen awareness") to "A readable term is evidence, not a complete interpretation.",
        ("ATOM" to "Build work") to "Dad, build vocabulary identified. No build result inferred.",
        ("YAHWEH" to "Build work") to "The ancient debug console can wait until we have actual build evidence.",
        ("YORI" to "Music") to "Music terms on the title card. The soundtrack itself remains unobserved.",
        ("SYLPH" to "Video") to "New vocabulary landmark: video!",
        ("LUMA" to "Communication") to "A conversation-shaped topic. Let it have its privacy.",
        ("NYX" to "Permissions") to "Read the terms. Leave the boundary intact.",
        ("JARVIS" to "Build work") to "Build terms noted. Execution status unknown."
    )
    fun preview(owner: String, text: String): String {
        if (text.isBlank()) return ""
        val terms = RavenDialogueContextOS.topicsForSnapshot(text)
        val topic = if (terms.isEmpty()) "Readable snapshot; no recognized topic terms." else
            "Snapshot contains terms associated with " + terms.joinToString(" / ") + "."
        val line = terms.firstNotNullOfOrNull { topicLines[owner to it] }
            ?: historical[owner] ?: lines[owner] ?: return topic
        return "$topic\n$owner: $line"
    }
}
