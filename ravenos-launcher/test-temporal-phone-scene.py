#!/usr/bin/env python3
"""Exact PhoneScene source, synthetic marker/Context/Eye doubles, no Android or live sensor proof."""
from pathlib import Path
import subprocess
import tempfile
import sys
source = Path(__file__).resolve().parent / "iappyx-overlay/src/launcher/app/src/main/java/com/iappyx/launcher/ravenos/RavenPhoneSceneOS.kt"
if len(sys.argv) > 1:
    source = Path(sys.argv[1])
context = """package android.content
class Context
"""
stub = """package com.iappyx.launcher.ravenos
import android.content.Context
object RavenMarkerBus {
 data class Marker(val id:String,val key:String,val detail:String,val source:String,val at:Long,val salience:Int=0,val tags:Set<String> = emptySet())
 var events:List<Marker> = emptyList()
 fun recent(context:Context,limit:Int):List<Marker> = events.takeLast(limit)
}
object RavenScreenWatchService {
 fun isActive(context:Context)=false
 fun latestMotion(context:Context):Int?=null
}
"""
test = r'''
package com.iappyx.launcher.ravenos
import android.content.Context
fun main(){
 val now=100000L; val context=Context(); var n=0; var id=0
 fun m(key:String,detail:String,age:Long=0)=RavenMarkerBus.Marker((id++).toString(),key,detail,"fixture",now-age)
 fun app(pkg:String,age:Long=0,key:String="APP_ENTER")=m(key,"package:$pkg",age)
 fun scene(vararg markers:RavenMarkerBus.Marker):RavenPhoneSceneOS.Scene { RavenMarkerBus.events=markers.toList();return RavenPhoneSceneOS.snapshot(context,now) }
 fun test(name:String,yes:Boolean){check(yes){name};n++}
 test("stale foreground",scene(app("com.alpha",30001)).activeApp==null)
 test("edge",scene(app("com.alpha",30000)).activeApp=="alpha")
 test("future",scene(app("com.alpha",-1)).activeApp==null)
 test("duplicate callbacks",scene(*Array(6){app("com.alpha",6000L-it*1000)}).recentSwitches==0)
 val a=app("com.alpha",2000); val b=app("com.beta",1000)
 test("two packages",scene(a,b).recentSwitches==1)
 test("replayed ID",scene(a,b,a).recentSwitches==1)
 test("ABABA",scene(app("com.alpha",4000),app("com.beta",3000),app("com.alpha",2000),app("com.beta",1000),app("com.alpha")).recentSwitches==4)
 test("no stale baseline",scene(app("com.alpha",30001),b).recentSwitches==0)
 test("home break",scene(a,m("HOME_ENTER","",1500),b).recentSwitches==0)
 test("screen off breaks",scene(a,m("DEVICE","screen:off",1500),b).recentSwitches==0)
 test("screen off invalidates",scene(a,m("DEVICE","screen:off",1000)).activeApp==null)
 test("screen on not foreground",scene(a,m("DEVICE","screen:off",1000),m("DEVICE","screen:on",0)).activeApp==null)
 test("off blocks even a later callback",scene(a,m("DEVICE","screen:off",1500),b).activeApp==null)
 test("new observation",scene(a,m("DEVICE","screen:off",1700),m("DEVICE","screen:on",1500),b).activeApp=="beta")
 test("off blocks switch claims",scene(m("DEVICE","screen:off",3000),a,b).recentSwitches==0)
 test("window refresh",scene(app("com.alpha",30001),app("com.alpha",0,"WINDOW_CHANGE")).activeApp=="alpha")
 test("missing package break",scene(a,m("APP_ENTER","app:Unknown",1500),b).recentSwitches==0)
 test("duplicate package fields break",scene(a,m("APP_ENTER","package:com.alpha|package:com.beta",1500),b).recentSwitches==0)
 test("same short label distinct package",scene(app("org.alpha",2000),a).recentSwitches==1)
 test("media separate",scene(a,m("MEDIA_SESSION","state:PLAYING|title:Fixture",0)).mediaTitle=="Fixture")
 test("media stopped",!scene(a,m("MEDIA_SESSION","state:PLAYING|title:Fixture",1000),m("MEDIA_IDLE","",0)).mediaHot)
 test("no events",scene().activeApp==null)
 test("notification not focus",scene(m("NOTIFICATION_POSTED","package:com.alpha")).activeApp==null)
 test("future excluded from switch",scene(a,app("com.beta",-1)).recentSwitches==0)
 for (key in listOf("FOREGROUND_UNAVAILABLE", "USER_PRESENT")) {
  val gap=m(key,"",1500)
  test("$key invalidates focus",scene(a,gap).activeApp==null)
  test("$key breaks transitions",scene(a,gap,b).recentSwitches==0)
  test("$key new observation",scene(a,gap,b).activeApp=="beta")
 }
 println("$n temporal scene checks passed")
 RavenMarkerBus.events=List(64){app(if(it%2==0) "com.alpha" else "com.beta", 64L-it)}
 repeat(1000){RavenPhoneSceneOS.snapshot(context,now)}
 val start=System.nanoTime(); repeat(5000){RavenPhoneSceneOS.snapshot(context,now)};println("mean host us="+(System.nanoTime()-start)/5000.0/1000)
}
'''
with tempfile.TemporaryDirectory(prefix="raven-temporal-scene-") as tmp:
    p = Path(tmp)
    (p / "Context.kt").write_text(context, encoding="utf-8")
    (p / "Stub.kt").write_text(stub, encoding="utf-8")
    (p / "Test.kt").write_text(test.lstrip("\n"), encoding="utf-8")
    subprocess.run(["kotlinc", str(source.resolve()), str(p / "Context.kt"), str(p / "Stub.kt"), str(p / "Test.kt"), "-include-runtime", "-d", str(p / "test.jar")], check=True)
    subprocess.run(["java", "-jar", str(p / "test.jar")], check=True)
