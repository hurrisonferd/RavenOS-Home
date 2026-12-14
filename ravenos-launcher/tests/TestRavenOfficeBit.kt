package com.iappyx.launcher.ravenos
fun main() {
    val d = RavenSitcomDirectorOS
    val v = RavenSceneVoice
    val cast = "ATOM KYU PAIMON EDISON YORI NYX LUMA JOKER SYLPH LILITH QIRA".split(" ")
    val lines = mutableSetOf<String>()
    for (actor in cast) for (n in 0..2) {
        val line = requireNotNull(v.officeLine(actor,"ChatGPT",n))
        check(lines.add(line) && line.length <= 132 && line.startsWith("ChatGPT. "))
        check(v.postedStage(actor,line) == n)
        check(v.postedStage(actor,line.dropLast(1)) == -1)
    }
    check(v.officeLine("UNKNOWN","Chrome",0)==null && v.officeLine("ATOM"," ",1)==null)
    fun post(id:String,actor:String,n:Int,time:Long) {
        val line = requireNotNull(v.officeLine(actor,"Chrome",n))
        d.markScenePosted(id,actor,"APP_ENTER",v.postedStage(actor,line),time)
    }
    d.clear()
    check(d.officeStage(0)==0)
    post("a","ATOM",0,100)
    post("a","ATOM",0,200)
    check(d.officeStage(300)==1)
    d.markScenePosted("x","KYU","MEDIA_SESSION",1,400)
    check(d.officeStage(400)==1)
    post("b","EDISON",1,11000)
    check(d.officeStage(21000)==2)
    post("c","KYU",2,22000)
    check(d.officeStage(32000)==-1 && d.officeStage(322000)==0)
    post("d","KYU",0,323000)
    check(d.officeStage(414000)==0)
    post("e","ATOM",0,420000)
    repeat(4){d.markScenePosted("other-$it","YORI","HOME_ENTER")}
    check(d.officeStage(421000)==0)
    post("f","ATOM",0,430000)
    check(d.ratePosted("f",RavenSitcomDirectorOS.Feedback.WRONG))
    check(d.officeStage(430001)==0)
    d.clear()
    check(d.officeStage(0)==0)
    println("PASS 33 distinct lines, handoff, duplicate, cooldown, expiry, feedback, reset")
}
