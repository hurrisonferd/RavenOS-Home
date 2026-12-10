#!/usr/bin/env python3
"""Foreground observation gaps must not reopen legacy dialogue. JVM contract doubles only."""
from pathlib import Path
import subprocess
import sys
import tempfile
source = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).resolve().parent / "iappyx-overlay/src/launcher/app/src/main/java/com/iappyx/launcher/ravenos/RavenMetaSceneOS.kt"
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
fun main(){
 val ctx=Context();val owner=RavenOfficeMember("KYU")
 val complex=RavenComplexEventOS.Result(3,setOf("RETURN_LOOP"),4)
 for(key in listOf("FOREGROUND_UNAVAILABLE","USER_PRESENT")){
  check(RavenMetaSceneOS.handles(key))
  check(RavenMetaSceneOS.compose(ctx,owner,RavenMarkerBus.Marker("id",key,""),complex,RavenCallbackMemoryOS.Callback("UNSUPPORTED_CALLBACK","OLD")).text.isEmpty())
 }
 println("4 foreground-gap semantic assertions passed")
}
"""
with tempfile.TemporaryDirectory(prefix="raven-gap-meta-") as tmp:
    p=Path(tmp)
    for name,body in [("Context.kt",context),("Doubles.kt",doubles),("Test.kt",test)]:
        (p/name).write_text(body,encoding="utf8")
    subprocess.run(["kotlinc",str(source.resolve()),*[str(p/x) for x in ["Context.kt","Doubles.kt","Test.kt"]],"-include-runtime","-d",str(p/"test.jar")],check=True)
    subprocess.run(["java","-jar",str(p/"test.jar")],check=True)
