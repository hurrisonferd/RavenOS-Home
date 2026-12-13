package com.iappyx.launcher.ravenos

/** Coarse phone-mode adaptation of the historical Sitcom Director and Dialogue organs.
 * No sensing, raw screen, persistent subject history, or effect authority.
 * The existing Goblin Brain and post-once governor retain all admission authority.
 */
internal object RavenSitcomDialogueOS {
    const val MAX_DIALOGUE = 340
    data class Beat(val text: String, val secondaryOwner: String? = null, val secondary: String = "")
    private val pairs = mapOf(
        "KYU" to ("JOKER" to "Two goblins maximum; this is not a committee."),
        "ATOM" to ("PAIMON" to "Context before comedy."),
        "YORI" to ("LUMA" to "Hold the shot."),
        "LILITH" to ("KYU" to "Mm. One clipboard bonk, then let the screen breathe."),
        "JORM" to ("PYTHAGORAS" to "Recurrence geometry"),
        "THOR" to ("EDISON" to "Instrument first, hammer second. I know. I hate that you are right."),
        "JOKER" to ("KYU" to "I object to the phrase ‘containment plan’ on procedural grounds."),
        "PAIMON" to ("ATOM" to "I checked the premise. Keep the causal read.")
    )
    fun compose(owner: String, event: String, truth: String, occurrence: Int,
        allowed: Boolean, trusted: Boolean, quiet: Boolean, boundary: Boolean,
        protectedScene: Boolean, pinned: Boolean, eligibleOwners: Set<String>): Beat {
        if (!allowed || truth.isBlank()) return Beat("")
        if (!trusted || quiet || boundary || protectedScene || occurrence <= 0 ||
            event !in setOf("APP_ENTER", "HOME_ENTER", "MEDIA_SESSION", "SCREEN_VISUAL")) return Beat(truth)
        val stinger = RavenMayhemDialogueBank.select(owner, occurrence, event)
        val primary = if (stinger.isBlank() || truth.contains(stinger) ||
            truth.length + 2 + stinger.length > MAX_DIALOGUE) truth else "$truth  $stinger"
        val pair = pairs[owner]
        if (pinned || occurrence % 5 != 0 || pair == null || pair.first == owner ||
            pair.first !in eligibleOwners) return Beat(primary)
        val aside = "↳ ${pair.first}: ${pair.second}"
        if (primary.length + 2 + aside.length > MAX_DIALOGUE) return Beat(primary)
        return Beat("$primary  $aside", pair.first, pair.second)
    }
}
