package com.iappyx.launcher.ravenos

/** Presentation only: admitted facts in, a character beat or silence out. */
internal object RavenSceneVoice {
    private fun choose(seed: Int, a: String, b: String): String = if (seed % 2 == 0) a else b

    // Topic recognition is not a claim about the user's intent, task outcome, or private text.
    fun topicLine(owner: String, topic: String): String? = when (topic) {
        "GOBLIN" -> when(owner) {
            "KYU" -> "GoblinVision vocabulary on the screen! The tiny office is apparently getting a review from inside its own office. ♡"
            "PAIMON" -> "The visible topic is GoblinVision. A machine commenting on discussion of the machine: delightful recursion."
            "ATOM" -> "Dad, the Eye picked up GoblinVision terms. The debugging window and its pocket witness are sharing a frame."
            "JOKER" -> "GoblinVision terms on screen. We've reached the episode where the sitcom reads its own script."
            "LILITH" -> "A little GoblinVision vocabulary on screen. The kingdom has become its own subject."
            "NYX" -> "GoblinVision terms. The ghost is reviewing the haunting. No meeting."
            "SYLPH" -> "GoblinVision words! The map appears to contain a little map of itself."
            "YORI" -> "GoblinVision on the title card. A film about the camera, perhaps. ✧"
            else -> null
        }
        "BUILD" -> when(owner) {
            "ATOM" -> "Dad, build vocabulary in the Eye! The compiler gets a cameo, not an invented success receipt."
            "KYU" -> "The Eye found build terms. Imaginary HR has scheduled the compiler for one cup of coffee. ♡"
            "THOR" -> "Build vocabulary! The workshop is making an appearance. Keep the actual result separate from the enthusiasm."
            "JOKER" -> "Build terms on screen. The compiler has entered the cast; applause awaits the actual exit code."
            "PAIMON" -> "Build vocabulary, not proof of a build. Even our little sitcom has an evidence budget."
            else -> null
        }
        "MUSIC" -> when(owner) {
            "SYLPH" -> "Music vocabulary on the screen! The little rectangle has put up a dance-floor sign."
            "YORI" -> "Album or track vocabulary on screen. A potential soundtrack scene, not a listening report. ✧"
            "KYU" -> "Music terms in the Eye. I propose a dance break for the fictional paperwork department. ♡"
            "NYX" -> "Music terms. Excellent. Leave the actual playback alone."
            "JOKER" -> "Music vocabulary! The title-card department is auditioning for a soundtrack."
            else -> null
        }
        "DIALOGUE" -> when(owner) {
            "KYU" -> "Commentary vocabulary on the screen. THE WRITERS' ROOM IS IN THE WRITERS' ROOM. ♡"
            "PAIMON" -> "Dialogue terms in a dialogue surface. The joke has become pleasantly self-referential."
            "JOKER" -> "Dialogue vocabulary! Somewhere an imaginary script editor just demanded a rewrite of this very line."
            "LILITH" -> "Dialogue terms on screen. Give the characters a reason to speak, then let the stage breathe."
            "ATOM" -> "Dad, the Eye picked up commentary vocabulary. That's a subject cue, not a successful test result."
            else -> null
        }
        else -> null
    }

