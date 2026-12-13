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
    @Synchronized fun clear() { pairCounts.clear(); seenMarkers.clear() }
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
