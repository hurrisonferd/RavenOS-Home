package com.iappyx.launcher.ravenos

fun main() {
    val cast = RavenOfficeRegistry.routableMembers.map { it.id }
    val bank = RavenSceneVoice
    val director = RavenSitcomDirectorOS
    val events = listOf("APP_ENTER", "NOTIFICATION_POSTED", "SCREEN_VISUAL", "HOME_ENTER", "MEDIA_SESSION", "SYSTEM_DECK_OPENED")
    check(cast.size == 25)
    val lines = mutableSetOf<String>()
    for (id in cast) {
        for (event in events) {
            director.clear()
            val steps = if (event in events.take(3)) 2 else 1
            repeat(steps) { expected ->
                val turn = director.motifCount(id,event)
                check(turn == expected)
                val line = requireNotNull(bank.castLine(id,event,turn,"Chrome",27,"Inside The TV"))
                check(line.length in 4..180 && lines.add(line)) { "$id $event $line" }
                check(("Chrome" in line) == (event == "APP_ENTER"))
                check(("27%" in line) == (event == "SCREEN_VISUAL"))
                check(("Inside The TV" in line) == (event == "MEDIA_SESSION"))
                check(director.motifCount(id,event) == turn)
                repeat(2) { director.markScenePosted("id-$expected",id,event) }
                check(director.motifCount(id,event) == turn + 1)
            }
        }
        check(bank.castLine(id,"NOTIFICATION_REMOVED",0) == null)
        check(bank.castLine(id,"SCREEN_VISUAL",0,motion=17) == null)
        check(bank.castLine(id,"SCREEN_VISUAL",0,motion=101) == null)
        check(bank.castLine(id,"MEDIA_SESSION",0,title="X|state:PLAYING") == null)
        check(bank.castLine(id,"MEDIA_SESSION",0,title="X\u202e") == null)
        check(bank.castLine(id,"APP_ENTER",0,"X\n") == null)
        check(bank.castLine(id,"NOTIFICATION_POSTED",1,"private",50,"sensitive") ==
            bank.castLine(id,"NOTIFICATION_POSTED",1))
        check(bank.castLine(id,"APP_ENTER",0)!!.startsWith("App switch."))
    }
    for (member in RavenOfficeRegistry.members.filterNot { it.routable })
        for(event in events) check(bank.castLine(member.id,event,0,"Chrome",80,"Music") == null)
    check(bank.castLine("YORK","HOME_ENTER",0)==bank.castLine("YORI","HOME_ENTER",0))
    check(lines.size==225)
    val topics = mapOf("animation frames" to "ANIMATION", "quest loot" to "GAME", "anime episode" to "SHOW")
    for ((sample,topic) in topics) {
        check(RavenDialogueContextOS.ambientTopic(sample)==topic)
        check(RavenDialogueContextOS.ambientTopic("password "+sample)==null)
        val responses=cast.mapNotNull { bank.topicLine(it,topic) }
        check(responses.distinct().size==5 && responses.all { it.length<=150 })
    }
    check(RavenDialogueContextOS.ambientTopic("inventory")==null)
    println("PASS ${cast.size} routed speakers, ${lines.size} distinct lines, posted-turn and privacy checks")
}
