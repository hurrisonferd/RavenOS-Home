package com.iappyx.launcher.ravenos
fun main() {
    val owners = listOf("KYU","PAIMON","ATOM","YORI","SYLPH","NYX","LILITH","JOKER","LUMA","QIRA")
    var n = 0
    fun expect(v:Boolean) { check(v); n++ }
    for (event in listOf("APP_ENTER","HOME_ENTER","MEDIA_SESSION","SCREEN_VISUAL")) {
        val lines = owners.map { RavenSceneVoice.line(it,event,"ChatGPT","Come Into Focus",67,2)!! }
        expect(lines.toSet().size == owners.size)
        for (line in lines) {
            expect(line.length in 24..196)
            expect(if (event == "SCREEN_VISUAL") line.contains("67%") && !line.contains("ChatGPT") else line.contains("Come Into Focus"))
            expect(!line.contains("Player reported") && !line.contains("Android reported"))
        }
    }
    for (owner in owners) {
        expect(RavenSceneVoice.line(owner,"APP_ENTER","Chrome",null,null,1)?.contains("Chrome")==true)
        expect(RavenSceneVoice.line(owner,"MEDIA_SESSION",null,"x\u202e",null,1)==null)
        expect(RavenSceneVoice.line(owner,"MEDIA_SESSION",null,"x|state:STOPPED",null,1)==null)
        expect(RavenSceneVoice.line(owner,"SCREEN_VISUAL",null,null,44,1)==null)
        expect(RavenSceneVoice.line(owner,"SCREEN_VISUAL",null,null,101,1)==null)
        expect(RavenSceneVoice.line(owner,"MEDIA_SESSION",null,null,null,1)==null)
        expect(RavenSceneVoice.line(owner,"APP_ENTER","Chrome","Track",null,0)==null)
        expect(RavenSceneVoice.line(owner,"DEVICE",null,null,null,1)==null)
    }
    expect(RavenSceneVoice.line("UNKNOWN","APP_ENTER","Chrome","Track",null,1)==null)
    for ((sample, expected) in listOf("Meta Goblin" to null, "Meta Goblin commentary" to "GOBLIN",
        "RavenOS launcher orb" to "GOBLIN", "compile APK Kotlin" to "BUILD", "playlist album" to "MUSIC",
        "dialogue personality" to "DIALOGUE", "password Meta Goblin commentary" to null,
        "credit card playlist album" to null, "songwriting workshop" to null)) {
        expect(RavenDialogueContextOS.ambientTopic(sample)==expected)
    }
    for (topic in listOf("GOBLIN","BUILD","MUSIC","DIALOGUE")) {
        val lines = (owners+"THOR").mapNotNull { RavenSceneVoice.topicLine(it,topic) }
        expect(lines.size>=5 && lines.toSet().size==lines.size)
        expect(lines.all { it.length in 24..196 })
    }
    expect(RavenSceneVoice.topicLine("UNKNOWN","BUILD")==null)
    expect(RavenSceneVoice.topicLine("KYU","private raw text")==null)
    println("PASS: $n rendered scene-voice and negative-control assertions")
}
