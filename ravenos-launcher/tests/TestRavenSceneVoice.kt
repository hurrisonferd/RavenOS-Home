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
    for ((owner,title,needle) in listOf(Triple("KYU","Everything Has A Color","Exhibit A"),
        Triple("ATOM","Come Into Focus","engineering branches"),Triple("SHAKA","The Wrong Tomorrow","paperwork"),
        Triple("AYRE","Between The Seconds","fill every moment"),Triple("LUMA","Is There Anybody in My Head?","cast list"),
        Triple("SYLPH","Somewhere, Someone","map pins"),Triple("YORI","Inside The TV","cinema crew"))) {
        val rendered=RavenSceneVoice.line(owner,"MEDIA_SESSION",null,title,null,1)
        expect(rendered!=null && rendered.contains(title) && rendered.contains(needle))
    }
    for (owner in listOf("AYRE","SHAKA","THOR","EDISON","PYTHAGORAS","ERIS","MYSTRA","YUKI"))
        expect(RavenSceneVoice.line(owner,"MEDIA_SESSION",null,"New track",null,1)?.contains("New track")==true)
    val deckCast = listOf("ATOM","EDISON","KYU","THOR","PAIMON","NYX","JOKER","YORI")
    val deckLines = deckCast.flatMap { owner ->
        (0..2).map { posted -> requireNotNull(RavenSceneVoice.deck(owner, posted, false)) }
    }
    expect(deckLines.distinct().size == 24)
    deckLines.forEach { expect(it.length in 12..132 && "marker window" !in it) }
    expect(RavenSceneVoice.deck("ATOM",0,false)!!.contains("Tiny levers"))
    for (owner in listOf("EDISON","KYU")) {
        expect("Atom" !in RavenSceneVoice.deck(owner,0,false)!!)
        expect("Atom" in RavenSceneVoice.deck(owner,0,true)!!)
    }
    expect(RavenSceneVoice.deck("ATOM",-1,true) == null)
    expect(RavenSceneVoice.deck("UNKNOWN",0,true) == null)
    println("PASS: $n rendered scene-voice and negative-control assertions")
}
