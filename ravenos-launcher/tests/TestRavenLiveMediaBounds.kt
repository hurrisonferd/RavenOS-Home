package com.iappyx.launcher.ravenos

import com.iappyx.launcher.ravenos.RavenLiveSessionGate as Gate

fun main() {
    var now = 1000L
    var epoch = 1L
    var sent = 0
    var closes = 0
    var sendOk = true
    val s = Gate.Scope("s1", "KYU", "local", "a".repeat(40), "b".repeat(64), "voice", "LIVE_VISION", "grant", 1, 100000, true, "app", false, "ravenos-live-launcher")
    var claims = s
    val gate = Gate({now}, object : Gate.OwnerVerifier {
        override fun verify(signedGrant: ByteArray) = claims.takeIf { signedGrant.contentEquals(byteArrayOf(42)) }
        override fun currentEpoch(consentId: String) = epoch
    }, object : Gate.Transport {
        override fun closeAndDrain(): Boolean { closes++; return true }
        override fun open(scope: Gate.Scope) = true
        override fun send(scope: Gate.Scope, media: Gate.Media, captureScope: String?, bytes: ByteArray): Boolean { sent++; return sendOk }
    })
    var n = 0
    fun ok(v: Boolean) { check(v) { "case ${n+1}" }; n++ }
    fun send(m: Gate.Media, b: ByteArray, cap: String? = null) = gate.send(claims, m, cap, b)
    val jpeg = byteArrayOf(0xff.toByte(), 0xd8.toByte(), 0xff.toByte(), 0xd9.toByte())
    ok(gate.arm(s, byteArrayOf(42)))
    ok(!send(Gate.Media.SCREEN_JPEG, jpeg, "other"))
    ok(!send(Gate.Media.SCREEN_JPEG, byteArrayOf(1,2,3,4), "app"))
    ok(!send(Gate.Media.SCREEN_JPEG, ByteArray(524289), "app"))
    ok(sent == 0)
    ok(send(Gate.Media.SCREEN_JPEG, jpeg, "app"))
    ok(!send(Gate.Media.SCREEN_JPEG, jpeg, "app"))
    now += 999; ok(!send(Gate.Media.SCREEN_JPEG, jpeg, "app"))
    now++; ok(send(Gate.Media.SCREEN_JPEG, jpeg, "app"))
    now--; ok(!send(Gate.Media.SCREEN_JPEG, jpeg, "app"))
    ok(!send(Gate.Media.AUDIO_PCM, byteArrayOf(1)))
    ok(!send(Gate.Media.AUDIO_PCM, ByteArray(6402)))
    ok(send(Gate.Media.AUDIO_PCM, ByteArray(6400)))
    ok(!send(Gate.Media.SEMANTIC, ByteArray(8193)))
    ok(send(Gate.Media.SEMANTIC, ByteArray(8192)))
    ok(!send(Gate.Media.SYNC_METADATA, byteArrayOf(1)))
    val r = checkNotNull(gate.request())
    gate.interrupt()
    ok(gate.accept(Gate.Reply(r.id, s, "late")) == null)
    val next = checkNotNull(gate.request())
    ok(next.id != r.id)
    ok(gate.accept(Gate.Reply(r.id, s, "late")) == null)
    ok(gate.accept(Gate.Reply(next.id, s, "fresh")) == "fresh")
    epoch++
    val before = sent
    ok(!send(Gate.Media.AUDIO_PCM, ByteArray(2)))
    ok(sent == before && !gate.poll())
    claims = s.copy(session="s2", revocationEpoch=epoch)
    ok(gate.arm(claims, byteArrayOf(42)))
    ok(send(Gate.Media.SCREEN_JPEG, jpeg, "app"))
    sendOk = false
    ok(!send(Gate.Media.AUDIO_PCM, ByteArray(2)))
    ok(!gate.poll() && closes >= 4)
    println("$n media admission and interruption checks passed; synthetic transport only")
}
