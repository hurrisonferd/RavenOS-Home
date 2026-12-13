package com.iappyx.launcher.ravenos

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/** Exact owner-approved orb assets. No extraction, network, or arbitrary artwork execution. */
internal object RavenOrbPack {
    private data class Spec(val size: Int, val sha: String)
    private val expected = mapOf(
        "kyu-orb-hover.webp" to Spec(307604, "6393ff3322585c91b3204cbfbc3cfe2a4b975753e00e6791a5ea1bc1c679874a"),
        "kyu-orb-expressions.png" to Spec(405696, "4adbbdcf97f48db7b4ce2428c1961d482d44c68979597cc896d327d228c046cb")
    )
    private fun bounded(input: InputStream, limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            require(n > 0 && out.size() + n <= limit) { "Orb pack exceeds size bound" }
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }
    fun readAndVerify(input: InputStream): Pair<ByteArray,Map<String,ByteArray>> {
        val bytes = bounded(input,1_048_576)
        return bytes to verify(bytes)
    }
    fun read(input: InputStream): ByteArray = readAndVerify(input).first
    fun verify(pack: ByteArray): Map<String, ByteArray> {
        require(pack.size in 1..1_048_576)
        val verified = linkedMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(pack)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val spec = requireNotNull(expected[entry.name]) { "Unexpected orb entry" }
                require(!entry.isDirectory && entry.name !in verified) { "Duplicate or directory entry" }
                val bytes = bounded(zip, spec.size)
                require(bytes.size == spec.size)
                val sha = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) }
                require(sha == spec.sha) { "Orb digest mismatch" }
                verified[entry.name] = bytes
                zip.closeEntry()
            }
        }
        require(verified.keys == expected.keys) { "Incomplete orb pack" }
        return verified
    }
}
