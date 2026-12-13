package com.iappyx.launcher.ravenos
import java.util.concurrent.AbstractExecutorService
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import java.util.concurrent.RejectedExecutionException
import java.util.ArrayDeque
class Manual : AbstractExecutorService() {
    val tasks = ArrayDeque<Runnable>()
    var stopped = false
    override fun execute(command: Runnable) { if (stopped) throw RejectedExecutionException(); tasks.add(command) }
    override fun shutdown() { stopped = true }
    override fun shutdownNow(): MutableList<Runnable> { stopped=true; val all=tasks.toMutableList(); tasks.clear(); return all }
    override fun isShutdown()=stopped
    override fun isTerminated()=stopped && tasks.isEmpty()
    override fun awaitTermination(timeout:Long,unit:TimeUnit)=isTerminated
    fun run() { tasks.removeFirst().run() }
}
fun main() {
    var now=100L; val work=Manual(); val ui=Manual(); val seen=mutableListOf<String>(); val called=mutableListOf<String>()
    val q=RavenCommentaryWorker<String,String>(ui,{now},work)
    fun submit(s:String, ttl:Long=100L)=q.submit(s,ttl,{called.add(it);it.uppercase()},{seen.add(it)})
    var checks=0
    fun ok(v:Boolean) { check(v){"case ${checks+1}"};checks++ }
    ok(submit("a"));ok(submit("b"));ok(work.tasks.size==1 && called.isEmpty());work.run();ok(called==listOf("b") && seen.isEmpty());ui.run();ok(seen==listOf("B"))
    submit("c");work.run();q.invalidate();ui.run();ok(seen==listOf("B"))
    submit("d",1);now+=2;work.run();ok("d" !in called)
    submit("e",1);work.run();now+=2;ui.run();ok("E" !in seen)
    q.submit("f",100,{throw IllegalArgumentException()},{seen.add(it)});work.run();ok(ui.tasks.isEmpty())
    q.submit("g",100,{null},{seen.add(it)});work.run();ok(ui.tasks.isEmpty())
    q.submit("h",100,{submit("i");"H"},{seen.add(it)});work.run();ui.run();ok("H" !in seen && seen.last()=="I")
    submit("j");work.run();submit("k");ui.run();ok("J" !in seen);work.run();ui.run();ok(seen.last()=="K")
    ok(!submit("bad",0));ok(!submit("bad",60001));submit("l");work.run();q.close();ui.run();ok("L" !in seen);ok(!submit("m"))
    println("COMMENTARY_WORKER: $checks/$checks PASS")
}
