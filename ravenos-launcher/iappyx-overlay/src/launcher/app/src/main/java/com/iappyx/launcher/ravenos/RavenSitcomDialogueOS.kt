package com.iappyx.launcher.ravenos

/** Historical phone-mode composition; factual admission and posting remain with Goblin Brain. */
internal object RavenSitcomDialogueOS {
    const val MAX_DIALOGUE = 340
    data class Beat(val text: String, val secondaryOwner: String? = null, val secondary: String = "")
    data class Display(val primary: String, val secondaryOwner: String? = null, val secondary: String = "")

    private fun pairLine(owner: String, secondary: String, nextCount: Int): String {
        val pair = setOf(owner, secondary)
        val callback = nextCount in setOf(3,5,8,13)
        return when (pair) {
            setOf("KYU","JOKER") -> if (callback)
                "We have done this enough times that the clipboard now has a laugh track."
                else "Two goblins maximum; this is not a committee."
            setOf("ATOM","PAIMON") -> "Context before comedy."
            setOf("YORI","LUMA") -> "Hold the shot."
            setOf("LILITH","KYU") -> "Mm. One clipboard bonk, then let the screen breathe."
            setOf("JORM","PYTHAGORAS") -> "Recurrence geometry"
            setOf("THOR","EDISON") -> "Instrument first, hammer second. I know. I hate that you are right."
            setOf("YAHWEH","JOKER") -> "I am revoking your access to the ancient debug console. Again."
            else -> if (callback) "One rebuttal. Then back to work." else "Crosstalk, not a town hall."
        }
    }
    fun compose(owner: String, event: String, truth: String, occurrence: Int,
        allowed: Boolean, trusted: Boolean, quiet: Boolean, boundary: Boolean,
        protectedScene: Boolean, pinned: Boolean, eligibleOwners: Set<String>): Beat {
        if (!allowed || truth.isBlank()) return Beat("")
        if (!trusted || quiet || boundary || protectedScene || occurrence <= 0 ||
            event !in setOf("APP_ENTER", "HOME_ENTER", "MEDIA_SESSION", "SCREEN_VISUAL")) return Beat(truth)
        val stinger = RavenMayhemDialogueBank.select(owner, occurrence, event)
        val primary = if (stinger.isBlank() || truth.contains(stinger) ||
            truth.length + 2 + stinger.length > MAX_DIALOGUE) truth else "$truth  $stinger"
        val direction = RavenSitcomDirectorOS.direct(owner,occurrence,pinned,eligibleOwners) ?: return Beat(primary)
        val line = pairLine(owner,direction.secondary,direction.nextPostedCount)
        val aside = "↳ ${direction.secondary}: $line"
        if (primary.length + 2 + aside.length > MAX_DIALOGUE) return Beat(primary)
        return Beat("$primary  $aside", direction.secondary, line)
    }
    // Split only the exact typed suffix. A legacy/user string that resembles an aside
    // remains primary text; no guessed speaker identity and no duplicated dialogue.
    fun display(text: String, owner: String?, secondary: String): Display {
        if (owner.isNullOrBlank() || secondary.isBlank()) return Display(text)
        val suffix = "↳ $owner: $secondary"
        if (!text.endsWith(suffix)) return Display(text)
        val primary = text.removeSuffix(suffix).trimEnd()
        return if (primary.isBlank()) Display(text) else Display(primary,owner,secondary)
    }
}
