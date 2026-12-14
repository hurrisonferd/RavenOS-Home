#!/usr/bin/env python3
"""Compile the actual scene owner with minimal JVM contract doubles; not Android or perception proof."""
from pathlib import Path
import subprocess
import sys
import tempfile
source = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).resolve().parent / "iappyx-overlay/src/launcher/app/src/main/java/com/iappyx/launcher/ravenos/RavenMetaSceneOS.kt"
baseline = "--baseline" in sys.argv[2:]
context = """package android.content
class Context
"""
doubles = """package com.iappyx.launcher.ravenos
data class RavenOfficeMember(val id:String)
object RavenMarkerBus { data class Marker(val id:String,val key:String,val detail:String,val tags:Set<String> = emptySet()) }
object RavenComplexEventOS { data class Result(val occurrence:Int,val tags:Set<String>,val recentSwitches:Int,val signature:String="fixture") }
object RavenCallbackMemoryOS { data class Callback(val text:String,val family:String) }
"""
test = """package com.iappyx.launcher.ravenos
import android.content.Context
fun main(args:Array<String>) {
 val baseline = args.contains("--baseline")
 val ctx=Context()
 val owners=listOf("KYU","PAIMON","ATOM","NYX","YORI","SYLPH")
 val callback=RavenCallbackMemoryOS.Callback("UNSUPPORTED_CALLBACK","OLD")
 var checks=0
 fun expect(value:Boolean, label:String){check(value){label}; checks++}
 fun beat(owner:String,key:String,detail:String,tags:Set<String> = emptySet(),occurrence:Int=1,switches:Int=0,complexTags:Set<String> = emptySet()) = RavenMetaSceneOS.compose(ctx,RavenOfficeMember(owner),RavenMarkerBus.Marker("id",key,detail,tags),RavenComplexEventOS.Result(occurrence,complexTags,switches),callback)
 for(key in listOf("SYSTEM_DECK_OPENED","ROOM_CHANGED","SEARCH_OPENED","APP_UNIVERSE_OPENED","UNKNOWN")) {
  val diagnostic=RavenCallbackMemoryOS.Callback("3 related reports in the recent marker window.","CALLBACK_RECURRENCE")
  val result=RavenMetaSceneOS.compose(ctx,RavenOfficeMember("EDISON"),RavenMarkerBus.Marker("id",key,""),RavenComplexEventOS.Result(3,emptySet(),0),diagnostic)
  expect(result.text.isBlank() && result.family==diagnostic.family,"diagnostic must stay out of dialogue")
 }
 val scenarios=listOf(Triple("APP_ENTER","package:com.openai.chatgpt","ChatGPT"),Triple("WINDOW_CHANGE","package:com.openai.chatgpt","ChatGPT"),Triple("MEDIA_SESSION","state:PLAYING|title:Inside The TV","Inside The TV"),Triple("SCREEN_VISUAL","motion:67","67%"),Triple("NOTIFICATION_POSTED","package:com.openai.chatgpt","ChatGPT"))
 var distinctTotal=0
 for ((key,detail,expected) in scenarios){
  val lines=owners.map{beat(it,key,detail).text}
  if(!baseline && key in setOf("WINDOW_CHANGE","NOTIFICATION_POSTED")) {
    lines.forEach{expect(it.isEmpty(),"routine event should be quiet $key: $it")}
    println("$key quiet on all six speakers")
    continue
  }
  lines.forEach{expect(it.contains(expected) || (baseline && key=="NOTIFICATION_POSTED" && it.contains("com.openai.chatgpt")),"fact missing $key: $it");expect(it.length<=196,"line exceeds budget")}
  val distinct=lines.toSet().size
  distinctTotal+=distinct
  if(!baseline) expect(distinct==owners.size,"flattened owners $key")
  println("$key distinct=$distinct/6 :: "+lines.first())
 }
 for(owner in owners){
  for(key in listOf("FOREGROUND_UNAVAILABLE","USER_PRESENT")) expect(beat(owner,key,"").text.isEmpty(),"foreground gap $key")
  for(key in listOf("APP_ENTER","WINDOW_CHANGE")) expect(beat(owner,key,"package:com.android.systemui").text.isEmpty(),"transient chrome")
  expect(beat(owner,"APP_ENTER","package:com.openai.chatgpt",occurrence=0).text.isEmpty(),"temporal rejection")
  expect(beat(owner,"APP_ENTER","package:com.openai.chatgpt",setOf("BOUNDARY")).text.isEmpty(),"boundary")
  expect(beat(owner,"APP_ENTER","package:com.openai.chatgpt|package:com.android.chrome").text.isEmpty(),"ambiguous package")
  expect(beat(owner,"MEDIA_SESSION","state:PLAYING|title:secret",setOf("MEDIA_STOP")).text.isEmpty(),"contradictory media")
  expect(beat(owner,"MEDIA_SESSION","state:PAUSED|title:Inside The TV").text.contains("paused"),"paused state preserved")
  expect(beat(owner,"MEDIA_SESSION","state:PLAYING|title:bad\\u0001").text.isEmpty(),"control character")
  expect(beat(owner,"SCREEN_VISUAL","motion:101").text.isEmpty(),"motion range")
  expect(beat(owner,"SCREEN_TEXT","state:visible|text:secret").text.isEmpty(),"OCR must not leak")
  expect(beat(owner,"NOTIFICATION_POSTED","source:unknown").text.isEmpty(),"unattributed notification")
 }
 if(!baseline){
  fun admitted(key:String,detail:String,tags:Set<String> = emptySet(),enabled:Boolean=true) =
    RavenMetaSceneOS.compose(ctx,RavenOfficeMember("KYU"),RavenMarkerBus.Marker("id",key,detail,tags),
        RavenComplexEventOS.Result(1,emptySet(),0),callback,enabled,enabled,enabled)
val pkg="package:org.example.privateapp"
val alert=pkg+"|state:posted|matches_filter:true|alerting:true|ambient:false|ongoing:false|title:SECRET|body:SECRET"
val attention=setOf("ATTENTION")
val bell=admitted("NOTIFICATION_POSTED",alert,attention)
expect(bell.text.contains("notification") && "SECRET" !in bell.text && "privateapp" !in bell.text,"metadata only")
for(field in listOf("ambient:false","ongoing:false","matches_filter:true","alerting:true","state:posted"))
    expect(admitted("NOTIFICATION_POSTED",alert.replace(field,""),attention).text.isEmpty(),field)
expect(admitted("NOTIFICATION_POSTED",alert+"|alerting:false",attention).text.isEmpty(),"ambiguous ranking")
expect(admitted("NOTIFICATION_POSTED",alert,attention,false).text.isEmpty(),"disabled")
expect(admitted("NOTIFICATION_REMOVED",alert,attention).text.isEmpty(),"removal")
expect(admitted("NOTIFICATION_POSTED",alert.replace("org.example.privateapp","com.ravenos.launcher.kyu"),attention).text.isEmpty(),"self alert")
val swap=admitted("APP_ENTER","app:SECRET|"+pkg)
expect(swap.text.isNotBlank() && "SECRET" !in swap.text && "privateapp" !in swap.text,"anonymous switch")
expect(admitted("APP_ENTER",pkg,setOf("BOUNDARY")).text.isEmpty(),"boundary")
expect(admitted("APP_ENTER","package:com.android.systemui").text.isEmpty(),"chrome")
val motion="state:changed|motion:18|cloud:false|raw_persist:false"
expect(admitted("SCREEN_VISUAL",motion,setOf("VISUAL_CHANGE")).text.contains("18%"),"eye change")
expect(admitted("SCREEN_VISUAL",motion,setOf("VISUAL_CHANGE"),false).text.isEmpty(),"inactive")
expect(admitted("SCREEN_VISUAL",motion.replace("18","17"),setOf("VISUAL_CHANGE")).text.isEmpty(),"noise")
RavenMetaSceneOS.clearPostedBit()
expect(!RavenMetaSceneOS.appMediaTurn(),"app first")
RavenMetaSceneOS.noteAppPost("APP_ENTER","META_ATTRIBUTED_VOICE",false)
expect(!RavenMetaSceneOS.appMediaTurn(),"silent does not advance")
for(family in listOf("META_ATTRIBUTED_LIVE_MEDIA","META_ATTRIBUTED_SCENE_JOIN")){
    RavenMetaSceneOS.noteAppPost("APP_ENTER","META_ATTRIBUTED_VOICE",true)
    expect(RavenMetaSceneOS.appMediaTurn(),"app allows soundtrack")
    RavenMetaSceneOS.noteAppPost("APP_ENTER",family,true)
    expect(!RavenMetaSceneOS.appMediaTurn(),"soundtrack returns turn to app")
}
val greetings=owners.map{beat(it,"HOME_ENTER","").text}
  expect(greetings.toSet().size==owners.size && greetings.none{it.isBlank()||it.contains("reported",true)},"natural distinct home greetings")
  for(owner in owners){
   expect(beat(owner,"APP_ENTER","package:com.example.unknown").text.isEmpty(),"unknown app stays silent")
   expect(beat(owner,"SCREEN_VISUAL","motion:12").text.isEmpty(),"low motion stays silent")
   expect(beat(owner,"MEDIA_ACTIVE","").text.isEmpty(),"unattributed media stays silent")
   for(state in listOf("BUFFERING","CONNECTING")) expect(beat(owner,"MEDIA_SESSION","state:$state|title:Inside The TV").text.isEmpty(),"transient playback stays quiet")
   for ((key,detail,expected) in scenarios.filter{it.first in setOf("APP_ENTER","MEDIA_SESSION","SCREEN_VISUAL")}) {
    val first=beat(owner,key,detail).text
    val second=beat(owner,key,detail,occurrence=2).text
    expect(second.isNotBlank() && second!=first && expected in second && second.length<=196,"grounded variation $owner $key")
    val variants=(1..4).map{beat(owner,key,detail,occurrence=it).text}
    expect(variants.toSet().size==4,"four distinct variants $owner $key")
    variants.forEach{expect(expected in it && it.length<=196,"grounded four-variant bank $owner $key")}
    for (occurrence in 3..4) expect(beat(owner,key,detail,setOf("BOUNDARY"),occurrence=occurrence).text.isEmpty(),"expanded variant cannot reopen boundary")
    expect(beat(owner,key,detail,setOf("BOUNDARY"),occurrence=2).text.isEmpty(),"variant cannot reopen boundary")
   }
  }
 }
 val detail="package:com.openai.chatgpt"
 val burst=beat("KYU","APP_ENTER",detail,switches=4)
 expect(burst.text.endsWith(" Clipboard cardio! ♡"),"legacy retirement target")
 RavenMetaSceneOS.notePostedBit("posted","KYU",burst.family,detail,burst.text,1000L)
 val target=checkNotNull(RavenMetaSceneOS.previewPostedBit("KYU",1100L))
 val token=checkNotNull(RavenMetaSceneOS.retirePostedBit(target,"KYU",1200L))
 expect(!beat("KYU","APP_ENTER",detail,switches=4).text.endsWith(" Clipboard cardio! ♡"),"retired beat suppressed")
 expect(!RavenMetaSceneOS.filterRetiredPost("KYU",burst.family,detail,burst.text).endsWith(" Clipboard cardio! ♡"),"prepared retired post suppressed")
 RavenMetaSceneOS.releaseRetirement(token)
 expect(beat("KYU","APP_ENTER",detail,switches=4).text.endsWith(" Clipboard cardio! ♡"),"lease released")
 expect(beat("KYU","APP_ENTER",detail,occurrence=3,complexTags=setOf("RETURN_LOOP")).text.contains("3 reported visits"),"recurrence count retained")
 println("$checks assertions passed; distinct owner-event lines=$distinctTotal/30; baseline=$baseline")
}
"""
with tempfile.TemporaryDirectory(prefix="raven-companion-") as tmp:
    p=Path(tmp)
    for name,body in [("Context.kt",context),("Doubles.kt",doubles),("Test.kt",test)]:
        (p/name).write_text(body,encoding="utf8")
    subprocess.run(["kotlinc",str(source.resolve()),*[str(p/x) for x in ["Context.kt","Doubles.kt","Test.kt"]],"-include-runtime","-d",str(p/"test.jar")],check=True)
    subprocess.run(["java","-jar",str(p/"test.jar")]+(["--baseline"] if baseline else []),check=True)
