package com.iappyx.launcher.ravenos
fun main() {
    val p = RavenCommentaryProvider
    val req = RavenCommentaryProvider.Request("KYU", "MEDIA_SESSION", "DISPATCH", listOf("fixture"))
    fun proposal(owner:String, text:String?) = RavenCommentaryProvider.Proposal(owner,text)
    var n=0
    fun ok(v:Boolean) { check(v) { "case ${n+1}" }; n++ }
    ok(p.current()==null)
    ok(p.accept(req,null)==null)
    ok(p.accept(req,proposal("ATOM","Hello"))==null)
    ok(p.accept(req,proposal("KYU",null))==null)
    ok(p.accept(req,proposal("KYU","  "))==null)
    ok(p.accept(req,proposal("KYU","a\u0000b"))==null)
    ok(p.accept(req,proposal("KYU","a".repeat(197)))==null)
    ok(p.accept(req,proposal("KYU","a".repeat(196)))?.length==196)
    ok(p.accept(req,proposal("KYU","  Hello\n Raven  "))=="Hello Raven")
    p.installLocal(RavenCommentaryProvider.LocalModel { RavenCommentaryProvider.Proposal(it.owner, "fixture response") })
    ok(p.accept(req,p.current()?.infer(req))=="fixture response")
    p.installLocal(null)
    ok(p.current()==null)
    val reusable = RavenCommentaryProvider.LocalModel { RavenCommentaryProvider.Proposal(it.owner, "fixture response") }
    p.installLocal(reusable)
    val first = checkNotNull(p.snapshot())
    ok(p.isCurrent(first))
    ok(first.model === reusable)
    p.installLocal(null)
    ok(!p.isCurrent(first) && p.snapshot()==null)
    p.installLocal(reusable)
    val second = checkNotNull(p.snapshot())
    ok(!p.isCurrent(first) && p.isCurrent(second))
    p.installLocal(reusable)
    ok(!p.isCurrent(second))
    p.installLocal(null)
    ok(p.snapshot()==null)
    println("COMMENTARY_PROVIDER: $n/$n PASS")
}
