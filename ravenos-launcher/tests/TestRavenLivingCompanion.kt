package com.iappyx.launcher.ravenos

fun main() {
    var checks = 0
    fun expect(value:Boolean) { check(value); checks++ }
    val owners=listOf("KYU","PAIMON","ATOM","YORI","SYLPH","NYX","LUMA","QIRA","JOKER")
    val events=listOf("APP_ENTER","HOME_ENTER","MEDIA_SESSION","SCREEN_VISUAL")
    val roster=owners.toSet()
    val truth="Admitted synthetic fact."
    fun beat(owner:String,event:String,n:Int,allowed:Boolean=true,quiet:Boolean=false,
        boundary:Boolean=false,protected:Boolean=false) =
        RavenSitcomDialogueOS.compose(owner,event,truth,n,allowed,true,quiet,boundary,protected,false,roster)
    RavenSitcomDirectorOS.clear()
    val first=beat("KYU","APP_ENTER",1)
    expect(first.gene.isNotBlank())
    expect(beat("KYU","APP_ENTER",1)==first)
    expect(RavenSitcomDirectorOS.motifCount("KYU","APP_ENTER")==0)
    RavenSitcomDirectorOS.markGenePosted("first","KYU","APP_ENTER",first.receiver,first.gene)
    RavenSitcomDirectorOS.markGenePosted("first","KYU","APP_ENTER",first.receiver,first.gene)
    expect(RavenSitcomDirectorOS.motifCount("KYU","APP_ENTER")==1)
    val second=beat("KYU","APP_ENTER",1)
    expect(second.gene!=first.gene && second.receiver!=first.receiver)
    expect(RavenSitcomDirectorOS.callback("KYU","APP_ENTER").isEmpty())
    RavenSitcomDirectorOS.markGenePosted("second","KYU","APP_ENTER",second.receiver,second.gene)
    expect("recurring character" in RavenSitcomDirectorOS.callback("KYU","APP_ENTER"))
    expect(RavenSitcomDirectorOS.callback("KYU","HOME_ENTER").isEmpty())
    val state=RavenSitcomDirectorOS.memorySizes()
    expect(beat("KYU","APP_ENTER",3,false).text.isEmpty())
    expect(beat("KYU","APP_ENTER",3,quiet=true).text==truth)
    expect(beat("KYU","APP_ENTER",3,boundary=true).gene.isEmpty())
    expect(beat("KYU","APP_ENTER",3,protected=true).gene.isEmpty())
    expect(state==RavenSitcomDirectorOS.memorySizes())
    expect(!RavenOrbPresentation.ambientGapAllows(10000,19999))
    expect(RavenOrbPresentation.ambientGapAllows(10000,20000))
    expect(!RavenOrbPresentation.ambientGapAllows(10000,9999))
    // V15 template fatigue, bounded cast preference and expired fictional threads.
    RavenSitcomDirectorOS.clear()
    RavenSitcomDirectorOS.markGenePosted("template","KYU","APP_ENTER","Scene 1.","Scene 1.")
    expect(RavenSitcomDirectorOS.chooseGene("KYU","APP_ENTER",1,listOf("Scene 2." to "Scene 2.","Different joke." to "Different joke."))?.second=="Different joke.")
    RavenSitcomDirectorOS.markCastPosted("cast1","KYU")
    RavenSitcomDirectorOS.markCastPosted("cast1","KYU")
    expect(RavenSitcomDirectorOS.chooseCast(listOf("KYU","ATOM"),0)=="ATOM")
    expect(RavenSitcomDirectorOS.chooseCast(listOf("KYU"),0)=="KYU")
    expect(RavenSitcomDirectorOS.chooseCast(emptyList(),0)==null)
    for(i in 1..30) RavenSitcomDirectorOS.markGenePosted("expiry"+i,"ATOM","HOME_ENTER","Other joke.","Other joke.")
    expect(RavenSitcomDirectorOS.motifCount("KYU","APP_ENTER")==0)
    expect(RavenSitcomDirectorOS.callback("KYU","APP_ENTER").isEmpty())
    RavenSitcomDirectorOS.clear()
    val context=android.content.Context()
    val mode=RavenHauntMode.APOCALYPSE
    fun marker(id:String,at:Long,key:String="APP_ENTER") =
        RavenMarkerBus.Marker(id,key,"fixture-$id",at,9,emptySet())
    val complex=RavenComplexEventOS.Result(1,emptySet())
    var notifications=0
    fun post(m:RavenMarkerBus.Marker,at:Long=m.at,ambient:Boolean=true,
        generation:Long=RavenInterruptibilityOS.sessionQuietGeneration()) =
        RavenInterruptibilityOS.postOnce(context,m,generation,at,ambient,ambient){notifications++}
    expect(post(marker("a",10000)))
    expect(!RavenInterruptibilityOS.allow(context,marker("early",19999),complex,mode,false))
    expect(!post(marker("early",19999)))
    expect(post(marker("neutral",15000),ambient=false))
    expect(post(marker("b",20000)))
    expect(!post(marker("b",30000)))
    expect(!post(marker("backward",19000)))
    val generation=RavenInterruptibilityOS.sessionQuietGeneration()
    val lease=RavenInterruptibilityOS.beginSessionQuiet()
    expect(!post(marker("quiet",30000),generation=generation))
    RavenInterruptibilityOS.endSessionQuiet(lease)
    expect(!post(marker("stale-generation",30000),generation=generation))
    expect(post(marker("after-quiet",30000)))
    expect(notifications==4)
    expect(!post(marker("expired",30000),at=40001))
    RavenInterruptibilityOS.clear(context)
    RavenSitcomDirectorOS.clear()
    val counts=mutableMapOf<Pair<String,String>,Int>()
    val used=mutableSetOf<String>()
    val speakers=mutableSetOf<String>()
    var posts=0; var pairs=0; var callbacks=0; var repeated=0
    var last=0L; var previousGene=""
    // 1,800 synthetic opportunities, two seconds apart, 60 minutes of logical time.
    for(i in 1..1800) {
        val now=i*2000L
        val event=if(i<=60) "APP_ENTER" else events[(i / 11)%events.size]
        val domain=when(event){
            "APP_ENTER"->listOf("KYU","ATOM","PAIMON")
            "HOME_ENTER"->listOf("LUMA","NYX","QIRA")
            "MEDIA_SESSION"->listOf("YORI","SYLPH","LUMA")
            else->listOf("JOKER","NYX","PAIMON")
        }
        val owner=if(i<=60) "KYU" else RavenSitcomDirectorOS.chooseCast(if(i%3==0)owners else domain,i)!!
        val k=owner to event
        val n=(counts[k]?:0)+1
        counts[k]=n
        val quiet=i%17==0; val boundary=i%23==0; val protected=i%29==0
        val m=marker("m"+i,now,event)
        val accepted=RavenInterruptibilityOS.allow(context,m,RavenComplexEventOS.Result(n,emptySet()),mode,quiet)
        val before=RavenSitcomDirectorOS.memorySizes()
        val result=beat(owner,event,n,accepted,quiet,boundary,protected)
        expect(result.text.isEmpty() || result.text.startsWith(truth))
        expect(result.text.length<=340)
        expect(result.secondaryOwner==null || (result.secondaryOwner in roster && result.secondaryOwner!=owner))
        expect(before==RavenSitcomDirectorOS.memorySizes())
        if (!accepted || quiet || boundary || protected || result.gene.isBlank()) continue
        expect(post(m))
        if(last!=0L) expect(now-last>=10000L)
        if(result.gene==previousGene) repeated++
        previousGene=result.gene
        val callback=RavenSitcomDirectorOS.callback(owner,event)
        if(callback.isNotBlank() && result.text.contains(callback)) callbacks++
        RavenSitcomDirectorOS.markGenePosted("m"+i,owner,event,result.receiver,result.gene)
        if(result.secondaryOwner!=null) { RavenSitcomDirectorOS.markPosted("m"+i,owner,result.secondaryOwner); pairs++ }
        RavenSitcomDirectorOS.markCastPosted("m"+i,owner)
        used.add(result.gene); speakers.add(owner); posts++; last=now
        val sizes=RavenSitcomDirectorOS.memorySizes()
        expect(sizes[0]<=24 && sizes[1]<=96 && sizes[2]<=64 && sizes[3]<=64 && sizes[4]<=96 && sizes[5]<=24 && sizes[6]<=96)
    }
    expect(posts in 200..360)
    expect(speakers.size==owners.size)
    expect(used.size>=40)
    expect(repeated<posts/10)
    expect(pairs>0)
    expect(callbacks>0)
    println("PASS: $checks checks; synthetic session 1800 opportunities / $posts posted / ${used.size} unique genes / $repeated adjacent repeats / ${speakers.size} speakers / $pairs pairs / $callbacks rendered motif callbacks; state ${RavenSitcomDirectorOS.memorySizes()}")
    RavenSitcomDirectorOS.clear()
    expect(RavenSitcomDirectorOS.memorySizes().all { it==0 })
}
