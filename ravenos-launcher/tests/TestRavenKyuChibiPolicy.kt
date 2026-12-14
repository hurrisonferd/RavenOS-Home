package com.iappyx.launcher.ravenos
import com.iappyx.launcher.ravenos.RavenKyuChibiPolicy.*
fun main() {
    var n=0
    fun e(v:Boolean) { check(v) { "check ${n+1}" }; n++ }
    val all=Activity.values().toSet()
    val home=setOf(Activity.HOME)
    val cinema=setOf(Activity.CINEMA)
    val clips=listOf(Clip("hover",Pose.AIR,Pose.AIR,Kind.BASELINE,1600,all,true),
        Clip("stand",Pose.STAND,Pose.STAND,Kind.BASELINE,1600,home,true),
        Clip("land",Pose.AIR,Pose.STAND,Kind.TRANSITION,1600,home,true),
        Clip("takeoff",Pose.STAND,Pose.AIR,Kind.TRANSITION,1600,home,true),
        Clip("happy",Pose.STAND,Pose.STAND,Kind.REACTION,1600,home,true),
        Clip("stomp",Pose.STAND,Pose.STAND,Kind.REACTION,1600,home,true),
        Clip("unreviewed",Pose.AIR,Pose.CINEMA_AIR,Kind.TRANSITION,1600,cinema,false),
        Clip("bad",Pose.AIR,Pose.STAND,Kind.REACTION,1600,all,true))
    val p=RavenKyuChibiPolicy(clips)
    e(p.baseline()==null); e(!p.roam(0,true,true)); p.gate(true)
    e(p.baseline()?.id=="hover"); e(p.route(Pose.STAND)==null)
    p.observe(Activity.HOME,true,100,100); e(p.activity==Activity.HOME)
    e(p.route(Pose.STAND)?.map{it.id}==listOf("land")); e(p.route(Pose.CINEMA_AIR)==null)
    e(p.react(100,100,true,false)==null); e(p.transition("takeoff")==null)
    val land=p.transition("land")!!; e(p.transition("land")==null); e(p.complete(land.token)?.id=="stand")
    e(p.complete(land.token)==null); e(p.react(200,200,false,false)==null); e(p.react(200,200,true,true)==null)
    e(p.react(200,201,true,false)==null); e(p.react(6000,100,true,false)==null)
    val happy=p.react(201,201,true,false)!!; e(happy.clip.id=="happy"); e(p.complete(happy.token)?.id=="stand")
    e(p.react(202,201,true,false)==null); val stomp=p.react(202,202,false,false,true)!!; e(stomp.clip.id=="stomp")
    p.gesture(true); e(p.complete(stomp.token)==null); e(p.transition("takeoff")==null); e(!p.roam(30000,true,true)); p.gesture(false)
    val fly=p.transition("takeoff")!!; e(p.complete(fly.token)?.id=="hover")
    p.observe(Activity.CINEMA,true,300,300); e(p.activity==Activity.CINEMA); e(p.route(Pose.CINEMA_AIR)==null)
    p.observe(Activity.HOME,true,299,300); e(p.activity==Activity.CINEMA)
    p.expire(5301); e(p.activity==Activity.UNKNOWN)
    p.lock(Activity.MUSIC); p.observe(Activity.HOME,true,6000,6000); e(p.activity==Activity.MUSIC); p.expire(20000); e(p.activity==Activity.MUSIC)
    p.lock(null); e(p.activity==Activity.UNKNOWN); e(!p.roam(0,true,false)); e(!p.roam(0,false,true)); e(p.roam(0,true,true)); e(!p.roam(29999,true,true)); e(p.roam(30000,true,true))
    p.gate(false); e(p.baseline()==null); e(!p.roam(60000,true,true)); p.gate(true); e(p.activity==Activity.UNKNOWN); e(p.pose==Pose.AIR)
    val bounds=Rect(0,0,100,100); val ime=Rect(0,70,100,100); val office=Rect(40,0,60,30)
    fun s(x:Int,y:Int,a:Int,b:Int)=RavenKyuChibiPolicy.safePath(bounds,listOf(ime,office),10,x,y,a,b)
    e(s(0,40,90,40)); e(!s(0,10,90,10)); e(!s(0,60,0,61)); e(s(0,60,90,60)); e(!s(-1,40,90,40)); e(!s(0,40,91,40)); e(!s(0,40,Int.MAX_VALUE,40)); e(!RavenKyuChibiPolicy.safePath(bounds,emptyList(),0,0,0,0,0))
    val r=RavenKyuChibiPolicy(clips); r.gate(true); r.observe(Activity.HOME,true,0,0)
    val landing=r.transition("land")!!; r.complete(landing.token)
    e(r.spontaneous(0,true)==null); val first=r.spontaneous(0,false)!!; e(first.clip.id=="happy")
    e(r.spontaneous(30000,false)==null); r.complete(first.token); e(r.spontaneous(29999,false)==null)
    val second=r.spontaneous(30000,false)!!; e(second.clip.id=="stomp"); r.complete(second.token)
    e(r.beginRoam(0,true,bounds,emptyList(),10,0,40,listOf(90 to 40))==null)
    r.complete(r.transition("takeoff")!!.token)
    e(r.beginRoam(0,true,null,emptyList(),10,0,40,listOf(90 to 40))==null)
    e(r.beginRoam(0,true,bounds,null,10,0,40,listOf(90 to 40))==null)
    e(r.beginRoam(0,true,bounds,listOf(office),10,0,10,listOf(90 to 10))==null)
    val travel=r.beginRoam(0,true,bounds,listOf(ime,office),10,0,40,listOf(0 to 40,90 to 40))!!
    e(travel.x1==90); e(r.travelCurrent(travel.token)); e(r.route(Pose.STAND)==null); e(r.beginRoam(30000,true,bounds,emptyList(),10,0,40,listOf(90 to 40))==null)
    r.gesture(true); e(!r.travelCurrent(travel.token)); e(!r.finishTravel(travel.token)); r.gesture(false)
    e(r.beginRoam(29999,true,bounds,emptyList(),10,0,40,listOf(90 to 40))==null)
    val next=r.beginRoam(30000,true,bounds,emptyList(),10,0,40,listOf(90 to 40))!!
    e(r.finishTravel(next.token)); e(!r.finishTravel(next.token))
    val q=RavenKyuChibiPolicy(clips+Clip("celebrate",Pose.AIR,Pose.AIR,Kind.REACTION,1600,home,true,setOf("SUCCESS")))
    q.gate(true); q.observe(Activity.HOME,true,0,0)
    e(q.react(0,0,true,false,event="ERROR")==null); e(q.spontaneous(0,false)==null)
    val cue=q.react(1,1,true,false,event="SUCCESS")!!; e(cue.clip.id=="celebrate"); q.complete(cue.token)
    val interrupted=q.transition("land")!!; q.gesture(true); e(!q.poseKnown); e(q.baseline()==null); e(!q.restoreBaseline("hover")); q.gesture(false)
    e(q.route(Pose.STAND)==null); e(q.transition("land")==null); e(q.complete(interrupted.token)==null); e(!q.roam(0,true,true)); e(!q.restoreBaseline("unreviewed")); e(q.restoreBaseline("hover")); e(q.poseKnown); e(q.baseline()?.id=="hover")
    val motion=q.beginRoam(0,true,bounds,emptyList(),10,0,40,listOf(90 to 40))!!
    e(q.revalidateTravel(motion.token,bounds,emptyList(),10,20,40)); e(!q.revalidateTravel(motion.token,bounds,listOf(Rect(60,40,70,60)),10,20,40)); e(!q.travelCurrent(motion.token)); e(!q.finishTravel(motion.token))
    val motion2=q.beginRoam(30000,true,bounds,emptyList(),10,0,40,listOf(90 to 40))!!
    e(!q.revalidateTravel(motion2.token,null,emptyList(),10,20,40)); e(!q.travelCurrent(motion2.token))
    println("Chibi policy PASS $n checks")
}
