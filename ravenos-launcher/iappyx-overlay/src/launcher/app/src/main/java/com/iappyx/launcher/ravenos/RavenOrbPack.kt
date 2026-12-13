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
        "kyu-orb-hover.webp" to listOf(Spec(307604, "6393ff3322585c91b3204cbfbc3cfe2a4b975753e00e6791a5ea1bc1c679874a")),
        "kyu-orb-expressions.png" to listOf(
            Spec(405696, "4adbbdcf97f48db7b4ce2428c1961d482d44c68979597cc896d327d228c046cb"),
            Spec(405206, "5e68e5b7ef209dbe8a21352794a85bd454d2c7373837e207ca0c0d0e5dff9d4b")
        )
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
    /** Verify both bundled resources and owner-local staging against the same exact-byte policy. */
    fun readAsset(name: String, input: InputStream): ByteArray {
        val specs = requireNotNull(expected[name]) { "Unknown orb asset" }
        val bytes = bounded(input, specs.maxOf { it.size })
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) }
        require(specs.any { it.size == bytes.size && it.sha == digest }) { "Orb asset digest mismatch" }
        return bytes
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
                require(entry.name in expected && !entry.isDirectory && entry.name !in verified) { "Unexpected, duplicate or directory entry" }
                verified[entry.name] = readAsset(entry.name, zip)
                zip.closeEntry()
            }
        }
        require(verified.keys == expected.keys) { "Incomplete orb pack" }
        return verified
    }
}
