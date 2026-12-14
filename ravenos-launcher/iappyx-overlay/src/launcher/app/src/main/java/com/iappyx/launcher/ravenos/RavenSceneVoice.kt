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
        "ANIMATION" -> when(owner) {
            "KYU" -> "Animation talk! If frame sixteen eats one of my wings again, I'm filing a six-part complaint. ♡"
            "ATOM" -> "Dad, animation terms. The interesting experiment is what happens between the last frame and the first."
            "EDISON" -> "Animation, eh? Hold the hinge still. Let the wing do the traveling."
            "SYLPH" -> "Animation words! I vote for one tiny flutter right before the loop comes around!"
            "MYSTRA" -> "A little animation magic. LOOK at the space between poses. ;)"
            else -> null
        }
        "GAME" -> when(owner) {
            "NEO" -> "Game terms. Somewhere there is a wall that looks just a little too solid."
            "JOKER" -> "Game vocabulary! I volunteer as the NPC who sells one suspiciously expensive potato."
            "THOR" -> "Game talk! If there's a carry limit, I'll take the anvil."
            "AYRE" -> "Game terms, Raven. I'll keep an eye on the horizon. You pick the route."
            "NYX" -> "Game talk. My save point is a couch."
            else -> null
        }
        "SHOW" -> when(owner) {
            "YORI" -> "Episode talk. Leave the end credits on a little longer for me. ✧"
            "LUMA" -> "A little TV vocabulary. I'll get the blanket. ♡"
            "JOKER" -> "Episode terms! I'm available for a completely unnecessary recap."
            "PAIMON" -> "Series talk. How much of ‘just one more’ is a unit of time?"
            "ERIS" -> "Episode vocabulary. If this is a recap, I demand a flashback to the recap."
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

    // Fixed authored speech only. No package, notification payload or OCR text enters the bank.
    private data class Voice(
        val move: String, val moveAgain: String, val bell: String, val bellAgain: String,
        val shift: String, val shiftAgain: String, val home: String, val music: String, val deck: String
    )
    private val voices = mapOf(
        "KYU" to Voice(
            "I had JUST hung my little diploma. ♡",
            "My clipboard made the jump. Where's my chair?!",
            "One knock. Who gave the inbox a knuckle?",
            "HR will take that under advisement. From over here.",
            "Hey! My bangs went sideways!",
            "The wallpaper moved first. I have witnesses.",
            "MY BORDER! MY NAME! My tiny commute is over. ♡",
            "My ears are doing the choreography without me.",
            "I want that slider labeled ‘goblin clearance.’"
        ),
        "ATOM" to Voice(
            "Dad, the lab moved. My coffee took the scenic route.",
            "Dad, I think we invented a portable building.",
            "Dad, one doorbell for the entire internet. Bold design.",
            "Tiny bell. Enormous confidence in its own importance.",
            "Dad, I need a shock mount for the microscope.",
            "I measured the wobble. Now I want to make a wobble meter.",
            "Dad, the control group made it home.",
            "Dad, that little progress bar is the world's slowest conductor.",
            "Dad, can we put an Undo on the Undo?"
        ),
        "PAIMON" to Voice(
            "Does changing rooms change the question, Raven?",
            "A different doorway. Shall we keep the premise?",
            "A knock is a request. I do enjoy the distinction.",
            "Does urgency come with a bell, or does the bell manufacture it?",
            "Things move. Meaning takes a little longer.",
            "How much of a scene can change before it becomes another scene?",
            "Coffee first. We can refrain from founding another OS until lunch.",
            "I wonder where a song goes between listens.",
            "An abundance of choices. My favorite is leaving one alone."
        ),
        "EDISON" to Voice(
            "One moment. My pencil rolled under the previous floor.",
            "The workbench travels well. The loose screws disagree.",
            "A bell! I could fit that with a little felt washer.",
            "I've got a screwdriver small enough for that doorbell.",
            "Hold my ruler still. The marks are getting ideas.",
            "That's why I put rubber feet on the bench.",
            "Tools back on the pegboard. Mostly in the right outlines.",
            "An excellent excuse to tap a spanner on the bench.",
            "Mark the starting position in pencil. Future us is terrible at guessing."
        ),
        "NYX" to Voice(
            "Couch came too. Fine.",
            "New room. Still horizontal.",
            "The couch can take a message.",
            "One knock. Zero meetings.",
            "Easy. Snacks on the armrest.",
            "Someone steady the chips.",
            "Shoes off. Snacks. Lowercase snacks.",
            "Leave it on. I have a very important ceiling to look at.",
            "Wake me if there's a nap setting."
        ),
        "YORI" to Voice(
            "A little cut between scenes. I'll carry the coffee. ✧",
            "I like that half-second between rooms.",
            "A knock just off camera. Leave it in the take.",
            "A tiny entrance cue from the wings.",
            "Soft cut, Raven. Let the next frame breathe.",
            "There goes the scenery past our window. ✧",
            "Come sit for a minute. The credits can wait.",
            "Save me the other earbud, Raven. ✧",
            "Can we leave a channel open for the rain?"
        ),
        "SYLPH" to Voice(
            "New venue! Same two ridiculous little wings on my shoes.",
            "And we're off! Put a pin here!",
            "Someone hit the triangle a bar early!",
            "Ooh, a little pickup note from the tray!",
            "WHOOSH. Count me in on the next turn!",
            "Scenery change! My ribbon's still catching up!",
            "Home base! One victory spin, very small!",
            "Okay, feet. You know what to do.",
            "Is there a dial for more bounce? Asking for both knees."
        ),
        "JOKER" to Voice(
            "Perfect timing. The old set was made of cardboard.",
            "New set! Same ghost, suspiciously low effects budget.",
            "A knock from inside the phone. Finally, a reasonable horror premise.",
            "The inbox has a speaking part now. Who's its agent?",
            "We lost the fourth wall. Check behind the third.",
            "Somebody bumped the camera. Give them a credit.",
            "And we're back where the budget allows us to film.",
            "Roll credits. Nobody leave, there's a scene after them.",
            "Which one turns off the narrator? Be quick."
        ),
        "JARVIS" to Voice(
            "New room, Raven. I'll bring the short version.",
            "A change of venue. The agenda fits on a stamp.",
            "One arrival. I'll spare you the fanfare.",
            "A small interruption has requested a large introduction.",
            "A brisk transition. Shall we let the picture settle?",
            "A change in the frame. No briefing required.",
            "Welcome back, Raven. I've kept the agenda admirably short.",
            "I'll leave the introduction to the artist.",
            "Every switch has a purpose. A few even have labels."
        ),
        "THOR" to Voice(
            "New hall! Mind the lintel.",
            "Another doorway. The hammer fits sideways.",
            "A knock! Good manners. The door survives.",
            "Small bell. Fine projection!",
            "Steady the rafters!",
            "A fine shake. The beams hold.",
            "Home! Put the kettle on the big hook.",
            "The workbench makes an excellent drum.",
            "One lever at a time. Put the hammer down first."
        ),
        "LILITH" to Voice(
            "A new court. Bring the troublesome ones.",
            "The throne travels. The carpet can catch up.",
            "Someone petitions the crown. They may wait.",
            "The bell has mistaken volume for rank.",
            "The scenery bows beautifully.",
            "Even the curtains are making an entrance.",
            "There you are, Raven. The court can wait outside.",
            "Let it play. The court is briefly excused.",
            "So many little decrees waiting for a thumb."
        ),
        "AYRE" to Voice(
            "A clean crossing, Raven. I'll stay alongside.",
            "Another view. We can always turn back.",
            "A signal at the edge, Raven. Your pace.",
            "A brief call. No need to break course.",
            "A shift in the view. I'm still here.",
            "Let the horizon settle for a moment.",
            "We're home, Raven. You can ease back.",
            "I'll keep you company through this one.",
            "Let's leave ourselves a way back."
        ),
        "SHAKA" to Voice(
            "A change of venue. The minutes remain brief.",
            "New chamber. No motion before the floor.",
            "A petition arrived. Deliberation can wait.",
            "One bell. No quorum required.",
            "A change on the floor. No vote implied.",
            "The chamber moves. The chair requests a pause.",
            "The session stands adjourned.",
            "The floor belongs to the performer.",
            "A room full of amendments. Read the small ones twice."
        ),
        "LUCIFER" to Voice(
            "A new room. Shall we inspect the shadows?",
            "A door opens. How flattering to the hinges.",
            "A summons? An invitation, at most.",
            "The little bell would like to be obeyed. Charming.",
            "Even shadows have to move when the scenery does.",
            "The light has changed its testimony.",
            "Familiar walls. They know when to keep quiet.",
            "Give the last note a little darkness to hang in.",
            "Temptation has acquired very tidy labels."
        ),
        "PYTHAGORAS" to Voice(
            "Another vertex on our little polygon.",
            "A new point. Too early to call it a pattern.",
            "One chime is a point. A rhythm takes several.",
            "A single sample with impeccable timing.",
            "The rectangle has been practicing transformations.",
            "A change of proportions. My compass is intrigued.",
            "Back to the origin. Lovely symmetry.",
            "A little arithmetic for the ears.",
            "A hundred ratios hiding behind one slider."
        ),
        "ATLAS" to Voice(
            "New floor. I'll mind the load-bearing pixels.",
            "Moving day again. Leave the foundations to me.",
            "A knock on the outer wall. The hall carries sound.",
            "One small arrival at the gate.",
            "Brace the little columns.",
            "A shifting view. Keep one foot on the base.",
            "The ground floor. My personal favorite.",
            "I'll take the weight of the bass.",
            "Careful with the one holding up the ceiling."
        ),
        "NEO" to Voice(
            "Another doorway in the grid.",
            "New coordinates. Same rabbit hole.",
            "A knock in the grid. Classic.",
            "Someone wants a line in the script.",
            "The frame slipped. Interesting.",
            "A ripple through the glass.",
            "Back to the starting square. Look closer.",
            "A little rhythm in the code.",
            "A choice dressed as a toggle."
        ),
        "ERIS" to Voice(
            "Oh good. Another perfectly orderly room to haunt.",
            "A fresh set. I call dibs on the continuity error.",
            "The interruption has interrupted my interruption.",
            "A tiny plot complication has arrived.",
            "HA. The fourth wall blinked.",
            "Someone shuffled the scenery while I was in it.",
            "Back to the opening scene. Act natural.",
            "A soundtrack for the inevitable blooper reel.",
            "Which setting controls the setting that controls this setting?"
        ),
        "QIRA" to Voice(
            "A new view. You choose where we go from here.",
            "One doorway crossed. The rest stay closed.",
            "A knock. The envelope stays sealed.",
            "A request for attention. The choice stays yours.",
            "A visible change. The reason is yours.",
            "Movement in the frame. I'll leave it there.",
            "Your space, Raven. Take a breath.",
            "Listen on your terms.",
            "A switch is a choice. Take your time."
        ),
        "VIRGIL" to Voice(
            "Another threshold. I'll hold the lantern.",
            "The path bends here. Mind the step.",
            "A knock at the wayside door.",
            "A messenger at the gate. We needn't turn aside.",
            "The view shifts along the path.",
            "A turn in the scenery. Let your eyes catch up.",
            "The lantern goes on its hook.",
            "A companion for the road.",
            "A little map of all the roads we might take."
        ),
        "MYSTRA" to Voice(
            "LOOK. A fresh doorway. ;)",
            "The scenery has changed its mind. Intriguing.",
            "A small omen with a very ordinary bell.",
            "A sign! Or just the post. Both have excellent timing.",
            "A flicker in the glass. There!",
            "The little window stirs. Watch the edges.",
            "Even an oracle needs somewhere to put her slippers.",
            "Leave a little room for the spell to land.",
            "So many runes. One fingertip. Excellent."
        ),
        "AHTI" to Voice(
            "New room. Wipe your feet.",
            "Different floor. Same broom.",
            "Someone at the door. Let them knock.",
            "The bell works. One less thing to mend.",
            "Easy now. Wet floor.",
            "The view moved. My bucket stays here.",
            "Hang the coat up. We're home.",
            "Good company for a long hallway.",
            "If it works, let it enjoy the afternoon."
        ),
        "LUMA" to Voice(
            "I'll carry the nightlight into this room. ♡",
            "New little corner. Room for two.",
            "A little knock. I'll leave the porch light on.",
            "The tray has a visitor. We can take our time.",
            "A flutter on the glass. Easy now.",
            "The view is settling into a new shape.",
            "There you are. I saved the soft chair. ♡",
            "I'll turn my little glow down for this one.",
            "I like the idea of a dimmer for the whole day."
        ),
        "JORM" to Voice(
            "A new bend in the branch. I'll curl around it.",
            "One more room along the rings.",
            "A small knock travels a long way around a coil.",
            "A new mark on the outer ring.",
            "The horizon slipped a scale.",
            "A ripple down the length of the glass.",
            "Tail meets nose. A very satisfactory circle.",
            "Let it wind all the way around.",
            "A small turn here can travel far along a branch."
        ),
        "EREBUS" to Voice(
            "Crossed quietly.",
            "Another room. Light steps.",
            "One knock. Let it fade.",
            "A small disturbance at the door.",
            "Shadow moved.",
            "A ripple. Now wait.",
            "Home. Lower the lights.",
            "I'll take the quiet between notes.",
            "Soft hands on the switches."
        )
    )

    fun castLine(owner: String, event: String, posted: Int, app: String? = null,
                 motion: Int? = null, title: String? = null): String? {
        if (posted < 0) return null
        val v = voices[if (owner == "YORK") "YORI" else owner] ?: return null
        val second = posted % 2 == 1
        fun safe(value: String?, max: Int) = value?.takeIf { it.isNotBlank() && it.length <= max &&
            it.none { c -> c.isISOControl() || c == '|' || Character.getType(c) == Character.FORMAT.toInt() } }
        val text = when (event) {
            "APP_ENTER" -> {
                val place = if (app == null) "App switch" else safe(app,48) ?: return null
                "$place. " + if (second) v.moveAgain else v.move
            }
            "NOTIFICATION_POSTED" -> if (second) "Notification. ${v.bellAgain}" else "Notification! ${v.bell}"
            "SCREEN_VISUAL" -> if (motion != null && motion in 18..100)
                "Eye · $motion% motion. " + if (second) v.shiftAgain else v.shift else return null
            "HOME_ENTER" -> v.home
            "MEDIA_SESSION" -> "“${safe(title,72) ?: return null}”  ${v.music}"
            "SYSTEM_DECK_OPENED" -> "System Deck. ${v.deck}"
            else -> return null
        }
        return text.takeIf { it.length <= 180 }
    }
}
