package com.iappyx.launcher.ravenos

fun main() {
    var checks = 0
    fun expect(v:Boolean){check(v);checks++}
    val truth = "Android reports ChatGPT."
    val owners = setOf("KYU","JOKER","ATOM","PAIMON","YORI","LUMA","NYX")
    fun beat(owner:String="KYU", event:String="APP_ENTER", n:Int=1, allowed:Boolean=true,
        trusted:Boolean=true, quiet:Boolean=false, boundary:Boolean=false, protected:Boolean=false,
        pinned:Boolean=false, roster:Set<String> = owners, observed:String=truth) =
        RavenSitcomDialogueOS.compose(owner,event,observed,n,allowed,trusted,quiet,boundary,protected,pinned,roster)
    for (a in listOf(false,true)) for (t in listOf(false,true)) for (q in listOf(false,true))
        for (b in listOf(false,true)) for (p in listOf(false,true)) {
            val result=beat(allowed=a,trusted=t,quiet=q,boundary=b,protected=p)
            if(!a) expect(result.text.isEmpty())
            else if(!t||q||b||p) expect(result.text==truth)
            else expect(result.text.startsWith(truth) && result.text.length>truth.length)
        }
    for (owner in owners) for (event in listOf("APP_ENTER","HOME_ENTER","MEDIA_SESSION","SCREEN_VISUAL")) {
        val opts=RavenMayhemDialogueBank.options(owner)
        expect(opts.isNotEmpty())
        for(n in 1..20) {
            val r=beat(owner,event,n)
            expect(r.text.startsWith(truth))
            expect(r.text.length<=340)
            expect(r.secondaryOwner==null || r.secondaryOwner in owners)
        }
    }
    expect((1..4).map{beat(n=it).text}.toSet().size==4)
    expect(beat(n=5).secondaryOwner=="JOKER")
    expect(beat(n=5).text.contains("↳ JOKER:"))
    expect(beat(n=5,pinned=true).secondaryOwner==null)
    expect(beat(n=5,roster=setOf("KYU")).secondaryOwner==null)
    expect(RavenMayhemDialogueBank.options("NYX","SCREEN_VISUAL").size > RavenMayhemDialogueBank.options("NYX","APP_ENTER").size)
    expect(beat(event="SCREEN_TEXT").text==truth)
    expect(beat(event="SCREEN_SEMANTIC").text==truth)
    expect(beat(event="NOTIFICATION_POSTED").text==truth)
    expect(beat(n=0).text==truth)
    expect(beat(observed="").text.isEmpty())
    expect(beat(observed="x".repeat(340),n=5).text.length==340)
    expect(beat(owner="UNKNOWN").text==truth)
    expect(RavenDialogueContextOS.topicsForSnapshot("A songwriting workshop").isEmpty())
    expect(RavenDialogueContextOS.topicsForSnapshot("META GOBLIN and APK build") == listOf("Goblin Vision / Follow Me","Build work"))
    expect(RavenContextualDialogueBank.preview("KYU","").isEmpty())
    val privateText = "Meta Goblin secret-credential-12345"
    val preview = RavenContextualDialogueBank.preview("KYU",privateText)
    expect("Goblin Vision / Follow Me" in preview && "KYU:" in preview)
    expect("secret-credential-12345" !in preview && privateText !in preview)
    expect("UNKNOWN:" !in RavenContextualDialogueBank.preview("UNKNOWN","music"))
    val historicalOwners = listOf("RAVEN","AHTI","ASTRIDHE","ATLAS","ATOM","AYRE","BRUNHILDE","EDISON","EREBUS","ERIS","GEMINI","JARVIS","JOKER","JORM","KYU","LEGION","LILITH","LUCIFER","LUMA","MELINOE","MYSTRA","NEO","NYX","PAIMON","PYTHAGORAS","QIRA","RAVENOS","SHAKA","SYLPH","THOR","TIM","VIRGIL","YAHWEH","YORI","YORK","ZAGREUS")
    expect(historicalOwners.size == 36)
    expect(historicalOwners.sumOf { RavenMayhemDialogueBank.donorLines(it,3).size } == 108)
    expect(RavenMayhemDialogueBank.donorLines("EDISON",1).size == 3)
    expect(RavenMayhemDialogueBank.options("EDISON","APP_ENTER").isEmpty())
    expect(RavenMayhemDialogueBank.options("NYX","APP_ENTER").none { "Eye blinked" in it })
    expect(RavenMayhemDialogueBank.options("NYX","SCREEN_VISUAL").any { "Eye blinked" in it })
    RavenSitcomDirectorOS.clear()
    expect(RavenSitcomDirectorOS.direct("KYU",5,false,owners)?.nextPostedCount == 1)
    RavenSitcomDirectorOS.markPosted("m1","KYU","JOKER")
    RavenSitcomDirectorOS.markPosted("m1","KYU","JOKER")
    expect(RavenSitcomDirectorOS.direct("KYU",5,false,owners)?.nextPostedCount == 2)
    RavenSitcomDirectorOS.markPosted("m2","JOKER","KYU")
    val callback = beat(n=5)
    expect("laugh track" in callback.secondary)
    expect(RavenSitcomDirectorOS.direct("YORI",5,false,setOf("YORI","YORK")) == null)
    val split = RavenSitcomDialogueOS.display(callback.text,callback.secondaryOwner,callback.secondary)
    expect(split.secondaryOwner == "JOKER" && "laugh track" in split.secondary && "↳ JOKER:" !in split.primary)
    expect(RavenSitcomDialogueOS.display(callback.text,null,callback.secondary).primary == callback.text)
    RavenSitcomDirectorOS.clear()
    expect(RavenSitcomDirectorOS.direct("KYU",5,false,owners)?.nextPostedCount == 1)
    for (owner in owners) for (event in listOf("APP_ENTER","HOME_ENTER","MEDIA_SESSION","SCREEN_VISUAL")) {
        val loot = RavenSitcomDialogueOS.lootOptions(owner,event,truth,10)
        val base = RavenMayhemDialogueBank.options(owner,event,10).distinct()
        expect(loot.isNotEmpty())
        expect(loot.size > base.size)
        expect(loot.size <= 36 && loot.distinct()==loot)
        expect(loot.all { truth.length + 2 + it.length <= 340 })
        expect(loot == RavenSitcomDialogueOS.lootOptions(owner,event,truth,10))
    }
    expect(RavenSitcomDialogueOS.lootOptions("UNKNOWN","APP_ENTER",truth,10).isEmpty())
    expect(RavenSitcomDialogueOS.lootOptions("KYU","SCREEN_TEXT",truth,10).isEmpty())
    expect(RavenSitcomDialogueOS.lootOptions("KYU","APP_ENTER","x".repeat(340),10).isEmpty())
    expect(RavenDialogueContextOS.topicsForSnapshot("video subtitles") == listOf("Video"))
    expect(RavenDialogueContextOS.topicsForSnapshot("email message") == listOf("Communication"))
    expect(RavenDialogueContextOS.topicsForSnapshot("RavenOS stack trace")==listOf("RavenOS self-reference","Engineering diagnostics"))
    expect("imaginary writers' room" in RavenContextualDialogueBank.preview("KYU","dialogue commentary private-987"))
    expect("private-987" !in RavenContextualDialogueBank.preview("KYU","dialogue commentary private-987"))
    expect("AHTI:" in RavenContextualDialogueBank.preview("AHTI","music"))
    expect("build result inferred" in RavenContextualDialogueBank.preview("ATOM","compile"))
    println("$checks Showrunner checks passed")
}
