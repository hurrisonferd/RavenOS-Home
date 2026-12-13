package com.iappyx.launcher.ravenos

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

fun main(args: Array<String>) {
    var n = 0
    fun ok(v: Boolean) { check(v); n++ }
    fun rejected(bytes: ByteArray) = runCatching { RavenOrbPack.read(ByteArrayInputStream(bytes)) }.isFailure
    fun zip(vararg entries: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z -> entries.forEach { (name, bytes) ->
            z.putNextEntry(ZipEntry(name)); z.write(bytes); z.closeEntry()
        } }
        return out.toByteArray()
    }
    ok(rejected(byteArrayOf()))
    ok(runCatching { RavenOrbPack.readAndVerify(ByteArrayInputStream(byteArrayOf())) }.isFailure)
    ok(rejected(byteArrayOf(1,2,3)))
    ok(rejected(ByteArray(1_048_577)))
    ok(rejected(zip()))
    ok(rejected(zip("../kyu-orb-hover.webp" to ByteArray(1))))
    ok(rejected(zip("kyu-orb-hover.webp" to ByteArray(307605))))
    ok(rejected(zip("kyu-orb-hover.webp" to ByteArray(307604))))
    ok(rejected(zip("kyu-orb-expressions.png" to ByteArray(405696))))
    ok(rejected(zip("extra" to ByteArray(1))))
    if (args.isNotEmpty()) {
        val pack = File(args.single()).readBytes()
        val verified = RavenOrbPack.verify(pack)
        val (exact,once)=RavenOrbPack.readAndVerify(ByteArrayInputStream(pack))
        ok(exact.contentEquals(pack) && once.keys==verified.keys && once.all { (k,v)-> v.contentEquals(verified.getValue(k)) })
        ok(verified.size == 2)
        ok(verified.getValue("kyu-orb-hover.webp").size == 307604)
        ok(verified.getValue("kyu-orb-expressions.png").size in setOf(405696,405206))
        ok(verified.all { (name, bytes) -> RavenOrbPack.readAsset(name, ByteArrayInputStream(bytes)).contentEquals(bytes) })
        ok(runCatching { RavenOrbPack.readAsset("kyu-orb-expressions.png", ByteArrayInputStream(ByteArray(405206))) }.isFailure)
        ok(RavenOrbPack.read(ByteArrayInputStream(pack)).contentEquals(pack))
        val hover = verified.getValue("kyu-orb-hover.webp")
        val face = verified.getValue("kyu-orb-expressions.png")
        ok(rejected(zip("kyu-orb-hover.webp" to hover)))
        ok(rejected(zip("kyu-orb-expressions.png" to face)))
        val corrupt = hover.clone().apply { this[0] = (this[0].toInt() xor 1).toByte() }
        ok(rejected(zip("kyu-orb-hover.webp" to corrupt, "kyu-orb-expressions.png" to face)))
        ok(rejected(zip("kyu-orb-hover.webp" to hover, "kyu-orb-expressions.png" to face, "extra" to byteArrayOf(1))))
        ok(RavenOrbPack.verify(zip("kyu-orb-expressions.png" to face,"kyu-orb-hover.webp" to hover)).size == 2)
    }
    println("$n orb-pack checks passed; private asset input=${args.isNotEmpty()}")
}
