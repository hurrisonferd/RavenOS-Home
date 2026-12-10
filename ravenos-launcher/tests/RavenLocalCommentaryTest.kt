package com.iappyx.launcher.ravenos

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress

fun main() {
    var checks = 0
    fun ok(value: Boolean) { check(value) { "case ${checks + 1}" }; checks++ }
    val req = RavenCommentaryProvider.Request("KYU", "MUSIC", "DISPATCH", List(6) { "x".repeat(180) })
    var seen: RavenIntelligenceRequest? = null
    var response = RavenIntelligenceResult(true, "Nice beat!", "fixture")
    var available = true
    val runtime = object : RavenLocalIntelligence {
        override val id = "fixture"
        override val capabilities = setOf(RavenIntelligenceCapability.CHAT)
        override fun isAvailable() = available
        override fun run(request: RavenIntelligenceRequest): RavenIntelligenceResult { seen = request; return response }
    }
    ok(RavenCommentaryProvider.current() == null)
    RavenLocalCommentary.install(runtime)
    val first = checkNotNull(RavenCommentaryProvider.snapshot())
    ok(RavenCommentaryProvider.accept(req, first.model.infer(req)) == "Nice beat!")
    ok(seen?.capability == RavenIntelligenceCapability.CHAT && seen?.context?.isEmpty() == true)
    ok(seen?.prompt?.contains("Resident: KYU\nEvent type: MUSIC") == true)
    ok(seen?.prompt?.substringAfter("Style notes: ")?.count { it == 'x' } == 640)
    available = false; seen = null
    ok(first.model.infer(req) == null && seen == null)
    available = true; response = response.copy(provider = "other")
    ok(first.model.infer(req) == null)
    response = response.copy(provider = "fixture", ok = false)
    ok(first.model.infer(req) == null)
    response = response.copy(ok = true, text = "x".repeat(197))
    ok(RavenCommentaryProvider.accept(req, first.model.infer(req)) == null)
    RavenLocalCommentary.install(null)
    ok(RavenCommentaryProvider.snapshot() == null && !RavenCommentaryProvider.isCurrent(first))
    val c = RavenCommentaryContext
    ok(c.fromSensors(true, true, 0).motion == RavenCommentaryContext.Motion.STILL)
    ok(c.fromSensors(true, false, 17).motion == RavenCommentaryContext.Motion.LOW)
    ok(c.fromSensors(true, true, 18).motion == RavenCommentaryContext.Motion.HIGH)
    ok(c.fromSensors(true, null, 100).motion == RavenCommentaryContext.Motion.HIGH)
    ok(c.fromSensors(true, null, -1).motion == null)
    ok(c.fromSensors(true, null, 101).motion == null)
    ok(c.fromSensors(false, true, 90).motion == null)
    ok(c.fromSensors(null, null, 90).describe().contains("capture_motion=unknown"))
    val owners = listOf("KYU", "PAIMON", "LUMA", "SYLPH", "QIRA", "NYX")
    ok(owners.map { c.notes(it, emptyList()) }.toSet().size == 6)
    ok(c.notes("unknown", listOf("x".repeat(180))).single().length == 160)
    ok(c.notes("kyu", listOf("fallback")) == listOf("fallback"))
    response = response.copy(text = "A quiet moment.")
    RavenLocalCommentary.install(runtime)
    val scoped = req.copy(scene = c.fromSensors(true, false, 18), notes = c.notes("KYU", emptyList()))
    RavenCommentaryProvider.current()?.infer(scoped)
    ok(seen?.prompt?.contains("screen_interactive=true; media_stream_active=false; capture_motion=HIGH") == true)
    RavenLocalCommentary.install(null)
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    var mode = "ok"
    var calls = 0
    server.createContext("/v1/chat/completions") { exchange ->
        calls++
        val body = exchange.requestBody.use { it.readBytes().toString(Charsets.UTF_8) }
        val data = when (mode) { "large" -> "x".repeat(16385); else -> "reply:$body" }.toByteArray()
        val status = when (mode) { "redirect" -> 302; "error" -> 503; else -> 200 }
        if (mode == "redirect") exchange.responseHeaders.add("Location", "/redirected")
        exchange.sendResponseHeaders(status, data.size.toLong())
        exchange.responseBody.use { it.write(data) }
        exchange.close()
    }
    server.createContext("/redirected") { exchange -> calls++; exchange.sendResponseHeaders(200, -1); exchange.close() }
    server.start()
    val client = RavenLoopbackChat(server.address.port)
    try {
        ok(client.post("{}") == "reply:{}")
        ok(client.post("x".repeat(8193)) == null && calls == 1)
        mode = "redirect"; ok(client.post("{}") == null && calls == 2)
        mode = "error"; ok(client.post("{}") == null && calls == 3)
        mode = "large"; ok(client.post("{}") == null && calls == 4)
    } finally { server.stop(0) }
    ok(client.post("{}") == null)
    println("LOCAL_COMMENTARY: $checks/$checks PASS (host bridge and real loopback HTTP fixture; no model)")
}
