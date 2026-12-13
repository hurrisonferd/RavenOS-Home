package com.iappyx.launcher.ravenos

import java.io.File
import java.util.zip.ZipFile

fun main(args: Array<String>) {
    val p = RavenResidentPortraits
    var n = 0
    fun ok(value: Boolean) { check(value) { "case ${n+1}" }; n++ }
    val manifest = File(args[0]).readText()
    val index = p.parse(manifest)
    ok(index.keys == p.owners)
    ok(index.values.map { it.sha256 }.toSet().size == 6)
    ok(index.values.map { it.asset }.toSet().size == 6)
    ok(p.parse(manifest + manifest.lines().first()).isEmpty())
    ok(p.parse(manifest.replace("KYU", "RAVEN")).isEmpty())
    ok(p.parse(manifest.replace("500980", "600001")).isEmpty())
    ok(p.parse(manifest.replace("500980", "0")).isEmpty())
    ok(p.parse(manifest.replace("bba758", "Gba758")).isEmpty())
    ok(p.parse(manifest.lines().drop(1).joinToString("\n")).isEmpty())
    ok(p.parse("x".repeat(2049)).isEmpty())
    ok(p.select(index, "KYU", true, true, false)?.owner == "KYU")
    ok(p.select(index, "NYX", true, true, false)?.owner == "NYX")
    ok(p.select(index, "KYU", false, true, false) == null)
    ok(p.select(index, "KYU", true, false, false) == null)
    ok(p.select(index, "KYU", true, true, true) == null)
    ok(p.select(index, "kyu", true, true, false) == null)
    ok(p.select(index + ("KYU" to index.getValue("NYX")), "KYU", true, true, false) == null)
    ok(!p.verifies(index.getValue("KYU"), byteArrayOf(1)))
    println("RESIDENT_PORTRAITS: $n/$n PASS")
    if (args.size > 1) ZipFile(args[1]).use { z ->
        var verified = 0
        for (entry in index.values) {
            val bytes = z.getInputStream(z.getEntry(entry.asset.substringAfterLast('/'))).use { it.readBytes() }
            check(p.verifies(entry, bytes)); verified++
            bytes[bytes.lastIndex] = (bytes.last().toInt() xor 1).toByte()
            check(!p.verifies(entry, bytes)); verified++
        }
        println("ORIGINAL_PORTRAIT_BYTES: $verified/$verified PASS")
    }
}
