#!/usr/bin/env python3
"""Run bounded recurrence, callback, and interruption JVM checks using real Kotlin owners.
Synthetic marker/context doubles only; no Android, capture, or real-device proof.
"""
from pathlib import Path
import subprocess
import tempfile
import sys

base = Path(__file__).resolve().parent / "iappyx-overlay/src/launcher/app/src/main/java/com/iappyx/launcher/ravenos"
if len(sys.argv) > 1:
    base = Path(sys.argv[1])
base = base.resolve()
context = """package android.content
class Context {
 val applicationContext get() = this
 fun getSharedPreferences(name:String,mode:Int)=Prefs()
 companion object { const val MODE_PRIVATE=0 }
}
class Prefs { fun getLong(key:String,default:Long)=default; fun getString(key:String,default:String)=default; fun putLong(key:String,value:Long)=this; fun putString(key:String,value:String)=this; fun getInt(key:String,default:Int)=default; fun edit()=this; fun putInt(key:String,value:Int)=this; fun clear()=this; fun apply(){} }
"""
stub = """package com.iappyx.launcher.ravenos
import android.content.Context
object RavenMarkerBus {
 data class Marker(val id:String,val key:String,val detail:String,val source:String,val at:Long,val salience:Int=0,val tags:Set<String> = emptySet())
 var events:List<Marker> = emptyList()
 fun recent(context:Context,limit:Int):List<Marker> = events.takeLast(limit)
 fun admit(context:Context,marker:Marker,now:Long):RavenComplexEventOS.Result = error("Fixture tests analyzeRecent directly; real admission tested separately")
}
object RavenScreenWatchService {
 fun isActive(context:Context)=false
 fun latestMotion(context:Context):Int?=null
}
"""
recurrence = r'''
package com.iappyx.launcher.ravenos
import android.content.Context
fun main(){
 val now=100000L; val ctx=Context(); var id=0;var n=0
 fun m(key:String="APP_ENTER",pkg:String="com.alpha",age:Long=0,tags:Set<String> = emptySet(),source:String="fixture")=RavenMarkerBus.Marker((id++).toString(),key,"package:$pkg",source,now-age,2,tags)
 fun app(pkg:String,age:Long=0)=m(pkg=pkg,age=age)
 fun result(vararg events:RavenMarkerBus.Marker):RavenComplexEventOS.Result { RavenComplexEventOS.clear(ctx);return RavenComplexEventOS.analyzeRecent(events.toList(),events.last(),now) }
 fun test(name:String,yes:Boolean){check(yes){name};n++}
 val a=app("com.alpha",4000);val b=app("com.beta",3000);val c=app("com.alpha",2000);val d=app("com.beta",1000);val e=app("com.alpha")
 test("first observation",result(e).occurrence==1)
 test("two genuine visits",result(a,b,c).occurrence==2)
 val loop=result(a,b,c,d,e);test("three visits",loop.occurrence==3);test("return loop", "RETURN_LOOP" in loop.tags);test("shared switch count",loop.recentSwitches==4);test("switch burst", "APP_SWITCH_BURST" in loop.tags)
 test("same package callbacks rejected",result(a,c,e).occurrence==0)
 test("window duplicates",result(a,m("WINDOW_CHANGE",age=2000),e).occurrence==0)
 test("old callbacks expire",result(app("com.alpha",60001),e).occurrence==1)
 test("future marker rejected",result(app("com.alpha",-1)).occurrence==0)
 test("stale current rejected",result(app("com.alpha",5001)).occurrence==0)
 test("admission boundary",result(app("com.alpha",5000)).occurrence==1)
 test("replay duplicate ID",result(e,e).occurrence==0)
 RavenComplexEventOS.clear(ctx);test("first admission",RavenComplexEventOS.analyzeRecent(listOf(e),e,now).occurrence==1);test("same current replay",RavenComplexEventOS.analyzeRecent(listOf(e),e,now).occurrence==0)
 RavenComplexEventOS.clear(ctx);test("not ring tail",RavenComplexEventOS.analyzeRecent(listOf(a,b),a,now).occurrence==0)
 test("out of order",result(b,a,e).occurrence==0)
 test("blank id",result(e.copy(id="")).occurrence==0)
 test("missing package",result(e.copy(detail="app:Alpha")).occurrence==0)
 test("ambiguous package",result(e.copy(detail="package:com.alpha|package:com.beta")).occurrence==0)
 val off=m("DEVICE",age=1000).copy(detail="screen:off");test("screen off",result(a,off,e).occurrence==0)
 val on=m("DEVICE",age=500).copy(detail="screen:on");test("screen on new visit",result(a,off,on,e).occurrence==2)
 val error=m("BUILD_FAILED",age=1000,tags=setOf("ERROR"));val recovery=m("BUILD_RECOVERED",tags=setOf("RECOVERY"))
 test("related recovery", "RECOVERY_ARC" in result(error,recovery).tags)
 test("unrelated package", "RECOVERY_ARC" !in result(error,recovery.copy(detail="package:com.beta")).tags)
 test("unrelated source", "RECOVERY_ARC" !in result(error,recovery.copy(source="other")).tags)
 test("old error", "RECOVERY_ARC" !in result(error.copy(at=now-60001),recovery).tags)
 test("future error", "RECOVERY_ARC" !in result(error.copy(at=now+1),recovery).tags)
 test("same timestamp error", "RECOVERY_ARC" !in result(error.copy(at=now),recovery).tags)
 test("attention not error", "RECOVERY_ARC" !in result(error.copy(tags=setOf("ATTENTION")),recovery).tags)
 test("no package recovery", "RECOVERY_ARC" !in result(error,recovery.copy(detail="recovered")).tags)
 val generic=m("NOTIFICATION_POSTED",age=1000);val g=m("NOTIFICATION_POSTED");test("generic recurrence",result(generic,g).occurrence==2)
 test("generic not return", "RETURN_LOOP" !in result(generic,generic.copy(id="other",at=now-500),g).tags)
 test("cross source not recurrence",result(generic.copy(source="other"),g).occurrence==1)
 test("bounded ring",result(*(List(70){m("NOTIFICATION_POSTED",age=70L-it)}+g).toTypedArray()).occurrence==64)
 for (key in listOf("FOREGROUND_UNAVAILABLE", "USER_PRESENT")) {
  val gap=m(key,age=500)
  val after=result(a,b,c,d,gap,e)
  test("$key resets observed visits",after.occurrence==1)
  test("$key cannot earn return loop", "RETURN_LOOP" !in after.tags)
 }
 println("$n recurrence checks passed")
 val events=List(64){m("NOTIFICATION_POSTED",age=64L-it)}
 repeat(1000){RavenComplexEventOS.clear(ctx);RavenComplexEventOS.analyzeRecent(events,events.last(),now)}
 val start=System.nanoTime();repeat(5000){RavenComplexEventOS.clear(ctx);RavenComplexEventOS.analyzeRecent(events,events.last(),now)};println("mean host us="+(System.nanoTime()-start)/5000.0/1000)
}
'''
interrupt = r'''
package com.iappyx.launcher.ravenos
import android.content.Context
enum class RavenHauntMode { CALM,LIVED_IN,HAUNTED,FERAL,APOCALYPSE }
fun main(){
 val ctx=Context(); val rejected=RavenComplexEventOS.Result(0,emptySet(),0,"fixture"); val accepted=rejected.copy(occurrence=1)
 var n=0
 for (mode in RavenHauntMode.entries) for (quiet in listOf(true,false)) for (tag in listOf(emptySet(),setOf("ERROR"),setOf("BOUNDARY"))) {
  val m=RavenMarkerBus.Marker("id","APP_ENTER","package:com.alpha","fixture",100000,10,tag)
  check(!RavenInterruptibilityOS.allow(ctx,m,rejected,mode,quiet)){"rejected marker spoken $mode $quiet $tag"};n++
  check(RavenInterruptibilityOS.allow(ctx,m,accepted,mode,quiet));n++
 }
 println("$n interruption checks passed")
}
'''
callback = r'''
package com.iappyx.launcher.ravenos
import android.content.Context
fun main(){
 val ctx=Context(); val now=100000L;var n=0
 fun test(label:String,b:Boolean){check(b){label};n++}
 val a=RavenMarkerBus.Marker("a","APP_ENTER","package:com.alpha","fixture",now)
 fun r(n:Int,t:Set<String> = emptySet())=RavenComplexEventOS.Result(n,t,4,"fixture")
 fun cb(m:RavenMarkerBus.Marker=a,c:RavenComplexEventOS.Result=r(3,setOf("RETURN_LOOP")))=RavenCallbackMemoryOS.observe(ctx,m,c)
 RavenCallbackMemoryOS.clear()
 test("rejected silence",cb(c=r(0)).text.isEmpty())
 test("boundary silence",cb(m=a.copy(tags=setOf("BOUNDARY"))).text.isEmpty())
 test("requires actual loop",cb(c=r(3)).text.isEmpty())
 test("not milestone",cb(c=r(4,setOf("RETURN_LOOP"))).text.isEmpty())
 test("reported visit attribution",cb().text=="alpha again: 3 reported visits in the recent marker window.")
 test("correct family",cb().family=="CALLBACK_APP_RETURN")
 test("duplicate package fields",cb(m=a.copy(detail="package:com.alpha|package:com.beta")).text.isEmpty())
 test("five visits",cb(c=r(5,setOf("RETURN_LOOP"))).text.contains("5 reported visits"))
 val media=a.copy(id="m",key="MEDIA_SESSION",detail="state:PLAYING|title:Fixture")
 RavenMarkerBus.events=listOf(media,a)
 test("no survival claim",(1..8).all { cb(c=r(1)).text.isEmpty() })
 val notification=a.copy(key="NOTIFICATION_POSTED")
 RavenCallbackMemoryOS.clear();repeat(4){test("rejected callback doesn't accumulate",cb(notification,r(0)).text.isEmpty())}
 test("first valid generic quiet",cb(notification,r(1)).text.isEmpty());test("second valid generic quiet",cb(notification,r(2)).text.isEmpty());test("third valid generic recurrence",cb(notification,r(3)).family=="CALLBACK_RECURRENCE")
 println("$n callback checks passed")
}
'''
with tempfile.TemporaryDirectory(prefix="raven-complex-event-") as tmp:
    p = Path(tmp)
    (p / "Context.kt").write_text(context, encoding="utf-8")
    (p / "Stub.kt").write_text(stub, encoding="utf-8")
    for name, test, extra in [
        ("recurrence", recurrence, []),
        ("interrupt", interrupt, ["RavenInterruptibilityOS.kt"]),
        ("callback", callback, ["RavenCallbackMemoryOS.kt"]),
    ]:
        (p / "Test.kt").write_text(test.lstrip("\n"), encoding="utf-8")
        jar = p / (name + ".jar")
        subprocess.run(["kotlinc", *[str(base / x) for x in ["RavenComplexEventOS.kt", "RavenPhoneSceneOS.kt", *extra]], str(p / "Context.kt"), str(p / "Stub.kt"), str(p / "Test.kt"), "-include-runtime", "-d", str(jar)], check=True)
        subprocess.run(["java", "-jar", str(jar)], check=True)
