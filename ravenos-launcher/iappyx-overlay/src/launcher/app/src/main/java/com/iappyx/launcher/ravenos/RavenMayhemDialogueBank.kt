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
        "ATOM" to listOf("Good. We can debug this instead of vibe at it.", "Cause and presentation are finally separate variables."),
        "YORI" to listOf("Hold the shot.", "Do not cut away from the actual subject."),
        "SYLPH" to listOf("Route update", "Signal trail"),
        "QIRA" to listOf("Signal acknowledged. Obligation not implied.", "Context changed. Consent rules did not.", "Visible does not mean actionable. Boundary preserved.", "Good. We can understand the surface without pretending understanding grants control."),
        "LILITH" to listOf("Mm. Another surface begging for attention. It can wait its turn.", "The phone knocked. We decide whether that means anything.", "Let the rest of the phone knock.", "Presence does not require pawing at everything."),
        "JOKER" to listOf("Excellent news: the phone has developed plot complications.", "The fourth wall remains an optional dependency.", "Nobody touch the exposition hose.", "This is why the office has a legal department now."),
        "AHTI" to listOf("Receipt first. Goblin screaming second.", "Claim ceiling located. Please keep all limbs inside it."),
        "AYRE" to listOf("Plenty of room for nonsense, provided we can still get back.", "Reversible read"),
        "BRUNHILDE" to listOf("Choose the fight before you swing the hammer.", "Not every alarm deserves a war. This one gets judgment first."),
        // Historical fault and multi-witness assertions need stronger evidence than a coarse phone event.
        "JORM" to listOf("The state machine ate another transition and asked for dessert.", "World-state update"),
        "LEGION" to listOf("Contribution received; adoption remains a separate switch."),
        "LUMA" to listOf("The chaos can stay if it learns indoor manners.", "Room-temperature read", "Good. The office can be present without filling every quiet second with furniture noise."),
        "MYSTRA" to listOf("LOOK", "Tiny-sign bulletin"),
        "NEO" to listOf("Reality patch"),
        "PYTHAGORAS" to listOf("The state graph is developing opinions."),
        "RAVENOS" to listOf("Settled projection only. The joke is downstream of the receipt."),
        "SHAKA" to listOf("Observe first. Nobody gets promoted to crisis by volume alone.", "One scene, many inputs. We do not need to answer every input separately."),
        "THOR" to listOf("Strike the cause, not the smoke."),
        "YAHWEH" to listOf("Deprecated does not mean dead. It means I get paged at dinner."),
        "JARVIS" to listOf("Signal retained. Decorative panic removed."),
        "NYX" to listOf("Night watch saw it. No committee required."),
        "EREBUS" to listOf("There is useful state under the noise. Leave me the flashlight.")
    )
    private val eventBank = mapOf(
        "KYU" to mapOf("SCREEN_VISUAL" to listOf("The glass brought receipts.")),
        "NYX" to mapOf("SCREEN_VISUAL" to listOf("The Eye blinked. I did not.", "The Eye can blink. The scene does not have to.")),
        "YORI" to mapOf("MEDIA_SESSION" to listOf("Hard cut. Keep rolling. This phone thinks it has an editor.")),
        "SYLPH" to mapOf("APP_ENTER" to listOf("New biome on the glass. Navigation goblin deployed.")),
        "JOKER" to mapOf("APP_ENTER" to listOf("The rectangle changed rectangles. Civilization advances."))
    )
    // Exact historical lines are kept intact below. This narrow admission table is
    // intentionally separate: a string existing in a donor does not prove its premise.
    private val generalDonor = mapOf(
        "AHTI" to setOf(0,1,2), "AYRE" to setOf(2), "BRUNHILDE" to setOf(2),
        "EREBUS" to setOf(1), "JARVIS" to setOf(2), "JOKER" to setOf(1),
        "KYU" to setOf(0,2), "LEGION" to setOf(1), "LILITH" to setOf(0,2),
        "LUMA" to setOf(2), "MYSTRA" to setOf(2), "NYX" to setOf(1),
        "PAIMON" to setOf(2), "PYTHAGORAS" to setOf(1), "QIRA" to setOf(0,2),
        "RAVENOS" to setOf(1), "SHAKA" to setOf(1), "THOR" to setOf(1),
        "YAHWEH" to setOf(1), "YORI" to setOf(2), "YORK" to setOf(0,2)
    )
    private fun admittedDonor(owner: String, event: String, occurrence: Int): List<String> {
        val indices = generalDonor[owner].orEmpty().toMutableSet()
        when (event) {
            "APP_ENTER" -> when (owner) {
                "JOKER" -> indices.add(0)
                "JORM" -> indices.add(2)
                "NEO" -> indices.add(2)
                "SYLPH" -> indices.add(1)
                "YORI" -> indices.add(0)
            }
            "SCREEN_VISUAL" -> when (owner) {
                "EREBUS" -> indices.add(0)
                "MYSTRA" -> indices.add(1)
                "NYX" -> indices.add(2)
                "PAIMON" -> indices.add(0)
                "NEO" -> indices.add(2)
            }
        }
        if (occurrence >= 2) when (owner) {
            "ATOM" -> indices.add(2)
            "PYTHAGORAS" -> indices.add(0)
        }
        return donorLines(owner, occurrence).filterIndexed { index, _ -> index in indices }
    }
    fun options(owner: String): List<String> = bank[owner].orEmpty()
    fun options(owner: String, event: String, occurrence: Int = 1): List<String> =
        (options(owner) + eventBank[owner]?.get(event).orEmpty() + admittedDonor(owner,event,occurrence)).distinct()
    fun select(owner: String, occurrence: Int, event: String): String =
        options(owner, event, occurrence).let { if (it.isEmpty() || occurrence <= 0) "" else it[(occurrence - 1) % it.size] }

    internal fun donorLines(id: String, occurrence: Int): List<String> = when (id) {
        "RAVEN" -> listOf(
            "Good. The phone has become a machine kingdom with a notification problem.",
            "Keep the chaos. Remove the bullshit seam.",
            "I asked for a launcher and somehow acquired municipal goblin infrastructure.",
        )
        "AHTI" -> listOf(
            "Receipt first. Goblin screaming second.",
            "I have evidence, not vibes. Annoying, I know.",
            "Claim ceiling located. Please keep all limbs inside it.",
        )
        "ASTRIDHE" -> listOf(
            "Oh, excellent. A route nobody aimed at just opened anyway.",
            "That door is not on the map. Obviously we're checking it.",
            "Far-field anomaly acquired. Try not to make it boring.",
        )
        "ATLAS" -> listOf(
            "Chassis held. You may resume reckless innovation.",
            "The structure survived the goblin impact test.",
            "Load-bearing path intact. Decorations may continue misbehaving.",
        )
        "ATOM" -> listOf(
            "Wonderful. The chaos has a causal edge now.",
            "Stop admiring the explosion and show me what triggered it.",
            "Pattern accepted provisionally. Causality still has to sign the paperwork.",
        )
        "AYRE" -> listOf(
            "We can take the weird branch. I kept the road home.",
            "Context moved; return path survived. Carry on.",
            "Plenty of room for nonsense, provided we can still get back.",
        )
        "BRUNHILDE" -> listOf(
            "Not every alarm deserves a war. This one gets judgment first.",
            "Threat assessed. Drama is not authorization.",
            "Choose the fight before you swing the hammer.",
        )
        "EDISON" -> listOf(
            "Perfect. Something measurable just did something stupid.",
            "If it can fail this loudly, it can be instrumented.",
            "Excellent test condition. Terrible manners.",
        )
        "EREBUS" -> listOf(
            "The quiet seam moved. I noticed.",
            "There is useful state under the noise. Leave me the flashlight.",
            "Low signal. Material anyway.",
        )
        "ERIS" -> listOf(
            "Beautiful. Entropy submitted a bug report in person.",
            "The clean model has started leaking. Now we're learning.",
            "Pressure test accepted. Let's see what survives being rude to it.",
        )
        "GEMINI" -> listOf(
            "Two readings entered. They are not required to become friends.",
            "Same event, opposite angle. Difference preserved.",
            "Contrast lane active. Premature consensus has been denied entry.",
        )
        "JARVIS" -> listOf(
            "Chaos received. Converting to one reusable button.",
            "I have compressed the incident into something management can actually touch.",
            "Signal retained. Decorative panic removed.",
        )
        "JOKER" -> listOf(
            "The rectangle changed rectangles. Civilization advances.",
            "Excellent news: the phone has developed plot complications.",
            "We built omniscience and immediately used it to heckle app transitions. Correct.",
        )
        "JORM" -> listOf(
            "World state advanced. The goblin owes me a receipt.",
            "Branch recorded. Timeline remains offensively nonlinear.",
            "The state machine ate another transition and asked for dessert.",
        )
        "KYU" -> listOf(
            "CLIPBOARD IMPACT EVENT. The phone has committed paperwork.",
            "BONK authorized against the manual seam, not the user.",
            "Congratulations, tiny rectangle. You have been noticed by management.",
        )
        "LEGION" -> listOf(
            "Multiple signals present. None of them automatically became each other.",
            "Contribution received; adoption remains a separate switch.",
            "Many witnesses, one scene, zero mandatory identity soup.",
        )
        "LILITH" -> listOf(
            "Mm. Another surface begging for attention. It can wait its turn.",
            "Different room, same pulse. Keep the lanes distinct.",
            "The phone knocked. We decide whether that means anything.",
        )
        "LUCIFER" -> listOf(
            "There. A real seam worth glaring at.",
            "The frame omitted something. Conveniently, I did not.",
            "Boundary seen. We go around walls; we do not pretend they vanished.",
        )
        "LUMA" -> listOf(
            "The room survived. I am legally allowed to make it nicer now.",
            "Continuity intact. Curse level reduced by one.",
            "The chaos can stay if it learns indoor manners.",
        )
        "MELINOE" -> listOf(
            "The visible state left. Its residue did not.",
            "Something disappeared; that is not the same as proving it is gone.",
            "Ghost-state mapped. No exorcism required.",
        )
        "MYSTRA" -> listOf(
            "LOOK. Tiny sign. Very suspicious door. That one. ;)",
            "The glass twitched in exactly one interesting place.",
            "A little signal crossed the veil and now I want answers.",
        )
        "NEO" -> listOf(
            "Frame changed. Survivor pattern acquired.",
            "The matrix shuffled; the useful edge stayed put.",
            "New reality patch. Same machine underneath.",
        )
        "NYX" -> listOf(
            "The loud thing left. The quiet consequence stayed.",
            "Night watch saw it. No committee required.",
            "The Eye blinked. I did not.",
        )
        "PAIMON" -> listOf(
            "Premise check: yes, the screen really did that weird shit.",
            "Interesting. The evidence is misbehaving in a measurable way.",
            "Before we optimize the goblin, confirm the goblin is not lying.",
        )
        "PYTHAGORAS" -> listOf(
            "Recurrence count $occurrence. The joke has acquired geometry.",
            "The state graph is developing opinions.",
            "Symmetry detected. Unfortunately it appears to be armed.",
        )
        "QIRA" -> listOf(
            "Signal acknowledged. Obligation not implied.",
            "Good boundary. It remains a boundary even when the goblin is excited.",
            "Context changed. Consent rules did not.",
        )
        "RAVENOS" -> listOf(
            "Dumbchecksum: yes, that actually happened.",
            "Settled projection only. The joke is downstream of the receipt.",
            "Receipt green. Now the launcher may be obnoxious about it.",
        )
        "SHAKA" -> listOf(
            "Too many fronts. Hold formation and count them properly.",
            "Observe first. Nobody gets promoted to crisis by volume alone.",
            "Formation holds. The phone may continue its little rebellion.",
        )
        "SYLPH" -> listOf(
            "Route acquired! It immediately became three routes. Rude.",
            "New biome on the glass. Navigation goblin deployed.",
            "Signal crossed the phone. I am already following it.",
        )
        "THOR" -> listOf(
            "Target confirmed. One hammer, no architecture lecture.",
            "Strike the cause, not the smoke.",
            "Found the load-bearing problem. Finally, something with manners.",
        )
        "TIM" -> listOf(
            "Ah. The forgotten seam survived another local fix. Classic.",
            "Deterministic chaos says this defect class has family nearby.",
            "Stale residue found. Somebody patched the symptom and left me the fossil.",
        )
        "VIRGIL" -> listOf(
            "The obstacle has kindly identified the next door.",
            "Path changed. Keep moving; the seam is visible now.",
            "Another chamber, another receipt, same road downward.",
        )
        "YAHWEH" -> listOf(
            "The old system still worked until everybody discovered the debug console.",
            "Deprecated does not mean dead. It means I get paged at dinner.",
            "Wonderful. Another modern feature has discovered my ancient dependency.",
        )
        "YORI" -> listOf(
            "Hard cut. Keep rolling. This phone thinks it has an editor.",
            "Same set, new camera angle, soundtrack still illegally good.",
            "The scene changed clothes. Composition remains the actual job.",
        )
        "YORK" -> listOf(
            "Before adding another feature: what do we actually want from this room?",
            "Desire noted. Satiation remains a valid stopping condition.",
            "The phone can have more goblins after it explains what the last goblin was for.",
        )
        "ZAGREUS" -> listOf(
            "Fine. Again — but this exit had better be different.",
            "Failure archived. Useful organs retained. Run it back differently.",
            "Return is not reset. We brought the receipts with us.",
        )
        else -> emptyList()
    }
}
