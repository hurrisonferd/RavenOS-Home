#!/usr/bin/env python3
"""Full Kotlin session and actual provider contract with synthetic resident context."""
from pathlib import Path
import subprocess
import tempfile
import sys
base = Path(__file__).resolve().parent / "iappyx-overlay/src/launcher/app/src/main/java/com/iappyx/launcher/ravenos"
if len(sys.argv) > 1:
    base = Path(sys.argv[1])
stub = """package com.iappyx.launcher.ravenos
object RavenCommentaryContext {
 enum class WindowOwner { LAUNCHER, OTHER_APP }
 enum class Motion { STILL, LOW, HIGH }
 fun portableRole(owner:String):String?= "Fixture resident $owner"
 fun notes(owner:String, fallback:List<String>):List<String> = fallback
}
"""
test = r'''
package com.iappyx.launcher.ravenos
fun main(){
 var n=0
 fun test(name:String,b:Boolean){check(b){name};n++}
 val now=10000L
 val media=RavenLocalChatSession.Media("PRIVATE_FIXTURE_TRACK","PRIVATE_FIXTURE_ARTIST","test.player","id-1",now,2000,now,1f,100000,true)
 val s=RavenLocalChatSession("KYU")
 test("initial pose",s.bodyPose()==RavenLocalChatSession.BodyPose.PERCH)
 test("empty rejected",s.begin(" ")==null)
 test("oversize rejected",s.begin("a".repeat(401))==null)
 test("control rejected",s.begin("hi\u0000")==null)
 val a=s.begin("what song are we listening to")!!
 test("pending pose",s.bodyPose()==RavenLocalChatSession.BodyPose.COMPOSING)
 test("one pending",s.begin("hi")==null)
 test("provider contract",a.request.validChatMessages())
 test("media reply",s.finishDeterministic(a,media=media,now=now)?.contains("PRIVATE_FIXTURE_TRACK")==true)
 test("local only",s.history().single().localOnly)
 test("signal",s.bodyPose()==RavenLocalChatSession.BodyPose.SIGNAL)
 test("replayed pending",s.finishDeterministic(a,media=media,now=now)==null)
 val b=s.begin("who is that by")!!
 test("private not in request",b.request.messages.none { "PRIVATE_FIXTURE" in it.text } && "PRIVATE_FIXTURE" !in b.request.prompt)
 test("followup",s.finishDeterministic(b,media=media,now=now)?.contains("PRIVATE_FIXTURE_ARTIST")==true)
 s.clearMediaContext();test("clear history",s.history().isEmpty())
 val c=s.begin("who is that by")!!;test("clear binding",s.finishDeterministic(c,media=media,now=now)?.contains("can't safely connect")==true)
 val d=s.begin("unmatched query")!!;test("unmatched pending",s.finishDeterministic(d,now=now)==null && s.bodyPose()==RavenLocalChatSession.BodyPose.COMPOSING)
 s.cancel(d);test("cancel pose",s.bodyPose()==RavenLocalChatSession.BodyPose.PERCH)
 test("late completion rejected",s.finish(d,RavenIntelligenceResult(true,"late","fixture"),"fixture")==null)
 val e=s.begin("hi")!!;test("mismatch provider",s.finish(e,RavenIntelligenceResult(true,"hi","wrong"),"fixture")==null)
 val f=s.begin("hi")!!;test("silence",s.finish(f,RavenIntelligenceResult(true,"[SILENCE]","fixture"),"fixture")==null)
 val g=s.begin("hi")!!;test("greeting",s.finishDeterministic(g)?.contains("Kyu")==true)
 repeat(4){val p=s.begin("hi")!!;s.finishDeterministic(p)};test("bounded history",s.history().size==2)
 s.close();test("closed clear",s.history().isEmpty()&&s.bodyPose()==RavenLocalChatSession.BodyPose.CLOSED&&s.begin("hi")==null)
 val eye=RavenLocalChatSession("KYU");val q=eye.beginEyeInterpretation("SYNTHETIC OCR")!!
 test("eye deterministic blocked",eye.finishDeterministic(q)==null)
 test("eye one-shot",eye.finish(q,RavenIntelligenceResult(true,"preview","fixture"),"fixture")=="preview" && eye.history().isEmpty() && eye.begin("hi")==null)
 eye.close()
 val other=RavenLocalChatSession("PAIMON");val o=other.begin("hi")!!;test("owner separation",other.finishDeterministic(o)==null);other.close()
 println("$n full-session lifecycle checks passed (context double)")
}
'''
with tempfile.TemporaryDirectory(prefix="raven-full-session-") as tmp:
    p = Path(tmp)
    (p / "Context.kt").write_text(stub, encoding="utf-8")
    (p / "Test.kt").write_text(test.lstrip("\n"), encoding="utf-8")
    subprocess.run(["kotlinc", str(base / "RavenLocalChatSession.kt"), str(base / "RavenIntelligenceProvider.kt"), str(p / "Context.kt"), str(p / "Test.kt"), "-include-runtime", "-d", str(p / "test.jar")], check=True)
    subprocess.run(["java", "-jar", str(p / "test.jar")], check=True)
