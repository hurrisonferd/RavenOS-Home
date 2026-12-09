package com.iappyx.launcher.ravenos
import java.net.URI
import java.net.URLDecoder
import java.security.MessageDigest
import java.util.Base64
fun main() {
    var now = 1000L; val flow = RavenOAuthAttempt { now }; var tests = 0
    fun ck(x:Boolean) { check(x) { "case ${tests+1}" }; tests++ }
    val client="12345678-1234-1234-1234-123456789abc"
    val redirect="com.ravenos.launcher://oauth2redirect/gridmcp"
    fun params(q:String)=q.split('&').associate{val v=it.split('=',limit=2);URLDecoder.decode(v[0],"UTF-8") to URLDecoder.decode(v[1],"UTF-8")}
    fun start()=params(URI(flow.begin(client)!!.url).rawQuery)
    fun cb(s:String, code:String="fixture-code")="$redirect?state=$s&code=$code"
    ck(flow.begin("bad")==null);ck(flow.acceptCallback(cb("x"))==null)
    val p=start();ck(p["code_challenge_method"]=="S256");ck(p["response_type"]=="code");ck(p["redirect_uri"]==redirect);ck(p["client_id"]==client);ck(p["state"]!!.length==43);ck(p["code_challenge"]!!.length==43)
    val exchange=flow.acceptCallback(cb(p["state"]!!))!!;val f=params(exchange.formBody)
    ck(exchange.tokenEndpoint=="https://sbzuxijvffumsmrdjeik.supabase.co/auth/v1/oauth/token");ck(f["grant_type"]=="authorization_code");ck(f["code"]=="fixture-code");ck(f["client_secret"]==null);ck(f["code_verifier"]!!.length==43)
    ck(Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(f["code_verifier"]!!.toByteArray(Charsets.US_ASCII)))==p["code_challenge"])
    ck(flow.acceptCallback(cb(p["state"]!!))==null)
    ck(flow.begin(client)!!.url.contains("https://sbzuxijvffumsmrdjeik.supabase.co/auth/v1/oauth/authorize?"))
    var a=start();ck(a["state"]!=p["state"]);ck(flow.acceptCallback(cb("wrong"))==null);ck(flow.acceptCallback(cb(a["state"]!!))==null)
    a=start();ck(flow.acceptCallback(cb(a["state"]!!).replace("com.ravenos.launcher:","evil:"))==null)
    a=start();ck(flow.acceptCallback(cb(a["state"]!!).replace("/gridmcp","/other"))==null)
    a=start();ck(flow.acceptCallback(cb(a["state"]!!)+"&state=duplicate")==null)
    a=start();ck(flow.acceptCallback(cb(a["state"]!!)+"&code=duplicate")==null)
    a=start();ck(flow.acceptCallback(cb(a["state"]!!)+"#token") == null)
    a=start();ck(flow.acceptCallback(cb(a["state"]!!)+"&iss=https%3A%2F%2Fevil.example")==null)
    a=start();ck(flow.acceptCallback("$redirect?state=${a["state"]}&error=access_denied")==null)
    a=start();now+=300_000;ck(flow.acceptCallback(cb(a["state"]!!))==null)
    a=start();now--;ck(flow.acceptCallback(cb(a["state"]!!))==null)
    a=start();flow.cancel();ck(flow.acceptCallback(cb(a["state"]!!))==null)
    a=start();val b=start();ck(flow.acceptCallback(cb(a["state"]!!))==null);ck(flow.acceptCallback(cb(b["state"]!!))==null)
    a=start();ck(flow.acceptCallback(cb(a["state"]!!).replace("://oauth2redirect",":/oauth2redirect"))==null)
    a=start();ck(flow.acceptCallback(cb(a["state"]!!).replace("://oauth2redirect","://oauth2redirect.evil.example"))==null)
    a=start();ck(flow.acceptCallback(cb(a["state"]!!).replace("://oauth2redirect","://evil@oauth2redirect"))==null)
    a=start();ck(flow.acceptCallback(cb(a["state"]!!).replace("://oauth2redirect","://oauth2redirect:443"))==null)
    val registered="c1c721de-2887-4e57-8745-010c61f070cc"
    val real= params(URI(flow.begin(registered)!!.url).rawQuery)
    ck(real["client_id"]==registered && real["redirect_uri"]==redirect)
    val token=params(flow.acceptCallback(cb(real["state"]!!))!!.formBody)
    ck(token["redirect_uri"]==redirect && token["client_id"]==registered && token["client_secret"]==null)
    println("$tests OAuth PKCE lifecycle checks passed (JVM, no network)")
}
