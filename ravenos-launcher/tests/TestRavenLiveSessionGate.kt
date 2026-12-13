package com.iappyx.launcher.ravenos

import java.security.KeyPairGenerator
import java.security.Signature
import java.nio.charset.StandardCharsets.UTF_8
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import com.iappyx.launcher.ravenos.RavenLiveSessionGate as Gate

fun main() {
    // Test-only RSA key and serialization, NOT a proposed production Blackwall grant format.
    val key = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
    fun bytes(s: Gate.Scope): ByteArray {
        val out=ByteArrayOutputStream()
        DataOutputStream(out).use { d ->
            for (v in listOf(s.session,s.member,s.provider,s.sourceRevision,s.roleContextHash,s.voiceProfile,s.mode,s.consentId,s.revocationEpoch,s.expiresAt,s.microphoneAllowed,s.captureScope,s.metadataAllowed,s.audience)) {
                if(v==null) d.writeInt(-1) else { val b=v.toString().toByteArray(UTF_8); d.writeInt(b.size); d.write(b) }
            }
        }
        return out.toByteArray()
    }
    fun sign(s: Gate.Scope): ByteArray = Signature.getInstance("SHA256withRSA").run { initSign(key.private); update(bytes(s)); sign() }
    var epoch: Long? = 7; var now = 1000L; var authenticated = true
    var currentClaims: Gate.Scope? = null
    val settled = Gate.SyncCoordinate("a".repeat(40), "b".repeat(64))
    var ownerCoordinate: Gate.SyncCoordinate? = settled
    var revokeDuringSync = false

    val verifier = object: Gate.OwnerVerifier {
        override fun verify(signedGrant: ByteArray): Gate.Scope? {
            val s = currentClaims ?: return null
            if (!authenticated) return null
            return if(Signature.getInstance("SHA256withRSA").run { initVerify(key.public); update(bytes(s)); verify(signedGrant) }) s else null
        }
        override fun currentEpoch(consentId: String): Long? = epoch
        override fun settledSync(scope: Gate.Scope): Gate.SyncCoordinate? {
            if(revokeDuringSync) epoch = (epoch ?: 0) + 1
            return ownerCoordinate
        }
    }
    var lastPayload = byteArrayOf(); val actions = mutableListOf<String>(); var closeOk = true; var openOk = true; var sendOk = true
    val transport = object: Gate.Transport {
        override fun closeAndDrain(): Boolean { actions.add("close"); return closeOk }
        override fun open(scope: Gate.Scope): Boolean { actions.add("open:${scope.session}"); return openOk }
        override fun send(scope: Gate.Scope, media: Gate.Media, captureScope: String?, bytes: ByteArray): Boolean { actions.add("send:${scope.session}:$media"); lastPayload = bytes.copyOf(); return sendOk }
    }
    val gate = Gate({now},verifier,transport)
    val s = Gate.Scope("s1","KYU","gemini","a".repeat(40),"c".repeat(64),"voice","LIVE_VISION","grant",7,100000,false,"selected-app",false,"ravenos-live-launcher")
    var n = 0
    fun checkCase(x: Boolean) { check(x) { "case ${n+1}" }; n++ }
    fun arm(x: Gate.Scope): Boolean { currentClaims=x; return gate.arm(x,sign(x)) }
    fun send(x: Gate.Scope, m: Gate.Media, capture: String?=null)=gate.send(x,m,capture,when(m) {
        Gate.Media.SCREEN_JPEG -> byteArrayOf(0xff.toByte(),0xd8.toByte(),0xff.toByte(),0xd9.toByte())
        Gate.Media.AUDIO_PCM -> byteArrayOf(0,0)
        else -> byteArrayOf(1)
    })
    currentClaims=s
    checkCase(!gate.arm(s,byteArrayOf(0)))
    checkCase(!gate.arm(s.copy(roleContextHash="d".repeat(64)),sign(s)))
    checkCase(arm(s))
    checkCase(actions.takeLast(2)==listOf("close","open:s1"))
    checkCase(send(s,Gate.Media.SEMANTIC))
    checkCase(!send(s,Gate.Media.AUDIO_PCM))
    checkCase(!send(s,Gate.Media.SYNC_METADATA))
    checkCase(!send(s,Gate.Media.SCREEN_JPEG,"other-app"))
    checkCase(send(s,Gate.Media.SCREEN_JPEG,"selected-app"))
    val r=gate.request()!!
    checkCase(gate.request()==null)
    checkCase(gate.accept(Gate.Reply(r.id,s.copy(provider="openai"),"bad"))==null)
    checkCase(gate.accept(Gate.Reply(r.id,s,"ok"))=="ok")
    checkCase(gate.accept(Gate.Reply(r.id,s,"replay"))==null)
    val p=gate.request()!!
    val s2=s.copy(session="s2",microphoneAllowed=true,captureScope=null,metadataAllowed=true)
    checkCase(arm(s2))
    checkCase(actions.takeLast(2)==listOf("close","open:s2"))
    checkCase(gate.accept(Gate.Reply(p.id,s,"stale"))==null)
    checkCase(!send(s,Gate.Media.SEMANTIC))
    checkCase(!send(s2,Gate.Media.SCREEN_JPEG,"selected-app"))
    checkCase(send(s2,Gate.Media.AUDIO_PCM))
    checkCase(!send(s2,Gate.Media.SYNC_METADATA)) // formerly accepted arbitrary raw payload
    checkCase(!gate.sendSettledSync(s, settled)) // stale session
    checkCase(!gate.sendSettledSync(s2, settled.copy(syncDigest="private transcript")))
    checkCase(!gate.sendSettledSync(s2, settled.copy(syncDigest="c".repeat(64))))
    ownerCoordinate=null; checkCase(!gate.sendSettledSync(s2, settled)); ownerCoordinate=settled
    checkCase(gate.sendSettledSync(s2, settled))
    checkCase(lastPayload.toString(UTF_8)=="{\"settled_head\":\""+"a".repeat(40)+"\",\"sync_digest\":\""+"b".repeat(64)+"\"}")
    checkCase(gate.poll())
    epoch=8
    checkCase(!send(s2,Gate.Media.AUDIO_PCM))
    checkCase(actions.last()=="close")
    checkCase(gate.request()==null)
    checkCase(!arm(s2.copy(session="s3")))
    val s4=s2.copy(session="s4",revocationEpoch=8)
    closeOk=false
    val count=actions.count{it.startsWith("open:")}
    checkCase(!arm(s4))
    checkCase(actions.count{it.startsWith("open:")}==count)
    closeOk=true; checkCase(arm(s4))
    checkCase(gate.stop()); checkCase(!arm(s4)) // replay
    val s5=s4.copy(session="s5")
    checkCase(arm(s5)); epoch=null
    checkCase(!send(s5,Gate.Media.SEMANTIC)); checkCase(actions.last()=="close")
    epoch=8; val s6=s4.copy(session="s6")
    checkCase(arm(s6)); authenticated=false
    checkCase(gate.request()==null); checkCase(actions.last()=="close")
    authenticated=true; val s7=s4.copy(session="s7",expiresAt=2000)
    checkCase(arm(s7)); now=2000
    checkCase(!send(s7,Gate.Media.SEMANTIC)); checkCase(actions.last()=="close")
    checkCase(!arm(s4.copy(session="s8",member="SYLPH")))
    checkCase(!arm(s4.copy(session="s9",audience="different")))
    openOk=false; checkCase(!arm(s4.copy(session="s10"))); checkCase(gate.request()==null)
    openOk=true; val s11=s4.copy(session="s11")
    checkCase(arm(s11)); sendOk=false
    checkCase(!send(s11,Gate.Media.SEMANTIC)); checkCase(gate.request()==null)
    sendOk=true
    val s12=s4.copy(session="s12",metadataAllowed=true)
    checkCase(arm(s12)); revokeDuringSync=true
    checkCase(!gate.sendSettledSync(s12,settled)); checkCase(!gate.poll())
    revokeDuringSync=false; epoch=9
    val s13=s12.copy(session="s13",revocationEpoch=9)
    checkCase(arm(s13)); epoch=10
    checkCase(!gate.poll()); checkCase(actions.last()=="close")
    println("$n JVM candidate checks passed; test-only signature key, mock transport, no Android/provider execution")
}
