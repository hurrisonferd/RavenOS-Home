#!/usr/bin/env python3
"""Synthetic JVM lock/history regression. JSON and preferences are doubles, not Android storage."""
from pathlib import Path
import subprocess
import sys
import tempfile
base = Path(sys.argv[1]) if len(sys.argv)>1 else Path(__file__).resolve().parent / "iappyx-overlay/src/launcher/app/src/main/java/com/iappyx/launcher/ravenos"
base = base.resolve()
context = """package android.content
class Context {
 private val prefs=mutableMapOf<String,Prefs>()
 val applicationContext get()=this
 fun getSharedPreferences(name:String, mode:Int)=prefs.getOrPut(name){Prefs()}
 companion object { const val MODE_PRIVATE=0 }
}
class Prefs {
 private val values=mutableMapOf<String,String>()
 var writes=0; private set
 fun getString(key:String, default:String?):String?=values[key]?:default
 fun edit()=Editor(this)
 class Editor(private val p:Prefs){
  private val changes=mutableMapOf<String,String>();private var clear=false
  fun putString(key:String,value:String)=apply{changes[key]=value}
  fun clear()=apply{clear=true}
  fun apply(){if(clear)p.values.clear();p.values.putAll(changes);p.writes++}
 }
}
"""
json = """package org.json
class JSONObject {
 private val values=linkedMapOf<String,Any?>()
 fun put(k:String,v:Any?)=apply{values[k]=v}
 fun optString(k:String,d:String="")=values[k] as? String ?: d
 fun optLong(k:String)=values[k] as? Long ?: 0L
 fun optInt(k:String,d:Int)=values[k] as? Int ?: d
 fun optBoolean(k:String,d:Boolean)=values[k] as? Boolean ?: d
 fun optJSONArray(k:String)=values[k] as? JSONArray
}
class JSONArray {
 private val rows=mutableListOf<Any?>()
 constructor()
 constructor(raw:String){ if(raw!="[]") rows.addAll(store[raw]?:error("unrecognized fixture token")) }
 constructor(items:Collection<Any?>){rows.addAll(items)}
 fun put(o:Any?)=apply{rows.add(o)}
 fun length()=rows.size
 fun opt(i:Int)=rows.getOrNull(i)
 fun optJSONObject(i:Int)=rows.getOrNull(i) as? JSONObject
 fun optString(i:Int)=rows.getOrNull(i) as? String ?: ""
 override fun toString():String { val id="fixture-"+next++;store[id]=rows.toList();return id }
 companion object { private val store=mutableMapOf<String,List<Any?>>(); private var next=0 }
}
"""
eye = """package com.iappyx.launcher.ravenos
import android.content.Context
object RavenScreenWatchService {fun isActive(context:Context)=false;fun latestMotion(context:Context):Int?=null}
"""
test = """package com.iappyx.launcher.ravenos
import android.content.Context
import java.lang.reflect.Modifier
fun main(){
 val ctx=Context();var n=0
 fun t(label:String,b:Boolean){check(b){label};n++}
 fun synced(c:Class<*>,name:String)=c.declaredMethods.any{it.name.substringBefore('$')==name && Modifier.isSynchronized(it.modifiers)}
 t("outer analyze must not lock",!synced(RavenComplexEventOS::class.java,"analyze"))
 t("inner analysis locked",synced(RavenComplexEventOS::class.java,"analyzeRecent"))
 t("admission locked",synced(RavenMarkerBus::class.java,"admit"))
 t("clear serialized",synced(RavenMarkerBus::class.java,"clear"))
 t("read serialized",synced(RavenMarkerBus::class.java,"recent"))
 val now=System.currentTimeMillis();fun m(id:String,at:Long=now)=RavenMarkerBus.Marker(id,"NOTIFICATION_POSTED","package:com.alpha","fixture",at,2,emptySet())
 val a=m("a");t("first admitted",RavenMarkerBus.admit(ctx,a,now).occurrence==1)
 t("out of order declined",RavenMarkerBus.admit(ctx,m("older",now-1),now).occurrence==0)
 t("no contamination",RavenMarkerBus.recent(ctx,96)==listOf(a))
 repeat(70){check(RavenMarkerBus.admit(ctx,m("n$it"),now).occurrence>0)}
 RavenComplexEventOS.clear(ctx)
 t("replay outside 64 inside 96",RavenMarkerBus.admit(ctx,a,now).occurrence==0)
 t("no replay row",RavenMarkerBus.recent(ctx,96).size==71)
 t("same timestamp distinct event",RavenMarkerBus.admit(ctx,m("new"),now).occurrence>0)
 RavenMarkerBus.clear(ctx);t("clear empty",RavenMarkerBus.recent(ctx,96).isEmpty())
 println("$n locking/history assertions and 70 append checks passed")
 // Use the existing synchronized owners with actual concurrent JVM callers.
 RavenComplexEventOS.clear(ctx)
 val epoch=System.currentTimeMillis()
 val pool=java.util.concurrent.Executors.newFixedThreadPool(6)
 val gate=java.util.concurrent.CountDownLatch(1)
 val admitted=java.util.concurrent.atomic.AtomicInteger()
 val snapshots=java.util.concurrent.atomic.AtomicInteger()
 val clears=java.util.concurrent.atomic.AtomicInteger()
 val jobs=(0..3).map { worker -> pool.submit {
  gate.await()
  repeat(100){ i ->
   val event=m("stress-$worker-$i",epoch)
   check(RavenComplexEventOS.analyze(ctx,event).occurrence>0)
   admitted.incrementAndGet()
  }
 }} + listOf(pool.submit {
  gate.await()
  repeat(100){
   val rows=RavenMarkerBus.recent(ctx,96)
   check(rows.size<=96 && rows.map{it.id}.distinct().size==rows.size)
   check(rows.zipWithNext().all{(a,b)->a.at<=b.at})
   snapshots.incrementAndGet()
  }
 }, pool.submit {
  gate.await()
  repeat(40){RavenMarkerBus.clear(ctx);clears.incrementAndGet()}
 })
 val start=System.nanoTime();gate.countDown()
 try {jobs.forEach{it.get(10,java.util.concurrent.TimeUnit.SECONDS)}} finally {pool.shutdownNow()}
 check(admitted.get()==400 && snapshots.get()==100 && clears.get()==40)
 println("Concurrent fixture: ${admitted.get()} admissions, ${snapshots.get()} snapshots, ${clears.get()} clears; wall ms=${(System.nanoTime()-start)/1000000.0}")
 // Synthetic rollback: do not promote older observations into a future history.
 RavenMarkerBus.clear(ctx);RavenComplexEventOS.clear(ctx)
 val future=m("future-epoch",epoch+60000)
 check(RavenMarkerBus.admit(ctx,future,epoch+60000).occurrence>0)
 check(RavenMarkerBus.admit(ctx,m("rollback",epoch),epoch).occurrence==0)
 check(RavenMarkerBus.recent(ctx,96)==listOf(future))
 check(RavenMarkerBus.admit(ctx,m("caught-up",epoch+60000),epoch+60000).occurrence>0)
 RavenMarkerBus.clear(ctx);RavenComplexEventOS.clear(ctx)
 check(RavenMarkerBus.admit(ctx,m("explicit-reset",epoch),epoch).occurrence==1)
 println("5 clock rollback/catch-up/explicit-clear assertions passed")
}
"""
with tempfile.TemporaryDirectory(prefix="raven-history-lock-") as tmp:
    p=Path(tmp)
    for name, body in [("Context.kt",context),("Json.kt",json),("Eye.kt",eye),("Test.kt",test)]:
        (p/name).write_text(body,encoding="utf8")
    subprocess.run(["kotlinc",*[str(base/x) for x in ["RavenMarkerBus.kt","RavenComplexEventOS.kt","RavenPhoneSceneOS.kt"]],*[str(p/x) for x in ["Context.kt","Json.kt","Eye.kt","Test.kt"]],"-include-runtime","-d",str(p/"test.jar")],check=True)
    subprocess.run(["java","-jar",str(p/"test.jar")],check=True)
