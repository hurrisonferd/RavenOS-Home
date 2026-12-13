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
    private data class Gene(val owner: String, val event: String, val receiver: String, val text: String)
    private val genes = ArrayDeque<Gene>()
    private val geneMarkers = LinkedHashSet<String>()
    private val motifs = LinkedHashMap<Pair<String,String>,Int>()
    private val events = setOf("APP_ENTER","HOME_ENTER","MEDIA_SESSION","SCREEN_VISUAL")
    private val milestones = setOf(3,5,8,13,21,34)

    @Synchronized fun chooseGene(owner: String, event: String, occurrence: Int,
        options: List<Pair<String,String>>): Pair<String,String>? {
        if (occurrence <= 0 || event !in events || options.isEmpty()) return null
        val offset = (occurrence - 1) % options.size
        // A posted exact gene costs more than a shared receiver. More recent uses
        // carry additional weight. Ties retain the deterministic original rotation.
        return options.indices.minWithOrNull(compareBy<Int> { index ->
            val option = options[index]
            genes.withIndex().sumOf { (age, old) ->
                if (old.owner != owner) 0 else if (old.text == option.second) 100 + age
                else if (old.receiver == option.first) 20 + age else 0
            }
        }.thenBy { (it - offset + options.size) % options.size })?.let(options::get)
    }

    @Synchronized fun markGenePosted(marker: String, owner: String, event: String,
        receiver: String, text: String) {
        if (marker.isBlank() || owner.isBlank() || event !in events ||
            receiver.isBlank() || text.length > 340 || !text.startsWith(receiver) ||
            !geneMarkers.add(marker)) return
        while (geneMarkers.size > 96) geneMarkers.remove(geneMarkers.first())
        genes.addLast(Gene(owner,event,receiver,text))
        while (genes.size > 24) genes.removeFirst()
        val k = owner to event
        motifs[k] = ((motifs.remove(k) ?: 0) + 1).coerceAtMost(1000)
        while (motifs.size > 64) motifs.remove(motifs.keys.first())
    }

    @Synchronized fun motifCount(owner: String, event: String): Int = motifs[owner to event] ?: 0
    @Synchronized fun memorySizes(): List<Int> = listOf(genes.size,geneMarkers.size,motifs.size,pairCounts.size,seenMarkers.size)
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
    @Synchronized fun clear() {
        pairCounts.clear(); seenMarkers.clear()
        genes.clear(); geneMarkers.clear(); motifs.clear()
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