    // A movable office. Only a posted setup or escalation earns the next beat.
    private val office = mapOf(
        "ATOM" to listOf("Dad, I put wheels on the office. One small oversight. Brakes.",
            "Dad, the office rolls beautifully. The brakes are on my desk. In a bag.",
            "Dad, brake test complete. The office stopped. The coffee kept going."),
        "KYU" to listOf("WHO put wheels on my office?! My desk just overtook me. ♡",
            "The office has wheels and no brakes. HR is filing this complaint at a brisk jog.",
            "I stopped the office with my clipboard. It finally counts as protective equipment. ♡"),
        "EDISON" to listOf("I fitted wheels to the office. Now, where did I put the brake pedal?",
            "Found the brake pedal. Lovely piece of work. Shame the office has a head start.",
            "The brakes work. Next invention, a seat belt for the coffee."),
        "PAIMON" to listOf("If the office has wheels, Raven, who exactly is commuting?",
            "The office is rolling away. For once, I can let a meeting pass me by.",
            "The office has stopped. I miss the brief moment when work was behind us."),
        "NYX" to listOf("Wheels on the office. Fine. Leave the couch out of this.",
            "The office just rolled past the couch. Best meeting I've ever missed.",
            "Office parked. Couch intact. Someone slid the minutes under my snacks."),
        "YORI" to listOf("Little wheels under the office. I can hear one squeaking in harmony. ✧",
            "Three wheels in time and one doing a solo. I like that one. ✧",
            "The office went quiet. I'm still humming the squeaky wheel's part. ✧"),
        "LUMA" to listOf("The little office has wheels! I'll put a nightlight on the front. ♡",
            "Two headlights now. One for the office and one for the ghost chasing it.",
            "Parked safely. The ghost is still waving us in. ♡"),
        "JOKER" to listOf("I gave the haunted office wheels. The exorcist charges by the mile.",
            "The office is gaining speed. The ghost has requested a less haunted driver.",
            "The office stopped at a red light. The ghost went through it. Obviously."),
        "SYLPH" to listOf("Wheels on the office! Somebody count us in!",
            "The filing cabinet is rattling in perfect time. Give it eight bars!",
            "Office parked, drawers closed. One paper clip is still dancing."),
        "LILITH" to listOf("I requested a mobile throne. They put wheels on the entire office.",
            "The office rolls on. I have promoted the only goblin who can steer.",
            "We have arrived. Whoever parked my throne facing the wall may explain."),
        "QIRA" to listOf("Office on wheels. My estimate for the turning radius is optimistic.",
            "The rolling office has cleared the corner. The ficus has filed a dissent.",
            "The office is parked. I'm revising the estimate by exactly one ficus.")
    )
    fun officeLine(owner: String, app: String, stage: Int): String? =
        if (app.isBlank()) null else office[owner]?.getOrNull(stage)?.let { "$app. $it" }

    fun postedStage(owner: String, spoken: String): Int =
        office[owner]?.indexOfFirst { spoken.endsWith(". $it") } ?: -1

