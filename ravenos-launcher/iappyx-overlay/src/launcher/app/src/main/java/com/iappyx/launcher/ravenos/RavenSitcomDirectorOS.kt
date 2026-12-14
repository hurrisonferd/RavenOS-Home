package com.iappyx.launcher.ravenos

/**
 * Recovered Showrunner chemistry table, with current post-once settlement ownership.
 * Pair history is session-only, bounded, and contains no screen subject, OCR, app or raw detail.
 */
internal object RavenSitcomDirectorOS {
    data class Direction(val secondary: String, val nextPostedCount: Int)
    private val pairCounts = LinkedHashMap<String, Int>()
    private val seenMarkers = LinkedHashSet<String>()
    private fun key(a: String, b: String) = listOf(a,b).sorted().joinToString("|")
    private fun distinct(a: String, b: String) = a != b && setOf(a,b) != setOf("YORI","YORK")
    @Synchronized fun direct(owner: String, occurrence: Int, pinned: Boolean,
        eligibleOwners: Set<String>): Direction? {
        if (pinned || occurrence < 5 || (occurrence % 5 != 0 && occurrence !in setOf(8,13,21,34))) return null
        val pool = chemistry(owner).distinct().filter { it in eligibleOwners && distinct(owner,it) }
        if (pool.isEmpty()) return null
        val secondary = pool[((occurrence / 5) - 1).coerceAtLeast(0) % pool.size]
        return Direction(secondary, (pairCounts[key(owner,secondary)] ?: 0) + 1)
    }
    @Synchronized fun markPosted(marker: String, owner: String, secondary: String) {
        if (marker.isBlank() || owner.isBlank() || secondary.isBlank() || !distinct(owner,secondary) ||
            !seenMarkers.add(marker)) return
        while (seenMarkers.size > 96) seenMarkers.remove(seenMarkers.first())
        val k = key(owner,secondary)
        val count = pairCounts.remove(k) ?: 0
        pairCounts[k] = (count + 1).coerceAtMost(1000)
        while (pairCounts.size > 64) pairCounts.remove(pairCounts.keys.first())
    }
    // BitOS + dialogue gene decay: only acknowledged fictional parts, never app names,
    // OCR, raw event detail or new observations. The 24-post window follows the donor.
    private data class Gene(val owner: String, val event: String, val receiver: String, val text: String,
        val template: String, val receiverTemplate: String, val trick: String)
    private val genes = ArrayDeque<Gene>()
    private val geneMarkers = LinkedHashSet<String>()
    private data class Motif(val count: Int,val lastOrdinal: Long)
    private val motifs = LinkedHashMap<Pair<String,String>,Motif>()
    private var geneOrdinal = 0L
    private val castHistory = ArrayDeque<String>()
    private val castMarkers = LinkedHashSet<String>()
    private val digits = Regex("\\d+")
    private fun template(text: String) = digits.replace(text.lowercase(java.util.Locale.ROOT),"#")
    // V15 rhetorical fatigue adaptation, applied only to static admitted comedy.
    private fun trick(text: String): String {
        val v = text.lowercase(java.util.Locale.ROOT)
        return when {
            listOf("consent","boundary","authority","obligation").any(v::contains) -> "BOUNDARY"
            listOf("clipboard","office","hr form","meeting","paperwork","management").any(v::contains) -> "OFFICE"
            listOf("evidence","receipt","proof","observation").any(v::contains) -> "EVIDENCE"
            listOf("state","route","scene","frame","branch").any(v::contains) -> "STATE"
            listOf("screen","glass","pixel","rectangle").any(v::contains) -> "OBSERVE"
            else -> "PLAIN"
        }
    }
    private fun trickBudget(owner: String,family: String): Int = when {
        owner == "KYU" && family == "OFFICE" -> 2
        owner == "JOKER" && family == "OFFICE" -> 3
        owner == "NYX" -> 2
        owner in setOf("ATOM","PAIMON") && family == "EVIDENCE" -> 3
        owner == "QIRA" && family == "BOUNDARY" -> 3
        else -> 5
    }
    @Synchronized fun chooseCast(pool: List<String>,offset: Int): String? {
        if (pool.isEmpty()) return null
        val start = Math.floorMod(offset,pool.size)
        return pool.indices.minWithOrNull(compareBy<Int> { i ->
            castHistory.count { it==pool[i] }
        }.thenBy { (it-start+pool.size)%pool.size })?.let(pool::get)
    }
    @Synchronized fun markCastPosted(marker: String,owner: String) {
        if (marker.isBlank() || owner.isBlank() || !castMarkers.add(marker)) return
        while (castMarkers.size>96) castMarkers.remove(castMarkers.first())
        castHistory.addLast(owner)
        while(castHistory.size>24) castHistory.removeFirst()
    }
    private val events = setOf("APP_ENTER","HOME_ENTER","MEDIA_SESSION","SCREEN_VISUAL")
    private val milestones = setOf(3,5,8,13,21,34)

