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
    fun preview(owner: String, text: String): String {
        if (text.isBlank()) return ""
        val terms = RavenDialogueContextOS.topicsForSnapshot(text)
        val topic = if (terms.isEmpty()) "Readable snapshot; no recognized topic terms." else
            "Snapshot contains terms associated with " + terms.joinToString(" / ") + "."
        val line = lines[owner] ?: return topic
        return "$topic\n$owner: $line"
    }
}