    fun line(owner: String, event: String, app: String?, title: String?, motion: Int?, occurrence: Int): String? {
        if (occurrence <= 0) return null
        val track = title?.takeIf { it.isNotBlank() && it.length <= 72 && it.none { c -> c.isISOControl() || c == '|' || Character.getType(c) == Character.FORMAT.toInt() } }
        val destination = if (event == "HOME_ENTER") "Home" else app
        if (event in setOf("APP_ENTER", "HOME_ENTER") && destination != null && track != null) {
            val t = "“$track”"
            return when (owner) {
                "KYU" -> choose(occurrence, "$destination gets a new scene; $t gets permanent soundtrack duty. HR approves! ♡", "$t is still on the player. $destination is apparently just the next set on our tour. ♡")
                "PAIMON" -> choose(occurrence, "$destination changed the scenery, not the player's choice of $t. Interesting continuity.", "The player still reports $t; $destination is just a new frame around the same soundtrack.")
                "ATOM" -> "Dad! $destination is a new foreground; the player still reports $t. At least the soundtrack has continuity."
                "YORI" -> "Cut to $destination, with $t still on the player. Let the little cinema roll. ✧"
                "SYLPH" -> "New stop: $destination! $t is still on the player. Our tour has a theme song!"
                "NYX" -> "$destination. Same reported track: $t. Carry on. No meeting."
                "LILITH" -> "Mm. $destination takes the stage, but the player refuses to relinquish $t. A consistent aesthetic, at least."
                "JOKER" -> "$destination enters the cast. The player still has $t. Someone give the soundtrack top billing!"
                "LUMA" -> "A little change of scenery at $destination, with $t still on the player. Keep the thread. ♡"
                "QIRA" -> "$destination changed; the player still reports $t. Two threads, neither demands another task."
                else -> null
            }
        }
        if (event == "MEDIA_SESSION" && track != null) {
            val t = "“$track”"
            // Exact title wordplay, never a claim to hear the recording or know its lyrics.
            val named = when (track.lowercase(java.util.Locale.ROOT)) {
                "come into focus" -> when(owner) {
                    "KYU" -> "$t? The player has issued a direct order to the imaginary HR department. ♡"
                    "ATOM" -> "$t is on the player. Dad, even the title is requesting fewer open engineering branches."
                    "PAIMON" -> "$t. An excellent title for a phone with seventeen competing subplots."
                    "JOKER" -> "$t! Camera department, this is your moment."
                    else -> null
                }
                "everything has a color" -> when(owner) {
                    "KYU" -> "$t. The pink department would like to submit Exhibit A. ♡"
                    "LILITH" -> "$t. Violet and gold have already filed their artistic objections."
                    "SYLPH" -> "$t! The soundtrack title just opened an imaginary paint shop."
                    else -> null
                }
                "the wrong tomorrow" -> when(owner) {
                    "SHAKA" -> "$t. Tomorrow is not authorized to submit today's paperwork."
                    "PAIMON" -> "$t. Finally, a title that questions the schedule itself."
                    "JOKER" -> "$t. Even the calendar has a plot twist now."
                    else -> null
                }
                "is there anybody in my head?" -> when(owner) {
                    "LUMA" -> "$t? In the phone sitcom, at least, that's quite the cast list. ♡"
                    "JOKER" -> "$t? The fictional casting director would like a word."
                    else -> null
                }
                "between the seconds" -> when(owner) {
                    "AYRE" -> "$t. A fitting title for a tiny companion that doesn't need to fill every moment."
                    "NYX" -> "$t. Good place for a little quiet."
                    else -> null
                }
                "somewhere, someone" -> when(owner) {
                    "SYLPH" -> "$t! That's a title with two map pins and no directions."
                    "YORI" -> "$t. A title card with room for the imagination. ✧"
                    else -> null
                }
                "inside the tv" -> when(owner) {
                    "YORI" -> "$t. A screen inside a screen, with a tiny cinema crew. ✧"
                    "JOKER" -> "$t! The rectangle is now legally a setting in its own sitcom. Fictionally, anyway."
                    else -> null
                }
                else -> null
            }
            if (named != null) return named
            return when (owner) {
                "KYU" -> "The player picked $t! A soundtrack change is a perfectly valid reason to postpone imaginary paperwork. ♡"
                "PAIMON" -> "The player picked $t. A new title card for this absurd little rectangle."
                "ATOM" -> "Dad, $t is on the player. The soundtrack department has supplied a much nicer signal than another debug log."
                "YORI" -> "Cue $t. Let the player set the atmosphere for a while. ✧"
                "SYLPH" -> "The player chose $t! New musical territory on the map!"
                "NYX" -> "Player says $t. I'll leave the music to its business."
                "LILITH" -> "$t on the player, darling. Let that have the stage instead of another interruption."
                "JOKER" -> "The player cues $t. Our little phone sitcom has apparently hired a music supervisor."
                "LUMA" -> "The player has $t now. A fresh bit of atmosphere for the day. ♡"
                "QIRA" -> "$t on the player. An observation worth leaving room for."
                "AYRE" -> "$t on the player. A little room between the machinery and the next task."
                "SHAKA" -> "$t on the player. Not everything needs a response plan."
                "THOR" -> "$t! The imaginary workshop has acquired a soundtrack. No second workshop required."
                "EDISON" -> "$t on the player. Even the bench needs a change of pace."
                "PYTHAGORAS" -> "$t. One named constant in an otherwise very mobile little office."
                "ERIS" -> "$t. The phone's imaginary plot generator is taking notes."
                "MYSTRA" -> "$t. A title card for a moment that needn't become a task."
                "YUKI" -> "$t on the player. Let the little scene settle. ♡"
                else -> null
            }
        }
        if (event == "SCREEN_VISUAL" && motion != null && motion in 45..100) {
            return when (owner) {
                "KYU" -> "The Eye caught a $motion% visual shift. Who put the entire rectangle on the dance floor?! ♡"
                "PAIMON" -> "$motion% sampled motion. The pixels changed their argument; the cause remains a separate question."
                "ATOM" -> "Dad! The Eye measured $motion% motion. Quite a scene cut, but pixels alone can't tell us why."
                "YORI" -> "The Eye caught a $motion% visual shift. Quite the edit; hold that imaginary camera. ✧"
                "SYLPH" -> "$motion% motion in the Eye's sample! The pixels have choreography now."
                "NYX" -> "$motion% sampled motion. The rectangle is considerably less still than I am."
                "LILITH" -> "$motion% sampled motion. The stage crew has rearranged the set again, apparently."
                "JOKER" -> "$motion% motion in the sample. Our rectangle just auditioned for an action sequence."
                "LUMA" -> "A $motion% visual shift in the Eye sample. A new scene can settle before we speak again."
                "QIRA" -> "$motion% sampled motion. The Eye noticed a change; it needn't claim a reason."
                else -> null
            }
        }
        if (event == "APP_ENTER" && destination != null) {
            return when (owner) {
                "KYU" -> choose(occurrence, "$destination gets the next scene. The tiny HR department has relocated its imaginary desk. ♡", "$destination takes the foreground. Apparently my office comes with every rectangle. ♡")
                "PAIMON" -> "$destination takes the foreground. A change of scenery isn't necessarily a change of subject."
                "ATOM" -> "Dad, $destination takes the foreground. Our little office has a rather mobile address."
                "EDISON" -> choose(occurrence, "$destination. Hold my pencil. I want to see how they got a whole room in here.", "$destination. Somewhere in this phone is a very overworked stagehand.")
                "YORI" -> "Cut to $destination. The imaginary camera crew travels light. ✧"
                "SYLPH" -> "$destination takes foreground! Another pin on the pocket-sized map."
                "NYX" -> "$destination. Another room with no reason to hold a meeting."
                "LILITH" -> "$destination gets the stage. The kingdom's theatre has rather many sets."
                "JOKER" -> "$destination joins today's cast. The rectangle is getting ambitious with its casting budget."
                "LUMA" -> "$destination takes the foreground. Little office, many rooms. ♡"
                "QIRA" -> "$destination has foreground; our imaginary office can change rooms without changing the rules."
                else -> null
            }
        }
        if (event == "SYSTEM_DECK_OPENED") return deck(owner, 0, false)
        return null
    }