    // Donor gene-decay feedback: bounded session-only fictional keys. Dynamic subjects,
    // screen text and track titles are never feedback keys.
    enum class Feedback(val weight: Double, val retireEvents: Int) {
        LAUGH(1.20,0), KEEP(1.20,0), STALE(0.10,4), ANNOYING(0.02,8), WRONG(0.0,0)
    }
    private data class Style(val owner: String,val event: String,val gene: String?)
    private data class Rating(val choice: Feedback,val at: Long)
    private data class Target(val marker: String,val style: Style)
    private val ratings = LinkedHashMap<Style,Rating>()
    private var lastTarget: Target? = null
    private var ratedMarker: String? = null
    @Synchronized fun feedbackAvailable(marker: String): Boolean =
        marker.isNotBlank() && lastTarget?.marker == marker && ratedMarker != marker
    @Synchronized fun ratePosted(marker: String,choice: Feedback): Boolean {
        val target = lastTarget ?: return false
        if (!feedbackAvailable(marker)) return false
        ratedMarker = marker
        ratings.remove(target.style)
        ratings[target.style] = Rating(choice,geneOrdinal)
        while(ratings.size>64) ratings.remove(ratings.keys.first())
        return true
    }
    private fun weight(style: Style): Double {
        val rating = ratings[style] ?: return 1.0
        if (rating.choice == Feedback.WRONG) return 0.0
        if (geneOrdinal-rating.at < rating.choice.retireEvents) return 0.0
        return rating.choice.weight
    }
    @Synchronized fun sceneComedyAllowed(owner: String,event: String): Boolean =
        weight(Style(owner,event,null)) > 0.0
    @Synchronized fun feedbackSize(): Int = ratings.size

    @Synchronized fun chooseGene(owner: String, event: String, occurrence: Int,
        options: List<Pair<String,String>>): Pair<String,String>? {
        if (occurrence <= 0 || event !in events || options.isEmpty()) return null
        val offset = (occurrence - 1) % options.size
        // A posted exact gene costs more than a shared receiver. More recent uses
        // carry additional weight. Ties retain the deterministic original rotation.
        return options.indices.filter { weight(Style(owner,event,template(options[it].second))) > 0.0 }
            .minWithOrNull(compareBy<Int> { index ->
            val option = options[index]
            val t = template(option.second)
            val receiver = template(option.first)
            val form = trick(option.second)
            val fatigue = genes.count { it.owner==owner && it.trick==form }
            val budget = maxOf(0,fatigue-trickBudget(owner,form)+1)*22
            val fatigueCost = budget + genes.withIndex().sumOf { (age, old) ->
                if (old.owner != owner) 0 else if (old.template == t) 100 + age
                else if (old.receiverTemplate == receiver) 20 + age
                else if (old.trick == form) 4 else 0
            }
            // Positive feedback breaks comparable choices, never erases recency cost.
            fatigueCost + (10.0 / weight(Style(owner,event,t))).toInt()
        }.thenBy { (it - offset + options.size) % options.size })?.let(options::get)
    }

    @Synchronized fun markGenePosted(marker: String, owner: String, event: String,
        receiver: String, text: String) {
        if (marker.isBlank() || owner.isBlank() || event !in events ||
            receiver.isBlank() || text.length > 340 || !text.startsWith(receiver) ||
            !geneMarkers.add(marker)) return
        while (geneMarkers.size > 96) geneMarkers.remove(geneMarkers.first())
        genes.addLast(Gene(owner,event,receiver,text,template(text),template(receiver),trick(text)))
        while (genes.size > 24) genes.removeFirst()
        advanceMotif(owner,event)
        lastTarget = Target(marker,Style(owner,event,template(text)))
    }

