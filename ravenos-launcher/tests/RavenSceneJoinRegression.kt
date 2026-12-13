package com.iappyx.launcher.ravenos

import com.iappyx.launcher.ravenos.RavenMetaSceneOS.Fact
import com.iappyx.launcher.ravenos.RavenMetaSceneOS.Kind
import com.iappyx.launcher.ravenos.RavenMetaSceneOS.SceneReport

fun main() {
    val owners = listOf("KYU", "PAIMON", "ATOM", "NYX", "YORI", "SYLPH")
    val app = Fact(Kind.APP, "com.openai.chatgpt")
    val home = Fact(Kind.HOME)
    fun event(id: String, sec: Long, key: String, detail: String = "", source: String = "ANDROID", tags: Set<String> = emptySet()) = SceneReport(id, key, detail, source, sec * 1000, tags)
    fun media(id: String, sec: Long, title: String = "Inside The TV", state: String = "PLAYING") = event(id, sec, "MEDIA_SESSION", "package:com.suno.android|state:$state|title:$title")
    fun entry(id: String, sec: Long) = event(id, sec, "APP_ENTER", "package:com.openai.chatgpt")
    var assertions = 0
    fun expect(ok: Boolean, label: String) { check(ok) { label }; assertions++ }
    val history = mutableListOf<SceneReport>()
    var positive = 0
    var negative = 0
    val outputs = mutableSetOf<String>()
    // Five-minute deterministic scenario. Every owner sees exactly the same report history.
    val timeline = listOf(
        media("m0",0), entry("a1",5), event("h1",10,"HOME_ENTER"),
        media("m1",20,state="PAUSED"), entry("a2",25), media("m2",40),
        entry("a3",70), entry("a4",71), media("m3",90),
        event("g1",95,"FOREGROUND_UNAVAILABLE"), entry("a5",100),
        media("m4",120), event("d1",125,"DEVICE","screen:off"), entry("a6",130),
        media("m5",150), event("b1",155,"NOTIFICATION_POSTED",tags=setOf("BOUNDARY")),
        entry("a7",160), media("m6",180), event("i1",185,"MEDIA_IDLE"), entry("a8",190),
        media("m7",210,"Come Into Focus"), entry("a9",220),
        media("m8",240), event("u1",245,"USER_PRESENT"), entry("a10",250),
        media("m9",270), event("h2",280,"HOME_ENTER"), entry("a11",300)
    )
    val expected = mapOf("a1" to "m0", "h1" to "m0", "a3" to "m2", "a9" to "m7", "h2" to "m9", "a11" to "m9")
    for (e in timeline) {
        history.add(e)
        if (e.key != "APP_ENTER" && e.key != "HOME_ENTER") continue
        val fact = if (e.key == "HOME_ENTER") home else app
        val wanted = expected[e.id]
        val results = owners.map { owner -> RavenMetaSceneOS.joinReports(fact, owner, e.id, history) }
        if (wanted != null) {
            positive++
            for (result in results) {
                expect(result != null && result.priorId == wanted, "prior ${e.id}")
                expect(result!!.text.startsWith("Player reported") && result.text.length <= 196, "attribution ${e.id}")
                outputs.add(result.text)
            }
            expect(results.map { it!!.text }.toSet().size == 6, "distinct speakers ${e.id}")
        } else {
            negative++
            results.forEach { expect(it == null, "invalidated ${e.id}") }
        }
    }
    val m = media("m",0)
    val a = entry("a",10)
    fun reject(fact: Fact = app, owner: String = "KYU", id: String = "a", rows: List<SceneReport>) = expect(RavenMetaSceneOS.joinReports(fact,owner,id,rows)==null,"negative control $rows")
    reject(rows=listOf(m,a),fact=app.copy(count=4))
    reject(rows=listOf(m,a),fact=app.copy(visits=3))
    reject(rows=listOf(m,a),owner="UNKNOWN")
    reject(rows=listOf(m,a),id="absent")
    reject(rows=listOf(m,a),fact=Fact(Kind.APP,"com.android.chrome"))
    reject(rows=listOf(m,a),fact=Fact(Kind.APP,"com.unknown.app"))
    reject(rows=listOf(m,a.copy(source="OTHER")))
    reject(rows=listOf(m,a.copy(tags=setOf("BOUNDARY"))))
    reject(rows=listOf(m.copy(source="OTHER"),a))
    reject(rows=listOf(m.copy(at=10_000),a))
    reject(rows=listOf(m.copy(at=11_000),a))
    reject(rows=listOf(m.copy(at=-1),a))
    reject(rows=listOf(m,m,a))
    reject(rows=listOf(m.copy(id=""),a))
    reject(rows=listOf(m.copy(detail=m.detail+"|title:duplicate"),a))
    reject(rows=listOf(m.copy(detail=m.detail+"|state:PAUSED"),a))
    reject(rows=listOf(m.copy(detail="state:PLAYING|title:No Package"),a))
    reject(rows=listOf(m.copy(detail=m.detail+"\u0001"),a))
    reject(rows=listOf(m.copy(detail=m.detail+"\u202e"),a))
    reject(rows=listOf(media("m",0,"x".repeat(49)),a))
    reject(rows=listOf(m.copy(tags=setOf("MEDIA_STOP")),a))
    reject(rows=listOf(m,media("p",5,state="BUFFERING"),a))
    reject(rows=listOf(m,event("n",6,"NOTIFICATION_POSTED"),event("o",5,"WINDOW_CHANGE"),a))
    reject(rows=listOf(m,a.copy(detail="package:com.openai.chatgpt|package:com.android.chrome")))
    reject(rows=listOf(m,a,event("later",11,"MEDIA_IDLE")))
    val motion = Fact(Kind.MOTION, count=67)
    val eye = event("eye",12,"SCREEN_VISUAL","state:changed|motion:67|raw_persist:false|cloud:false",tags=setOf("VISUAL_CHANGE"))
    val lines = owners.map { RavenMetaSceneOS.joinMotion(motion,it,"eye",listOf(a,eye)) }
    expect(lines.all { it?.priorKey=="APP_ENTER" && it.priorId=="a" && it.text.contains("67%") }, "motion provenance")
    expect(lines.map { it?.text }.toSet().size==6, "motion owner distinction")
    fun rejectMotion(rows:List<SceneReport>) = expect(RavenMetaSceneOS.joinMotion(motion,"KYU","eye",rows)==null,"motion negative $rows")
    rejectMotion(listOf(a.copy(at=0),eye.copy(at=16000)))
    rejectMotion(listOf(a,event("gap",11,"FOREGROUND_UNAVAILABLE"),eye))
    rejectMotion(listOf(a,event("window",11,"WINDOW_CHANGE"),eye))
    rejectMotion(listOf(a,eye.copy(source="OTHER")))
    rejectMotion(listOf(a,eye.copy(tags=emptySet())))
    rejectMotion(listOf(a,eye.copy(detail=eye.detail.replace("67","68"))))
    rejectMotion(listOf(a,eye.copy(detail=eye.detail.replace("cloud:false","cloud:true"))))
    rejectMotion(listOf(a.copy(detail="package:com.unknown.app"),eye))
    for (key in listOf("APP_ENTER","HOME_ENTER","SCREEN_VISUAL","WINDOW_CHANGE",null))
        for (latest in listOf(false,true)) for (mediaAllowed in listOf(false,true)) for (motionAllowed in listOf(false,true)) {
            val expectedJoin = latest && when(key) {
                "APP_ENTER","HOME_ENTER" -> mediaAllowed
                "SCREEN_VISUAL" -> motionAllowed
                else -> false
            }
            expect(RavenMetaSceneOS.joinStillEligible(key,latest,mediaAllowed,motionAllowed)==expectedJoin,
                "sensor-specific post boundary $key/$latest/$mediaAllowed/$motionAllowed")
        }
    println("PASS: $assertions assertions; ${timeline.size} reports over 300s; $positive eligible and $negative invalidated app/Home events; ${outputs.size} distinct joined lines; 25 focused negative controls")
    println(RavenMetaSceneOS.joinReports(app,"KYU","a",listOf(m,a))!!.text)
}
