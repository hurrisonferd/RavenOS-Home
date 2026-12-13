package com.iappyx.launcher.ravenos

/** Historical phone-mode composition; factual admission and posting remain with Goblin Brain. */
internal object RavenSitcomDialogueOS {
    const val MAX_DIALOGUE = 340
    data class Beat(val text: String, val secondaryOwner: String? = null, val secondary: String = "",
        val gene: String = "", val receiver: String = "")
    data class Display(val primary: String, val secondaryOwner: String? = null, val secondary: String = "")

    // Dialogue Loot adaptation: an admitted owner stinger is the receiver; an optional
    // fictional, owner-specific scene coda is the second slot. No raw context enters
    // selection, and the current admission and posting owners remain unchanged.
    private fun codas(owner: String, event: String): List<String> {
        val scene = when(event) {
            "APP_ENTER" -> "scene cut"
            "HOME_ENTER" -> "homecoming"
            "MEDIA_SESSION" -> "soundtrack"
            "SCREEN_VISUAL" -> "pixel choreography"
            else -> return emptyList()
        }
        return when(owner) {
            "KYU" -> listOf("Clipboard department presents: $scene. ♡", "The $scene has been assigned an imaginary HR form.")
            "PAIMON" -> listOf("File the $scene under observation, not prophecy.", "A $scene is not a causal proof.")
            "ATOM" -> listOf("Dad, keep the $scene and the explanation separate.", "One $scene, one evidence boundary.")
            "YORI" -> listOf("Let the $scene carry the little cinema. ✧", "The $scene gets its own imaginary title card.")
            "SYLPH" -> listOf("Next imaginary map marker: $scene!", "The $scene can have a little flag.")
            "NYX" -> listOf("A $scene, then quiet.", "No meeting required for the $scene.")
            "LUMA" -> listOf("A little room for the $scene.", "Let the $scene breathe.")
            "QIRA" -> listOf("The $scene grants no extra authority.", "Context for the $scene, not an obligation.")
            "JOKER" -> listOf("The fictional credits list one $scene.", "The $scene has requested a comedy budget of zero.")
            "LILITH" -> listOf("Mm. Let the $scene have its moment.", "The $scene can wait for attention.")
            else -> emptyList()
        }
    }

    // V15 owner pacing is applied to optional codas only, not factual text.
    private fun codaBudget(owner: String): Int = when(owner) {
        "NYX" -> 45
        "ATOM","QIRA","PAIMON" -> 85
        "YORI","LUMA" -> 100
        "KYU","SYLPH","JOKER" -> 125
        else -> 100
    }
    internal fun lootOptions(owner: String, event: String, truth: String, occurrence: Int): List<String> =
        lootGenes(owner,event,truth,occurrence).map { it.second }

