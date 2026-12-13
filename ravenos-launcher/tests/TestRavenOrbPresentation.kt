package com.iappyx.launcher.ravenos

fun main() {
    var checks = 0
    fun expect(value: Boolean) { check(value); checks++ }
    for (speaker in listOf("KYU", "PAIMON", "NYX", "QIRA", "SYLPH", "LUMA")) {
        expect(RavenOrbPresentation.bodyOwner(true, speaker) == "KYU")
        expect(RavenOrbPresentation.bodyOwner(false, speaker) == speaker)
    }
    for (mask in 0 until 128) {
        fun bit(n: Int) = mask and (1 shl n) != 0
        expect(RavenOrbPresentation.motionAllowed(bit(0), bit(1), bit(2), bit(3), bit(4), bit(5), bit(6)) == (mask == 31))
    }
    for (state in listOf("HI", "ON_IT", "LETS_GO", "BONK", "SUS")) {
        expect(RavenOrbPresentation.attentionPulse("KYU", state, true))
        expect(!RavenOrbPresentation.attentionPulse("KYU", state, false))
        expect(!RavenOrbPresentation.attentionPulse("NYX", state, true))
    }
    expect(!RavenOrbPresentation.attentionPulse("KYU", "UNKNOWN", true))
    expect(!RavenOrbPresentation.attentionPulse("KYU", "HEHE", true))
    println("$checks checks passed")
}
