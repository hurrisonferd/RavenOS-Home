package com.iappyx.launcher.ravenos
fun main() {
    var count = 0
    fun expect(v: Boolean) { check(v); count++ }
    val p = RavenChibiPolicy()
    expect(!p.claim(100000, true)); p.arm(0); expect(p.due(0)); expect(p.claim(0, true)); p.arm(1000); expect(!p.due(1000))
    expect(!p.claim(29999, true)); expect(!p.claim(30000, false)); expect(p.claim(30000, true)); expect(!p.claim(30001, true)); expect(!p.claim(100, true)); expect(p.claim(60000, true))
    for (t in 0L..3200L) expect(RavenChibiPolicy.frame(t) in 0..15)
    expect(RavenChibiPolicy.frame(1599)==15); expect(RavenChibiPolicy.frame(1600)==0); expect(RavenChibiPolicy.frame(-1)==0)
    for (w in listOf(320,720,1080,2400)) for(h in listOf(320,720,1080,2400)) {
        val s=RavenChibiPolicy.size(w,h); expect(s in 1..minOf(w,h));
        for(x in listOf(0,w/2,w)) RavenChibiPolicy.target(x,w,h,s)?.let { (a,b)-> expect(a in 0..w-s && b in 0..h-s) }
    }
    expect(RavenChibiPolicy.target(0,100,100,80)==null)
    println("RavenChibiPolicy: $count checks passed")
}
