package com.iappyx.launcher.ravenos

import java.security.MessageDigest
import java.util.Locale

/** Source-pinned portrait selection. An image never supplies identity or effect authority. */
internal object RavenResidentPortraits {
    const val ROOT = "ravenos/faeryware/portraits/"
    val owners = setOf("KYU", "PAIMON", "LUMA", "SYLPH", "QIRA", "NYX")
    data class Entry(val owner: String, val size: Int, val sha256: String) {
        val asset: String get() = ROOT + owner.lowercase(Locale.ROOT) + ".png"
    }
    fun parse(text: String): Map<String, Entry> {
        if (text.length > 2048) return emptyMap()
        val out = linkedMapOf<String, Entry>()
        for (line in text.trimEnd('\n').split('\n')) {
            val row = line.split('\t')
            if (row.size != 3 || row[0] !in owners || row[0] in out) return emptyMap()
            val size = row[1].toIntOrNull() ?: return emptyMap()
            if (size !in 1..600_000 || !row[2].matches(Regex("[0-9a-f]{64}"))) return emptyMap()
            out[row[0]] = Entry(row[0], size, row[2])
        }
        return if (out.keys == owners) out else emptyMap()
    }
    fun verifies(entry: Entry, bytes: ByteArray): Boolean =
        entry.owner in owners && entry.size in 1..600_000 && bytes.size == entry.size &&
            MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) } == entry.sha256
    fun select(index: Map<String, Entry>, owner: String, comment: Boolean, speech: Boolean, preview: Boolean): Entry? =
        if (comment && speech && !preview && owner in owners) index[owner]?.takeIf { it.owner == owner } else null
}