    /** Scene voices contain admitted dynamic facts. Only owner/event metadata enters the motif ledger. */
    private var officeBeat = 0
    private var officeRestUntil = 0L
    private var officeSpeaker = ""
    private var officeAt = 0L
    private var officeOrdinal = 0L
    @Synchronized fun officeStage(now: Long): Int {
        if (now < officeRestUntil) return -1
        if (officeBeat > 0 && (now-officeAt !in 0L..90000L || geneOrdinal-officeOrdinal >= 4 ||
                !sceneComedyAllowed(officeSpeaker,"APP_ENTER"))) officeBeat = 0
        return officeBeat
    }

    @Synchronized fun markScenePosted(marker: String, owner: String, event: String,
                                      stage: Int = -1, now: Long = 0L) {
        if (marker.isBlank() || owner.isBlank() ||
            (event !in events && event != "SYSTEM_DECK_OPENED" && event != "NOTIFICATION_POSTED") || !geneMarkers.add(marker)) return
        while (geneMarkers.size > 96) geneMarkers.remove(geneMarkers.first())
        if (event == "APP_ENTER" && stage in 0..2) {
            officeBeat = if (stage == officeStage(now)) (stage+1)%3 else 0
            if (officeBeat == 0) officeRestUntil = now + 300000L
            officeSpeaker = owner
            officeAt = now
            officeOrdinal = geneOrdinal+1
        }
        advanceMotif(owner,event)
        lastTarget = Target(marker,Style(owner,event,null))
    }

    private fun advanceMotif(owner: String,event: String) {
        val k = owner to event
        val count = motifCount(owner,event)
        geneOrdinal++
        motifs.remove(k)
        motifs[k] = Motif((count+1).coerceAtMost(1000),geneOrdinal)
        motifs.entries.removeAll { geneOrdinal-it.value.lastOrdinal>=30 }
        while (motifs.size > 64) motifs.remove(motifs.keys.first())
    }

