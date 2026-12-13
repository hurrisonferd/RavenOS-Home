package com.iappyx.launcher.ravenos

fun main() {
    val gate = RavenMediaCallbackGate()
    var checks=0
    fun expect(v:Boolean){check(v);checks++}
    expect(!gate.observe(true,"none",false))
    expect(gate.observe(true,"playing-A",true))
    repeat(100){expect(!gate.observe(true,"playing-A",true))}
    expect(gate.observe(true,"paused-A",false))
    expect(!gate.observe(true,"paused-A",false))
    expect(gate.observe(true,"playing-B",true))
    expect(!gate.observe(false,"private",true))
    expect(gate.observe(true,"playing-B",true))
    gate.clear()
    expect(!gate.observe(true,"paused-B",false))
    expect(gate.observe(true,"playing-B",true))
    expect(!gate.observe(true,"",true))
    expect(gate.observe(true,"playing-B",true))
    println("PASS: $checks media callback deduplication and boundary-reset checks")
}
