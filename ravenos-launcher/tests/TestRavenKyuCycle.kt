package com.iappyx.launcher.ravenos
fun main() {
    var n = 0
    fun expect(v:Boolean) { check(v) { "check ${n+1}" }; n++ }
    val loop = RavenKyuCycle.LOOP
    val idle = RavenKyuCycle.IDLE
    val music = RavenKyuCycle.MUSIC
    val c = RavenKyuCycle()
    expect(RavenKyuCycle.clips.toSet().size == 30)
    expect((1..30).map { c.tap(it.toLong()) }.toSet()==RavenKyuCycle.clips.toSet())
    for (t in 0L until loop*4 step 40) {
        expect(RavenKyuCycle.frame(t)==RavenKyuCycle.frame(t+loop))
        expect(RavenKyuCycle.frame(t) in 0..15)
    }
    expect(RavenKyuCycle.frame(loop-1)==15 && RavenKyuCycle.frame(loop)==0)
    fun cue(x:RavenKyuCycle,t:Long,event:String="SYSTEM_DECK_OPENED",tags:Set<String> = emptySet(),
            burst:Boolean=false,trusted:Boolean=true,quiet:Boolean=false,spoken:Boolean=true) =
        x.cue(t,event,tags,"IDLE",burst,trusted,quiet,spoken)
    val routes = mapOf("HOME_ENTER" to 5502, "APP_ENTER" to 5509, "SYSTEM_DECK_OPENED" to 5518,
                       "APP_UNIVERSE_OPENED" to 5498, "SEARCH_OPENED" to 5505)
    for ((key,id) in routes) {
        val x = RavenKyuCycle()
        expect(cue(x,0,key,quiet=true)==null)
        expect(cue(x,0,key,trusted=false)==null)
        expect(cue(x,0,key,spoken=false)==null)
        expect(cue(x,0,key,setOf("BOUNDARY"))==null)
        expect(cue(x,0,key)==id)
        expect(x.tick(loop-1,false)==null)
        expect(x.tick(loop,false)==idle)
        expect(cue(x,9999,key)==null)
        expect(cue(x,10000,key)==id)
    }
    expect(cue(RavenKyuCycle(),0,"APP_ENTER",burst=true)==5522)
    expect(cue(RavenKyuCycle(),0,tags=setOf("SUCCESS"))==5523)
    expect(cue(RavenKyuCycle(),0,tags=setOf("ERROR"))==5504)
    expect(cue(RavenKyuCycle(),0,"UNKNOWN")==null)
    val m = RavenKyuCycle()
    expect(m.tick(0,true)==music)
    expect(m.tick(160,true)==null)
    expect(m.tick(320,false)==idle)
    expect(m.tick(480,true)==music)
    val picked=m.tap(640)
    expect(picked!=idle && cue(m,700)==null && m.waiting(800)==null)
    expect(m.tick(960,true)==null)
    expect(m.tick(640+2*loop,false)==idle)
    val w=RavenKyuCycle()
    expect(w.waiting(0)==5507)
    expect(w.ready(500)==idle)
    expect(w.ready(600)==null)
    val a=RavenKyuCycle()
    val clips=(0L..loop*80 step 160).mapNotNull { a.tick(it,false) }
    expect(clips.first()==idle && clips.toSet().size>=12)
    expect(clips.zipWithNext().all { (a,b) -> a!=b && (a==idle || b==idle) })
    expect(clips.all { it in RavenKyuCycle.clips })
    println("Kyu cycle PASS $n checks")
}