    private fun lootGenes(owner: String, event: String, truth: String, occurrence: Int): List<Pair<String,String>> {
        if (occurrence <= 0 || truth.isBlank() || event !in setOf("APP_ENTER","HOME_ENTER","MEDIA_SESSION","SCREEN_VISUAL")) return emptyList()
        val receivers = RavenMayhemDialogueBank.options(owner,event,occurrence).distinct().filter(String::isNotBlank).take(12)
        val tags = listOf("") + codas(owner,event).filter { it.length <= codaBudget(owner) }
        return tags.flatMap { tag -> receivers.map { receiver ->
            receiver to listOf(receiver,tag).filter(String::isNotBlank).distinct().joinToString(" ")
        } }.distinctBy { it.second }.filter { !truth.contains(it.second) && truth.length + 2 + it.second.length <= MAX_DIALOGUE }
    }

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
        val loot = lootGenes(owner,event,truth,occurrence)
        val chosen = RavenSitcomDirectorOS.chooseGene(owner,event,occurrence,loot)
        val stinger = chosen?.second.orEmpty()
        val receiver = chosen?.first.orEmpty()
        val base = if (stinger.isBlank()) truth else "$truth  $stinger"
        val callback = if (stinger.isNotBlank()) RavenSitcomDirectorOS.callback(owner,event) else ""
        val primary = if (callback.isNotBlank() && base.length + 2 + callback.length <= MAX_DIALOGUE)
            "$base  $callback" else base
        val direction = RavenSitcomDirectorOS.direct(owner,occurrence,pinned,eligibleOwners)
            ?: return Beat(primary,gene=stinger,receiver=receiver)
        val line = pairLine(owner,direction.secondary,direction.nextPostedCount)
        val aside = "↳ ${direction.secondary}: $line"
        if (primary.length + 2 + aside.length > MAX_DIALOGUE) return Beat(primary,gene=stinger,receiver=receiver)
        return Beat("$primary  $aside", direction.secondary, line, stinger, receiver)
    }
    /** Dynamic scene dialogue already has a punchline. Only a relevant reply or a posted-event
     * motif may embellish it; never feed the actual subject/title to the historical gene ledger. */
    fun composeScene(owner: String,event: String,truth: String,allowed: Boolean,trusted: Boolean,
        quiet: Boolean,boundary: Boolean,protectedScene: Boolean,pinned: Boolean,
        eligibleOwners: Set<String>): Beat {
        if (!allowed || truth.isBlank()) return Beat("")
        if (!trusted || quiet || boundary || protectedScene ||
            event !in setOf("APP_ENTER","HOME_ENTER","MEDIA_SESSION","SCREEN_VISUAL")) return Beat(truth)
        if (!RavenSitcomDirectorOS.sceneComedyAllowed(owner,event)) return Beat(truth)
        val n = RavenSitcomDirectorOS.motifCount(owner,event) + 1
        val tag = if (n in setOf(3,8,13,21,34)) when(event) {
            "MEDIA_SESSION" -> when(owner) {
                "KYU" -> "The soundtrack department has officially escaped HR. ♡"
                "JOKER" -> "At this rate the soundtrack gets its own spin-off."
                "YORI" -> "Another little chapter in our pocket cinema. ✧"
                "SYLPH" -> "Our imaginary festival keeps finding another stage!"
                else -> ""
            }
            "APP_ENTER","HOME_ENTER" -> when(owner) {
                "PAIMON" -> "Our imaginary set budget is getting suspicious."
                "ATOM" -> "Dad, at least the cast survives the scene changes."
                "KYU" -> "The traveling office is a recurring bit now. ♡"
                "NYX" -> "Still no committee."
                else -> ""
            }
            else -> ""
        } else ""
        val callbackDebt = RavenSitcomDirectorOS.pendingEpisodeCallback(owner,event)
        val chosenTag = if (callbackDebt.isNotBlank()) callbackDebt else tag
        val primary = if (chosenTag.isNotBlank() && truth.length + 2 + chosenTag.length <= MAX_DIALOGUE) "$truth  $chosenTag" else truth
        val direction = RavenSitcomDirectorOS.direct(owner,n,pinned,eligibleOwners) ?: return Beat(primary)
        val line = when(event) {
            "MEDIA_SESSION" -> when(direction.secondary) {
                "SYLPH" -> "Give the soundtrack its own dance floor!"
                "YORI" -> "Let the title card linger. ✧"
                "NYX" -> "Music, yes. Meeting, no."
                "KYU" -> "DANCE BREAK. The clipboard can wait! ♡"
                "JOKER" -> "Finally, a department with decent entrance music."
                "LUMA" -> "A little music goes a long way. ♡"
                "LILITH" -> "Let the soundtrack have the spotlight."
                else -> ""
            }
            "APP_ENTER","HOME_ENTER" -> when(direction.secondary) {
                "JOKER" -> "The scene-change budget is getting out of hand."
                "KYU" -> "MY OFFICE HAS WHEELS NOW?! ♡"
                "PAIMON" -> "New scenery, same cast. That's a useful distinction."
                "ATOM" -> "Dad, no need to rebuild the theatre for every scene."
                "LILITH" -> "The set changes. The cast needn't."
                "NYX" -> "The couch is still here."
                else -> ""
            }
            else -> "" // do not invent a visual subject in a secondary line
        }
        if (line.isBlank()) return Beat(primary)
        val aside = "↳ ${direction.secondary}: $line"
        if (primary.length + 2 + aside.length > MAX_DIALOGUE) return Beat(primary)
        return Beat("$primary  $aside", direction.secondary,line)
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
