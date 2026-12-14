package com.iappyx.launcher.ravenos
import com.iappyx.launcher.ravenos.RavenKyuPacing.*
fun main() {
    var n=0; fun e(v:Boolean) { check(v) { "check ${n+1}" }; n++ }
    val p=RavenKyuPacing()
    e(p.mode(0)==Mode.SUPPRESSED); e(!p.claim(0,Extra.ROAM))
    p.observe(0,true,Attention.OPEN); e(p.mode(14999)==Mode.SETTLING); e(!p.permits(14999,Extra.ROAM))
    p.observe(10000,true,Attention.OPEN); e(p.mode(15000)==Mode.OPEN)
    e(p.claim(15000,Extra.ROAM)); e(!p.claim(15000,Extra.SPONTANEOUS)); e(!p.claim(44999,Extra.SPONTANEOUS))
    e(p.permits(45000,Extra.SPONTANEOUS)); e(!p.permits(45000,Extra.ROAM)); e(p.claim(60000,Extra.ROAM))
    e(p.mode(120000)==Mode.RESTING); e(!p.claim(120000,Extra.SPONTANEOUS)); p.touch(120000); e(p.mode(120000)==Mode.OPEN)
    p.observe(121000,true,Attention.ENGAGED); e(p.mode(135999)==Mode.SETTLING); e(p.mode(136000)==Mode.ATTENTIVE)
    e(!p.permits(211000,Extra.ROAM)); e(!p.claim(210999,Extra.SPONTANEOUS)); e(p.claim(211000,Extra.SPONTANEOUS))
    e(!p.claim(300999,Extra.SPONTANEOUS)); e(p.claim(301000,Extra.SPONTANEOUS)); p.observe(302000,true,Attention.REST)
    e(p.mode(302000)==Mode.RESTING); p.touch(302000); e(!p.permits(500000,Extra.ROAM))
    p.observe(303000,true,Attention.OPEN); e(p.mode(303000)==Mode.SETTLING); p.observe(100,false,Attention.OPEN); e(p.mode(303001)==Mode.SUPPRESSED)
    p.observe(200,true,Attention.OPEN); e(p.mode(303001)==Mode.SUPPRESSED); p.observe(304000,true,Attention.UNKNOWN); e(p.mode(999999)==Mode.SUPPRESSED)
    p.observe(305000,true,Attention.OPEN); e(!p.permits(304999,Extra.ROAM)); e(!p.claim(319999,Extra.ROAM)); e(!p.claim(320000,Extra.ROAM)); e(p.claim(331000,Extra.ROAM))
    p.observe(350000,false,Attention.OPEN); p.observe(349999,true,Attention.OPEN); e(p.mode(500000)==Mode.SUPPRESSED)
    p.observe(350001,true,Attention.OPEN); e(p.mode(350001)==Mode.SETTLING); e(!p.claim(365000,Extra.ROAM)); e(p.claim(376000,Extra.ROAM))
    // 15-minute fresh engaged observations do not reset dwell or produce roaming.
    val c=RavenKyuPacing(); var reactions=0
    for (t in 0L..900000L step 1000) { c.observe(t,true,Attention.ENGAGED);e(!c.permits(t,Extra.ROAM));if(c.claim(t,Extra.SPONTANEOUS))reactions++ }
    e(reactions==10)
    println("Kyu pacing PASS $n checks; engaged optional reactions=$reactions in 15min")
}