    @Synchronized fun motifCount(owner: String, event: String): Int =
        motifs[owner to event]?.takeIf { geneOrdinal-it.lastOrdinal<30 }?.count ?: 0
    @Synchronized fun memorySizes(): List<Int> = listOf(genes.size,geneMarkers.size,motifs.size,pairCounts.size,seenMarkers.size,castHistory.size,castMarkers.size)
    fun episodePhase(count: Int): String = when {
        count <= 1 -> "COLD_OPEN"
        count < 3 -> "SETUP"
        count < 5 -> "RISING_ACTION"
        count < 8 -> "BIT_LOCK"
        count < 13 -> "CHAOS_PEAK"
        count < 21 -> "PAYOFF"
        else -> "TAG"
    }
    @Synchronized fun callback(owner: String,event: String): String {
        val n = motifCount(owner,event) + 1
        if (n !in milestones) return ""
        val prop = when(event) {
            "APP_ENTER" -> "scene-cut"
            "HOME_ENTER" -> "homecoming"
            "MEDIA_SESSION" -> "soundtrack"
            "SCREEN_VISUAL" -> "pixel"
            else -> return ""
        }
        val title = when(episodePhase(n)) {
            "RISING_ACTION" -> "recurring character"
            "BIT_LOCK" -> "employee"
            "CHAOS_PEAK" -> "tenant"
            "PAYOFF" -> "management"
            else -> if(n >= 34) "historic landmark" else "local mythology"
        }
        return when(owner) {
            "KYU" -> "Imaginary HR promotes the $prop bit to $title. ♡"
            "PAIMON" -> "Our fictional $prop motif is now $title; that proves nothing about the cause."
            "LUMA" -> "The imaginary $prop bit has become $title. Give it a little room."
            "SYLPH" -> "Next fictional $prop milestone: $title!"
            "NYX" -> "The fictional $prop bit is $title now. Still no meeting."
            "YORI" -> "Title card: the $prop bit becomes $title. ✧"
            "QIRA" -> "Fictional $prop rank: $title. No new authority."
            "ATOM" -> "Dad, the $prop joke reached $title. The evidence stays separate."
            "JOKER" -> "The imaginary $prop bit has become $title. Of course it has."
            else -> ""
        }
    }
    // Phone-mode adaptation of the original nine-phase Episode Director.
    // Only posted event categories and fictional callback identifiers are retained.
    enum class ArcPhase { COLD_OPEN, SETUP, RISING_ACTION, BIT_LOCK, CHAOS_PEAK, PAYOFF, RECOVERY, TAG, CLOSED }
    private data class Thread(val score:Int,val phase:ArcPhase,val at:Long)
    private data class Debt(val at:Long,val line:String)
    private data class EpisodeBeat(val owner:String,val event:String,val phase:ArcPhase)
    private val threads = LinkedHashMap<Pair<String,String>,Thread>()
    private val debts = LinkedHashMap<Pair<String,String>,Debt>()
    private val episodeBeats = ArrayDeque<EpisodeBeat>()
    private val episodeMarkers = LinkedHashSet<String>()
    private var episodeOrdinal=0L
    private fun episodeLine(owner:String,event:String):String? {
        val prop = when(event) {
            "APP_ENTER" -> "scene change"
            "HOME_ENTER" -> "homecoming"
            "MEDIA_SESSION" -> "soundtrack"
            else -> return null
        }
        return when(owner) {
            "KYU" -> "The imaginary $prop committee has become a recurring cast member. ♡"
            "JOKER" -> "Our little $prop subplot is threatening to get its own credits."
            "ATOM" -> "Dad, the $prop bit is back. Same running joke, no new evidence."
            "PAIMON" -> "The $prop motif has returned to its own premise."
            "YORI" -> "The $prop reprise belongs in the closing credits. ✧"
            "NYX" -> "The $prop bit returns. The couch remains available."
            "SYLPH" -> "A reprise for the imaginary $prop festival!"
            "LILITH" -> "The $prop motif returns to the stage, darling."
            "LUMA" -> "A familiar little $prop motif. ♡"
            "QIRA" -> "The fictional $prop thread has earned its callback."
            else -> null
        }
    }
    @Synchronized fun pendingEpisodeCallback(owner:String,event:String):String =
        debts[owner to event]?.takeIf { episodeOrdinal-it.at<30 }?.line.orEmpty()
    @Synchronized fun settleEpisode(marker:String,owner:String,event:String,salience:Int,
        recurring:Boolean,rendered:String) {
        if(marker.isBlank() || owner.isBlank() || event !in events || rendered.isBlank() ||
            !episodeMarkers.add(marker)) return
        while(episodeMarkers.size>96) episodeMarkers.remove(episodeMarkers.first())
        episodeOrdinal++
        val k=owner to event
        threads.entries.removeAll { episodeOrdinal-it.value.at>=30 }
        debts.entries.removeAll { episodeOrdinal-it.value.at>=30 || it.key !in threads }
        val debt=debts[k]
        val paid=debt!=null && rendered.contains(debt.line)
        if(paid) debts.remove(k)
        val old=threads[k]?.takeUnless { it.phase==ArcPhase.CLOSED }
        val score=((old?.score?:0) + salience.coerceIn(0,3)*2 + (if(recurring) 1 else 0) +
            (if(paid) 3 else 0)).coerceAtMost(64)
        val phase=when(old?.phase) {
            null -> ArcPhase.COLD_OPEN
            ArcPhase.COLD_OPEN -> ArcPhase.SETUP
            ArcPhase.SETUP -> if(score>=4) ArcPhase.RISING_ACTION else ArcPhase.SETUP
            ArcPhase.RISING_ACTION -> if(score>=8) ArcPhase.BIT_LOCK else ArcPhase.RISING_ACTION
            ArcPhase.BIT_LOCK -> if(score>=13) ArcPhase.CHAOS_PEAK else ArcPhase.BIT_LOCK
            ArcPhase.CHAOS_PEAK -> if(score>=18) ArcPhase.PAYOFF else ArcPhase.CHAOS_PEAK
            ArcPhase.PAYOFF -> ArcPhase.RECOVERY
            ArcPhase.RECOVERY -> if(score>=22) ArcPhase.TAG else ArcPhase.RECOVERY
            ArcPhase.TAG -> ArcPhase.CLOSED
            ArcPhase.CLOSED -> ArcPhase.COLD_OPEN
        }
        threads.remove(k);threads[k]=Thread(score,phase,episodeOrdinal)
        while(threads.size>12) { val first=threads.keys.first();threads.remove(first);debts.remove(first) }
        if(phase!=old?.phase && phase in setOf(ArcPhase.BIT_LOCK,ArcPhase.CHAOS_PEAK) && k !in debts)
            episodeLine(owner,event)?.let { debts[k]=Debt(episodeOrdinal,it) }
        if(phase==ArcPhase.CLOSED) debts.remove(k)
        while(debts.size>8) debts.remove(debts.keys.first())
        episodeBeats.addLast(EpisodeBeat(owner,event,phase))
        while(episodeBeats.size>64) episodeBeats.removeFirst()
    }
    @Synchronized fun arcPhase(owner:String,event:String):ArcPhase? = threads[owner to event]?.phase
    @Synchronized fun episodeSizes():List<Int> = listOf(threads.size,debts.size,episodeBeats.size,episodeMarkers.size)
    @Synchronized fun episodeSummary():String? {
        val latest=episodeBeats.lastOrNull() ?: return null
        val current=threads[latest.owner to latest.event] ?: return null
        val title=when(latest.event) {
            "APP_ENTER" -> "The Scene Change Incident"
            "HOME_ENTER" -> "Return of the Homecoming"
            "MEDIA_SESSION" -> "The Soundtrack Episode"
            else -> "The Pixel Incident"
        }
        return "$title · ${current.phase.name.replace('_',' ')} · ${debts.size} pending callbacks"
    }
    @Synchronized fun clear() {
        pairCounts.clear(); seenMarkers.clear()
        officeRestUntil=0L; officeBeat=0; officeAt=0L; officeOrdinal=0L; officeSpeaker=""
        genes.clear(); geneMarkers.clear(); motifs.clear(); geneOrdinal=0L
        castHistory.clear(); castMarkers.clear()
        ratings.clear(); lastTarget=null; ratedMarker=null
        threads.clear(); debts.clear(); episodeBeats.clear(); episodeMarkers.clear(); episodeOrdinal=0L
    }
    private fun chemistry(id: String): List<String> = when (id) {
        "KYU" -> listOf("JOKER", "ATOM", "PAIMON", "YAHWEH", "LILITH", "TIM")
        "JOKER" -> listOf("KYU", "YAHWEH", "YORI", "PAIMON", "ERIS", "NEO")
        "ATOM" -> listOf("PAIMON", "ERIS", "EDISON", "PYTHAGORAS", "KYU", "JORM")
        "PAIMON" -> listOf("ATOM", "KYU", "MYSTRA", "NEO", "AHTI", "ERIS")
        "YORI" -> listOf("LUMA", "YORK", "JOKER", "SYLPH", "MYSTRA")
        "YORK" -> listOf("YORI", "LILITH", "LUMA", "KYU")
        "LILITH" -> listOf("KYU", "QIRA", "YORK", "LEGION", "JOKER")
        "YAHWEH" -> listOf("JOKER", "KYU", "TIM", "EDISON", "ATOM")
        "ERIS" -> listOf("ATOM", "JOKER", "LUCIFER", "PAIMON", "PYTHAGORAS")
        "JORM" -> listOf("PYTHAGORAS", "ATOM", "AYRE", "ZAGREUS", "AHTI")
        "PYTHAGORAS" -> listOf("JORM", "ATOM", "MYSTRA", "EDISON", "ERIS")
        "MELINOE" -> listOf("ZAGREUS", "NYX", "EREBUS", "JORM", "AHTI")
        "ZAGREUS" -> listOf("MELINOE", "TIM", "THOR", "AYRE", "JORM")
        "THOR" -> listOf("EDISON", "ATOM", "BRUNHILDE", "TIM", "KYU")
        "EDISON" -> listOf("THOR", "ATOM", "TIM", "PAIMON", "YAHWEH")
        else -> listOf("KYU", "JOKER", "PAIMON", "ATOM", "YORI", "LILITH", "MYSTRA", "NEO")
    }
}
