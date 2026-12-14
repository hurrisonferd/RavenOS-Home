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
    RavenSitcomDirectorOS.clear()
    val deckKey = "SYSTEM_DECK_OPENED"
    for ((raw, admitted) in listOf("SYSTEM_DECK" to deckKey, "HOME" to "HOME_ENTER", "FOREGROUND_APP" to "APP_ENTER")) {
        RavenSitcomDirectorOS.markScenePosted("rejected-$raw","ATOM",raw)
        expect(RavenSitcomDirectorOS.motifCount("ATOM",admitted)==0)
        repeat(2) { RavenSitcomDirectorOS.markScenePosted("accepted-$raw","ATOM",admitted) }
        expect(RavenSitcomDirectorOS.motifCount("ATOM",admitted)==1)
        expect(RavenSitcomDirectorOS.motifCount("EDISON",admitted)==0)
    }
    repeat(30) { RavenSitcomDirectorOS.markScenePosted("other-$it","KYU","MEDIA_SESSION") }
    expect(RavenSitcomDirectorOS.motifCount("ATOM",deckKey)==0)
    // Dynamic admitted scenes settle only on actual posts and retain no title text.
    RavenSitcomDirectorOS.clear()
    val sceneOwners = setOf("KYU","JOKER","PAIMON","ATOM","YORI","LUMA","NYX","SYLPH","LILITH")
    val scene = "The player chose a named track."
    fun dynamic(quiet:Boolean=false,boundary:Boolean=false,pinned:Boolean=false) =
        RavenSitcomDialogueOS.composeScene("KYU","MEDIA_SESSION",scene,true,true,quiet,boundary,false,pinned,sceneOwners)
    check(dynamic().text==scene)
    check(RavenSitcomDirectorOS.motifCount("KYU","MEDIA_SESSION")==0)
    RavenSitcomDirectorOS.markScenePosted("s1","KYU","MEDIA_SESSION")
    RavenSitcomDirectorOS.markScenePosted("s1","KYU","MEDIA_SESSION")
    check(RavenSitcomDirectorOS.motifCount("KYU","MEDIA_SESSION")==1)
    RavenSitcomDirectorOS.markScenePosted("s2","KYU","MEDIA_SESSION")
    check(dynamic().text.contains("escaped HR"))
    check(dynamic(quiet=true).text==scene && dynamic(boundary=true).text==scene)
    check(dynamic().gene.isBlank() && dynamic().receiver.isBlank())
    RavenSitcomDirectorOS.markScenePosted("s3","KYU","MEDIA_SESSION")
    RavenSitcomDirectorOS.markScenePosted("s4","KYU","MEDIA_SESSION")
    val pair = dynamic()
    check(pair.secondaryOwner=="JOKER" && pair.secondary.contains("entrance music"))
    check(RavenSitcomDialogueOS.display(pair.text,pair.secondaryOwner,pair.secondary).primary==scene)
    check(dynamic(pinned=true).secondaryOwner==null)
    check(RavenSitcomDirectorOS.memorySizes()[0]==0)
    repeat(31) { RavenSitcomDirectorOS.markScenePosted("next-$it","ATOM","APP_ENTER") }
    check(RavenSitcomDirectorOS.motifCount("KYU","MEDIA_SESSION")==0)
    RavenSitcomDirectorOS.clear()
    println("PASS: 11 dynamic scene callback/chemistry assertions")
    RavenSitcomDirectorOS.clear()
    val feedbackOptions = listOf("first" to "first joke","second" to "second joke")
    check(!RavenSitcomDirectorOS.ratePosted("unposted",RavenSitcomDirectorOS.Feedback.WRONG))
    RavenSitcomDirectorOS.markGenePosted("rated-1","KYU","APP_ENTER","first","first joke")
    check(RavenSitcomDirectorOS.feedbackAvailable("rated-1"))
    check(RavenSitcomDirectorOS.ratePosted("rated-1",RavenSitcomDirectorOS.Feedback.WRONG))
    check(!RavenSitcomDirectorOS.ratePosted("rated-1",RavenSitcomDirectorOS.Feedback.LAUGH))
    check(RavenSitcomDirectorOS.chooseGene("KYU","APP_ENTER",1,feedbackOptions)==feedbackOptions[1])
    check(RavenSitcomDirectorOS.chooseGene("KYU","APP_ENTER",1,listOf(feedbackOptions[0]))==null)
    check(RavenSitcomDirectorOS.chooseGene("NYX","APP_ENTER",1,listOf(feedbackOptions[0]))!=null)
    RavenSitcomDirectorOS.markScenePosted("rated-2","KYU","MEDIA_SESSION")
    check(RavenSitcomDirectorOS.ratePosted("rated-2",RavenSitcomDirectorOS.Feedback.ANNOYING))
    check(!RavenSitcomDirectorOS.sceneComedyAllowed("KYU","MEDIA_SESSION"))
    check(RavenSitcomDirectorOS.sceneComedyAllowed("KYU","APP_ENTER"))
    repeat(7) { RavenSitcomDirectorOS.markScenePosted("wait-$it","ATOM","HOME_ENTER") }
    check(!RavenSitcomDirectorOS.sceneComedyAllowed("KYU","MEDIA_SESSION"))
    RavenSitcomDirectorOS.markScenePosted("wait-8","ATOM","HOME_ENTER")
    check(RavenSitcomDirectorOS.sceneComedyAllowed("KYU","MEDIA_SESSION"))
    check(RavenSitcomDirectorOS.feedbackSize()==2)
    RavenSitcomDirectorOS.clear()
    check(RavenSitcomDirectorOS.feedbackSize()==0)
    println("PASS: 14 posted feedback and retirement assertions")
    RavenSitcomDirectorOS.clear()
    val phases = RavenSitcomDirectorOS.ArcPhase.values().toList()
    val episodeEvent="MEDIA_SESSION"
    val episodeTruth="The player reported a track."
    fun episodePost(i:Int,spoken:String=episodeTruth) =
        RavenSitcomDirectorOS.settleEpisode("ep-$i","KYU",episodeEvent,3,i>1,spoken)
    check(RavenSitcomDirectorOS.pendingEpisodeCallback("KYU",episodeEvent).isEmpty())
    check(RavenSitcomDirectorOS.arcPhase("KYU",episodeEvent)==null)
    for(i in 1..9) {
        episodePost(i)
        episodePost(i)
        check(RavenSitcomDirectorOS.arcPhase("KYU",episodeEvent)==phases[i-1])
        check(RavenSitcomDirectorOS.episodeSizes()[2]==i)
        if(i==4) {
            val debt=RavenSitcomDirectorOS.pendingEpisodeCallback("KYU",episodeEvent)
            check(debt.isNotBlank())
            val proposed=RavenSitcomDialogueOS.composeScene("KYU",episodeEvent,episodeTruth,
                true,true,false,false,false,false,sceneOwners)
            check(proposed.text.contains(debt))
            check(RavenSitcomDirectorOS.pendingEpisodeCallback("KYU",episodeEvent)==debt)
            check(RavenSitcomDialogueOS.composeScene("KYU",episodeEvent,episodeTruth,
                true,true,true,false,false,false,sceneOwners).text==episodeTruth)
        }
    }
    check(RavenSitcomDirectorOS.pendingEpisodeCallback("KYU",episodeEvent).isEmpty())
    RavenSitcomDirectorOS.clear()
    repeat(4){episodePost(it+1)}
    val owed=RavenSitcomDirectorOS.pendingEpisodeCallback("KYU",episodeEvent)
    check(owed.isNotBlank())
    episodePost(5,episodeTruth+" "+owed)
    // A new chaos-peak debt may be created after paying the earlier bit-lock debt.
    check(RavenSitcomDirectorOS.episodeSizes()[1]<=1)
    repeat(200){ RavenSitcomDirectorOS.settleEpisode("bounded-$it","OWNER-"+it,
        "APP_ENTER",2,true,"admitted beat") }
    check(RavenSitcomDirectorOS.episodeSizes().zip(listOf(12,8,64,96)).all{it.first<=it.second})
    check(RavenSitcomDirectorOS.episodeSummary()?.contains("The Scene Change Incident")==true)
    RavenSitcomDirectorOS.clear()
    check(RavenSitcomDirectorOS.episodeSizes()==listOf(0,0,0,0))
    println("PASS: nine-phase posted episode, debt and bounded-state checks")
    println("$checks Showrunner checks passed")
}
