package com.iappyx.launcher.ravenos

fun main() {
    var checks = 0
    fun expect(value: Boolean) { check(value); checks++ }
    with(RavenOrbPresentation) {
        for (i in -100..100) {
            expect(kyuIdleFace(i) in 0..15)
            expect(kyuIdleFace(i) != kyuIdleFace(i + 1))
            expect(kyuPosition(i, 100, 40) in 0..60)
        }
        expect(kyuPosition(15, 20, 88) == 0)
        expect(kyuPosition(60, 180, 88) == 60)
        expect(!embeddedKyu(false, false, "THOR"))
        expect(embeddedKyu(false, false, "KYU"))
        expect(embeddedKyu(false, true, "ATOM"))
        for (legacy in listOf(true, false)) for (speaker in listOf("KYU", "ATOM"))
            expect(!embeddedKyu(true, legacy, speaker))
    }
    val orb = RavenOrbPresentation.FollowStyle.ORB
    val meta = RavenOrbPresentation.FollowStyle.META_GOBLIN
    val office = RavenOrbPresentation.FollowStyle.OFFICE
    expect(RavenOrbPresentation.followStyle("OFFICE") == office)
    expect(RavenOrbPresentation.followStyle(null) == meta)
    expect(RavenOrbPresentation.followStyle("INVALID") == meta)
    expect(RavenOrbPresentation.followStyle("ORB") == orb)
    expect(RavenOrbPresentation.bodyOwner(false, "PAIMON", orb) == "KYU")
    expect(RavenOrbPresentation.bodyOwner(false, "PAIMON", meta) == "PAIMON")
    for (style in listOf(meta, office, orb)) for (idle in listOf(false, true))
        for (mounted in listOf(false, true)) for (eye in listOf(false, true))
            expect(RavenOrbPresentation.pureOrb(style, idle, mounted, eye) ==
                (style == orb && idle && mounted && !eye))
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
    for ((state, cell) in mapOf("HI" to 1, "ON_IT" to 13, "BONK" to 8, "SUS" to 9, "HEHE" to 12, "LETS_GO" to 0, "UNKNOWN" to 0)) {
        expect(RavenOrbPresentation.expressionCell("KYU", state, true) == cell)
        expect(RavenOrbPresentation.expressionCell("KYU", state, false) == null)
        expect(RavenOrbPresentation.expressionCell("NYX", state, true) == null)
    }
    for (mask in 0 until 256) {
        fun bit(n: Int) = mask and (1 shl n) != 0
        expect(RavenOrbPresentation.motionAllowed(bit(0), bit(1), bit(2), bit(3), bit(4), bit(5), bit(6), bit(7)) == (mask == 31))
    }
    expect(RavenOrbPresentation.idleDelayMs("HAUNTED") == 20_000L)
    expect(RavenOrbPresentation.idleDelayMs("FERAL") == 12_000L)
    expect(RavenOrbPresentation.idleDelayMs("APOCALYPSE") == 8_000L)
    expect(RavenOrbPresentation.idleDelayMs("UNKNOWN") == 20_000L)
    for ((haunt, normal) in mapOf("CALM" to 3000L, "LIVED_IN" to 2200L, "HAUNTED" to 1500L,
        "FERAL" to 1500L, "APOCALYPSE" to 1500L)) {
        expect(RavenOrbPresentation.captureIntervalMs(haunt, false) == normal)
        expect(RavenOrbPresentation.captureIntervalMs(haunt, true) == 5000L)
    }
    for (first in listOf(false,true)) for (dialogue in listOf(false,true))
        for (expanded in listOf(false,true)) for (age in listOf(-1L,0L,9999L,10000L,60000L))
            expect(RavenOrbPresentation.admitAmbient(dialogue,first,expanded,age) ==
                (!expanded && (first || dialogue && age >= 10000L)))
    for (haunt in listOf("CALM","LIVED_IN","HAUNTED","FERAL","APOCALYPSE")) {
        val normal=RavenOrbPresentation.captureIntervalMs(haunt,false)
        expect(RavenOrbPresentation.captureIntervalMs(haunt,false,2)==normal)
        expect(RavenOrbPresentation.captureIntervalMs(haunt,false,3)==minOf(5000L,normal*2))
        expect(RavenOrbPresentation.captureIntervalMs(haunt,true,10)==5000L)
    }
    expect(RavenOrbPresentation.captureSize(1080,2400) == (720 to 1600))
    expect(RavenOrbPresentation.captureSize(2400,1080) == (1600 to 720))
    expect(RavenOrbPresentation.captureSize(400,800) == (400 to 800))
    expect(RavenOrbPresentation.captureSize(1440,1440) == (720 to 720))
    expect(runCatching { RavenOrbPresentation.captureSize(0,800) }.isFailure)
    for (length in listOf(-1, 0, 20, 100, 196, 200, 10000)) {
        for (lifetime in listOf(-1L, 1200L, 4500L, 8000L, 12000L, 14000L, Long.MAX_VALUE)) {
            val dwell = RavenOrbPresentation.commentDwellMs(lifetime, length)
            expect(dwell in 8000L..9500L)
            expect(dwell < RavenOrbPresentation.AMBIENT_GAP_MS)
            expect(dwell >= lifetime.coerceIn(8000L, 9500L))
        }
    }
    expect(RavenOrbPresentation.commentDwellMs(4500L, 196) == 9372L)
    expect(RavenOrbPresentation.commentDwellMs(4500L, 20) == 8140L)
    for (speaker in listOf("KYU", "PAIMON", "NYX", "QIRA", "SYLPH", "LUMA")) {
        val line = "✦ $speaker (^_^)"
        expect(RavenOrbPresentation.chipOwnerLine(line, false, speaker) == line)
        expect(RavenOrbPresentation.chipOwnerLine(line, true, speaker) == if (speaker == "KYU") line else "Last: $line")
    }
    val idle = (1L..4L).map { RavenOrbPresentation.idleBeat(it,false) }
    expect(idle.map { it.cell } == listOf(null,14,10,0))
    expect(idle.map { it.holdMs } == listOf(1600L,1400L,2400L,1600L))
    expect(RavenOrbPresentation.idleBeat(3,true).cell==1)
    expect(RavenOrbPresentation.idleBeat(0,true).cell==null)
    for(i in 1L..1000L) for(media in listOf(false,true)) {
        val beat=RavenOrbPresentation.idleBeat(i,media)
        expect(beat.cell==null || beat.cell in 0..15)
        expect(beat.holdMs in 1400L..2400L && beat.liftDp in 0..3)
    }
    val times=longArrayOf(130,638,1144,1650,2157)
    val map=RavenOrbPresentation.BeatMap(times,2000)
    expect(map.phase(0)==null)
    expect(map.phase(130)==0.0)
    expect(map.phase(384)==0.5)
    expect(map.phase(638)==0.0)
    expect(map.phase(891)==0.5)
    expect(map.phase(2000)==null)
    expect(map.phase(-1)==null)
    times[0]=500
    expect(map.phase(130)==0.0)
    expect(runCatching { RavenOrbPresentation.BeatMap(longArrayOf(5,5),10) }.isFailure)
    expect(runCatching { RavenOrbPresentation.BeatMap(longArrayOf(1),10) }.isFailure)
    expect(runCatching { RavenOrbPresentation.BeatMap(longArrayOf(1,2),0) }.isFailure)
    val gap=RavenOrbPresentation.BeatMap(longArrayOf(0,100),200)
    expect(gap.phase(100)==null && gap.phase(150)==null)
    println("$checks checks passed")
}
