#!/usr/bin/env bash
# Host-only Kotlin fixture. No Android runtime or provider calls.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
SOURCE="$HERE/iappyx-overlay/src/launcher/app/src/main/java/com/iappyx/launcher/ravenos/RavenPhoneSceneOS.kt"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
cat >"$WORK/Context.kt" <<'KOTLIN'
package android.content
class Context
KOTLIN
cat >"$WORK/Stubs.kt" <<'KOTLIN'
package com.iappyx.launcher.ravenos
import android.content.Context
object RavenMarkerBus {
    data class Marker(val key: String, val detail: String, val at: Long)
    var history = listOf<Marker>()
    fun recent(context: Context, limit: Int) = history.takeLast(limit)
}
object RavenScreenWatchService {
    var active = false
    var motion: Int? = null
    fun isActive(context: Context) = active
    fun latestMotion(context: Context): Int? = if (active) motion else null
}
KOTLIN
cat >"$WORK/Test.kt" <<'KOTLIN'
package com.iappyx.launcher.ravenos
import android.content.Context
fun main() {
    val now = 1_000_000L
    val ctx = Context()
    fun m(key:String, detail:String, age:Long) = RavenMarkerBus.Marker(key, detail, now-age)
    val playing = m("MEDIA_SESSION", "state:PLAYING|title:Fixture Track|artist:Fixture Artist", 100)
    val stopped = m("MEDIA_IDLE", "state:stopped", 10)
    val motion = m("SCREEN_VISUAL", "state:changed|motion:48", 50)
    val on = m("DEVICE", "screen:on", 200)
    val off = m("NIGHT", "screen:off", 1)
    fun scene(vararg markers:RavenMarkerBus.Marker, eye:Boolean=false, motionNow:Int?=null):RavenPhoneSceneOS.Scene {
        RavenMarkerBus.history=markers.toList(); RavenScreenWatchService.active=eye
        RavenScreenWatchService.motion=motionNow
        return RavenPhoneSceneOS.snapshot(ctx, now)
    }
    val p = RavenSceneFreshness
    val cases = listOf(
        p.media(now-100,now-10,now)=="SIMPLE",
        p.media(now-10,now-100,now)=="SESSION",
        p.media(now-10,now-10,now)=="SIMPLE",
        p.media(now-600_001,null,now)=="NONE",
        p.media(now+1,null,now)=="NONE",
        p.media(now+1,now-1,now)=="SIMPLE",
        p.media(null,now-600_000,now)=="SIMPLE",
        p.media(null,null,now)=="NONE",
        !p.within(now+1,now,120_000),
        !p.within(now-120_001,now,120_000),
        p.within(now-120_000,now,120_000),
        !p.within(-1,now,120_000),
        scene(playing).let { it.mediaHot && it.mediaTitle=="Fixture Track" && it.mediaArtist=="Fixture Artist" },
        scene(playing,stopped).let { !it.mediaHot && it.mediaTitle==null && it.mediaArtist==null },
        scene(stopped,playing.copy(at=now-1)).mediaHot,
        scene(playing,stopped.copy(at=playing.at)).let { !it.mediaHot && it.mediaTitle==null },
        scene(playing.copy(at=now-600_001)).let { !it.mediaHot && it.mediaTitle==null },
        scene(playing.copy(at=now+1)).events60s==0,
        scene(playing,m("MEDIA_ACTIVE","",5)).let { it.mediaHot && it.mediaTitle==null },
        scene(on,motion,eye=true,motionNow=48).lastVisualMotion==48,
        scene(on,motion,eye=false,motionNow=48).lastVisualMotion==null,
        scene(on,motion,off,eye=true,motionNow=48).lastVisualMotion==null,
        scene(on,motion.copy(at=now-120_001),eye=true).lastVisualMotion==null,
        scene(on,motion.copy(at=now+1),eye=true).lastVisualMotion==null,
        scene(on,motion,eye=true).lastVisualMotion==null,
        scene(on,eye=true,motionNow=17).lastVisualMotion==17,
        scene(on,motion,eye=true,motionNow=0).lastVisualMotion==0
    )
    cases.forEachIndexed { i,passed -> check(passed) { "scene case ${i+1}" } }
    println("PHONE_SCENE_FRESHNESS: ${cases.size}/${cases.size} PASS")
}
KOTLIN
kotlinc "$SOURCE" "$WORK/Context.kt" "$WORK/Stubs.kt" "$WORK/Test.kt" -include-runtime -d "$WORK/test.jar"
java -jar "$WORK/test.jar"
