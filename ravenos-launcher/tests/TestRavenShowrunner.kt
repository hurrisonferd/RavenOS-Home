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
    println("$checks Showrunner checks passed")
}
