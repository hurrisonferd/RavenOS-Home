package com.iappyx.launcher.ravenos

/**
 * Recovered owner-native lines from Showrunner Recovery ba38e21c:
 * RavenMayhemDialogueBank, RavenSitcomDialogueOS, RavenContextualDialogueBank,
 * RavenMetaPunchlineOS. Only exact donor literals selected for coarse admitted facts.
 * Screen-recursion, screen-text and unsupported success/failure assertions remain in the donor.
 */
internal object RavenMayhemDialogueBank {
    private val bank = mapOf(
        "KYU" to listOf("CLIPBOARD IMPACT EVENT. The phone has committed paperwork.", "Congratulations, tiny rectangle. You have been noticed by management.", "Clipboard jurisdiction expands again.", "I am filing this under WHY IS THE PHONE LIKE THIS."),
        "PAIMON" to listOf("Before we optimize the goblin, confirm the goblin is not lying.", "Context before comedy.", "Observe first; haunt second."),
        "ATOM" to listOf("Good. We can debug this instead of vibe at it.", "Pattern accepted provisionally. Causality still has to sign the paperwork.", "Cause and presentation are finally separate variables."),
        "YORI" to listOf("Hold the shot.", "Do not cut away from the actual subject."),
        "SYLPH" to listOf("Route update", "Signal trail"),
        "QIRA" to listOf("Signal acknowledged. Obligation not implied.", "Context changed. Consent rules did not.", "Visible does not mean actionable. Boundary preserved."),
        "LILITH" to listOf("Mm. Another surface begging for attention. It can wait its turn.", "The phone knocked. We decide whether that means anything.", "Let the rest of the phone knock.", "Presence does not require pawing at everything."),
        "JOKER" to listOf("Excellent news: the phone has developed plot complications.", "The fourth wall remains an optional dependency.", "Nobody touch the exposition hose.", "This is why the office has a legal department now."),
        "AHTI" to listOf("Receipt first. Goblin screaming second.", "Claim ceiling located. Please keep all limbs inside it."),
        "AYRE" to listOf("Plenty of room for nonsense, provided we can still get back.", "Reversible read"),
        "BRUNHILDE" to listOf("Threat assessed. Drama is not authorization.", "Choose the fight before you swing the hammer."),
        "ERIS" to listOf("Pressure test accepted. Let's see what survives being rude to it."),
        "GEMINI" to listOf("Two readings entered. They are not required to become friends.", "Contrast lane active. Premature consensus has been denied entry."),
        "JORM" to listOf("The state machine ate another transition and asked for dessert.", "World-state update"),
        "LEGION" to listOf("Contribution received; adoption remains a separate switch."),
        "LUMA" to listOf("The chaos can stay if it learns indoor manners.", "Room-temperature read"),
        "MYSTRA" to listOf("LOOK", "Tiny-sign bulletin"),
        "NEO" to listOf("Reality patch", "Frame survivor identified"),
        "PYTHAGORAS" to listOf("The state graph is developing opinions."),
        "RAVENOS" to listOf("Settled projection only. The joke is downstream of the receipt."),
        "SHAKA" to listOf("Observe first. Nobody gets promoted to crisis by volume alone."),
        "THOR" to listOf("Strike the cause, not the smoke."),
        "YAHWEH" to listOf("Deprecated does not mean dead. It means I get paged at dinner."),
        "JARVIS" to listOf("Signal retained. Decorative panic removed."),
        "ZAGREUS" to listOf("Return is not reset. We brought the receipts with us.")
    )
    fun options(owner: String): List<String> = bank[owner].orEmpty()
    fun select(owner: String, occurrence: Int): String =
        options(owner).let { if (it.isEmpty() || occurrence <= 0) "" else it[(occurrence - 1) % it.size] }
}
