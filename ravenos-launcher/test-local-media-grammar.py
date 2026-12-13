#!/usr/bin/env python3
"""Isolated JVM fixture: extract the existing local chat media/grammar methods.
No Android, provider, real observations, network, or physical-device claims.
Run with Python 3, kotlinc and Java. Temporary output is discarded.
"""
from pathlib import Path
import subprocess
import tempfile
import sys

source = Path(__file__).resolve().parent / "iappyx-overlay/src/launcher/app/src/main/java/com/iappyx/launcher/ravenos/RavenLocalChatSession.kt"
if len(sys.argv) > 1:
    source = Path(sys.argv[1])
s = source.read_text(encoding="utf-8")
media = s[s.index("    data class Media("):s.index("    @Synchronized fun clearMediaContext()")]
end = s.index("    /** Bounded dialogue acts") if "    /** Bounded dialogue acts" in s else s.index("    /** Deterministic intent grammar")
grammar = s[s.index("    private fun mediaReply"):end]
harness = "class MediaHarness {\n" + media + grammar + """
    fun ask(raw: String, media: Media?, now: Long) = mediaReply(canonicalIntent(raw), media, now)
}
"""
test = r'''
fun main() {
    val now=10000L
    val m=MediaHarness.Media("Fixture Track", "Fixture Artist", "test.player", "track-1", now, 2000, now, 1f, 100000, true)
    var checks=0
    fun checkCase(label:String, condition:Boolean){check(condition){label}; checks++}
    fun fresh(q:String, media:MediaHarness.Media?=m, time:Long=now)=MediaHarness().ask(q,media,time)
    for(q in listOf("What's playing?", "what song is this", "what song are we listening to", "what's the name of this track", "HEY KYU, what is currently playing?!", "what’s this banger called?")) checkCase(q,fresh(q)?.contains("Your player reports") == true)
    for(q in listOf("who's singing?", "who is singing", "who is the singer of this song")) checkCase(q,fresh(q)?.contains("can't identify the actual singer") == true && fresh(q)?.contains("lists “Fixture Artist” as the artist") == true)
    for(q in listOf("what are we watching", "what's this video", "what video is playing")) checkCase(q,fresh(q)?.contains("doesn't establish whether it's a video") == true)
    for(q in listOf("who's the artist of this song", "who is the artist of the current track", "who performs the current song")) checkCase(q,fresh(q)?.contains("player lists “Fixture Artist”") == true)
    for(q in listOf("tell me who's singing", "who's singing and open settings", "who's singing\n", "who's singing\u200b", "what video is playing then delete it", "not what are we watching", "play this song", "current media singer please")) checkCase(q,fresh(q)==null)
    for(q in listOf("who's singing", "what are we watching", "who's the artist of this song")) {
        for(bad in listOf(null,m.copy(playing=false),m.copy(observedAt=now-5001),m.copy(observedAt=now+1),m.copy(title="bad\u200b"))) checkCase("invalid $q $bad",fresh(q,bad)?.contains("don't have a verified") == true)
    }
    checkCase("missing singer metadata",fresh("who's singing",m.copy(artist=null))=="I can't identify the actual singer from player metadata.")
    checkCase("direct artist without identity",fresh("who's the artist of this song",m.copy(mediaId=null))?.contains("Fixture Artist") == true)
    checkCase("followup requires binding",fresh("who is that by")?.contains("can't safely connect") == true)
    val h=MediaHarness(); h.ask("what's playing",m,now); checkCase("bound followup",h.ask("who is that by",m,now)?.contains("Fixture Artist")==true)
    checkCase("changed identity",h.ask("who is that by",m.copy(mediaId="other"),now)?.contains("can't safely connect")==true)
    val h2=MediaHarness(); h2.ask("who's singing",m,now); checkCase("bound position",h2.ask("how far into it are we",m,now)?.contains("0:02")==true)
    val h3=MediaHarness(); h3.ask("what's playing",m,now); h3.ask("unrelated",m,now); checkCase("unrelated resets",h3.ask("who is that by",m,now)?.contains("can't safely connect")==true)
    println("$checks checks passed")
    repeat(2000){fresh("what song are we listening to")}
    val n=20000; val start=System.nanoTime();repeat(n){fresh("what song are we listening to")}; println("host average us=" + ((System.nanoTime()-start)/1000.0/n))
}
'''
with tempfile.TemporaryDirectory(prefix="raven-media-grammar-") as tmp:
    p = Path(tmp)
    (p / "Media.kt").write_text(harness, encoding="utf-8")
    (p / "Test.kt").write_text(test, encoding="utf-8")
    subprocess.run(["kotlinc", str(p / "Media.kt"), str(p / "Test.kt"), "-include-runtime", "-d", str(p / "test.jar")], check=True)
    subprocess.run(["java", "-jar", str(p / "test.jar")], check=True)
