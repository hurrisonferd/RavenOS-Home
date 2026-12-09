package com.iappyx.launcher.ravenos

fun main() {
    var now = 1000L
    val gate = RavenLiveSessionGate { now }
    val s = RavenLiveSessionGate.Scope("s", "KYU", "gemini", "a".repeat(40), "c".repeat(64), "voice", RavenLiveSessionGate.Mode.LIVE_VISION, RavenLiveSessionGate.Privacy.SEMANTIC_ONLY, "consent-a", false, 100_000)
    var tests = 0
    fun verify(condition: Boolean) { check(condition) { "case ${tests+1}" }; tests++ }
    fun reply(r: RavenLiveSessionGate.Request) = RavenLiveSessionGate.Reply(r.id, "s", "KYU", "gemini", s.sourceRevision, s.roleContextHash, "Synthetic response")
    verify(!gate.arm(s, false, true))
    verify(!gate.arm(s, true, false))
    verify(!gate.arm(s.copy(provider="manual"), true, true))
    verify(!gate.arm(s.copy(sourceRevision="bad"), true, true))
    verify(!gate.arm(s.copy(roleContextHash="bad"), true, true))
    verify(gate.arm(s, true, true))
    verify(gate.allowsMedia(s, RavenLiveSessionGate.Media.SEMANTIC, true, true))
    verify(!gate.allowsMedia(s, RavenLiveSessionGate.Media.AUDIO_PCM, true, true))
    verify(!gate.allowsMedia(s.copy(consentId="other"), RavenLiveSessionGate.Media.SEMANTIC, true, true))
    verify(!gate.allowsMedia(s, RavenLiveSessionGate.Media.SCREEN_JPEG, true, true))
    verify(!gate.allowsMedia(s.copy(provider="openai"), RavenLiveSessionGate.Media.SEMANTIC, true, true))
    val r = gate.request(true, true)!!
    verify(gate.request(true, true) == null)
    verify(gate.accept(reply(r).copy(member="AHTI"), true, true) == null)
    verify(gate.accept(reply(r).copy(provider="openai"), true, true) == null)
    verify(gate.accept(reply(r).copy(session="other"), true, true) == null)
    verify(gate.accept(reply(r).copy(sourceRevision="b".repeat(40)), true, true) == null)
    verify(gate.accept(reply(r).copy(roleContextHash="d".repeat(64)), true, true) == null)
    verify(gate.accept(reply(r).copy(text=""), true, true) == null)
    verify(gate.accept(reply(r).copy(text="x".repeat(2001)), true, true) == null)
    verify(gate.accept(reply(r), true, true) == "Synthetic response")
    verify(gate.accept(reply(r), true, true) == null)
    val r2 = gate.request(true, true)!!
    gate.interrupt()
    verify(gate.accept(reply(r2), true, true) == null)
    val r3 = gate.request(true, true)!!
    now += 30_000
    verify(gate.accept(reply(r3), true, true) == null)
    val r4 = gate.request(true, true)!!
    verify(gate.accept(reply(r4), false, true) == null)
    verify(gate.request(true, true) == null)
    verify(gate.arm(s, true, true))
    val r5 = gate.request(true, true)!!
    gate.stop()
    verify(gate.accept(reply(r5), true, true) == null)
    verify(gate.request(true, true) == null)
    verify(gate.arm(s, true, true))
    val r6 = gate.request(true, true)!!
    val next = s.copy(provider="openai", privacy=RavenLiveSessionGate.Privacy.RAW_STREAM_AUTHORIZED, consentId="consent-b", microphoneAllowed=true)
    verify(gate.arm(next, true, true))
    verify(gate.accept(reply(r6), true, true) == null)
    verify(!gate.allowsMedia(s, RavenLiveSessionGate.Media.SEMANTIC, true, true))
    verify(gate.allowsMedia(next, RavenLiveSessionGate.Media.SCREEN_JPEG, true, true))
    verify(gate.allowsMedia(next, RavenLiveSessionGate.Media.AUDIO_PCM, true, true))
    verify(!gate.allowsMedia(next, RavenLiveSessionGate.Media.SCREEN_JPEG, false, true))
    verify(!gate.allowsMedia(next, RavenLiveSessionGate.Media.SCREEN_JPEG, true, true))
    verify(gate.arm(s, true, true))
    now = s.expiresAt
    verify(gate.request(true, true) == null)
    println("$tests JVM fixture checks passed; no live provider or Android execution")
}