    // Counts describe posted beats, never button presses, user intent, or perceived dialogue.
    fun deck(owner: String, posted: Int, atomSetup: Boolean): String? {
        if (posted < 0) return null
        fun cycle(first: String, second: String, third: String) = when (posted % 3) {
            0 -> first
            1 -> second
            else -> third
        }
        return when (owner) {
            "ATOM" -> cycle("Dad, the System Deck is our machine's instrument panel. Tiny levers, potentially useful consequences.",
                "Dad, I found a design flaw in my tiny-lever theory. Your thumb is the size of a forklift.",
                "Dad, revised spec for the System Deck. Same tiny levers. One very large Undo.")
            "EDISON" -> cycle(if (atomSetup) "Atom calls them tiny levers. I call them a perfectly good reason to number the wires."
                else "System Deck. Give me a pencil. I'm marking where the knobs were.",
                "I should have used ink. The System Deck has a slider for practically everything.",
                "My contribution to the System Deck is a little arrow labeled ‘roughly where it was.’")
            "KYU" -> cycle(if (atomSetup) "TINY LEVERS?! Atom, those are full-sized working conditions for a goblin. ♡"
                else "System Deck! I need a little velvet rope around the settings that affect my height. ♡",
                "I want one slider on the System Deck that goes from professional to PINK.",
                "HR has reconsidered. Pink is a professional setting. ♡")
            "THOR" -> cycle("The instrument panel! Resist the urge to install a second instrument panel.",
                "One hammer. An entire System Deck of tiny targets. I shall exercise restraint.",
                "I volunteer to operate the System Deck with the soft end of the hammer.")
            "PAIMON" -> cycle("The System Deck raises a question. Who decided which settings you get to decide?",
                "A setting for the settings would answer my question and create a much worse one.",
                "I withdraw the question. I can already picture the submenu.")
            "NYX" -> cycle("System Deck. Wake me when the couch has a dimmer.",
                "I want a brightness slider for meetings.", "All the way left. Thank you.")
            "JOKER" -> cycle("The System Deck is where the haunted phone goes to adjust its own haunting.",
                "Somewhere in this control room a ghost is labeling a switch ‘probably fine.’",
                "The switch is innocent. I have questions about the ghost.")
            "YORI" -> cycle("The System Deck looks like a little mixing desk. I want a channel for the rain. ✧",
                "Rain up a touch. Coffee close to the microphone. That's my mix.",
                "Leave the last channel open for the sound of somebody coming home. ✧")
            else -> null
        }
    }
}
