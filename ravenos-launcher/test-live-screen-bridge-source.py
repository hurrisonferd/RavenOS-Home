"""Static regression guards. Not an Android device or network test."""
from pathlib import Path
base = Path(__file__).parent
r = base / "iappyx-overlay/src/launcher/app/src/main/java/com/iappyx/launcher/ravenos"
service = (r / "RavenScreenWatchService.kt").read_text()
activity = (r / "RavenScreenWatchActivity.kt").read_text()
overlay = (r / "RavenGoblinVisionOverlay.kt").read_text()
ocr = (r / "RavenGoblinReadOS.kt").read_text()
patch = (base / "patch-ravenos-whole-phone.py").read_text()
assert "return START_STICKY" not in service
assert "Intent.ACTION_SCREEN_OFF" in service
assert "onCapturedContentResize" in service and "onCapturedContentVisibilityChanged" in service
assert "projection?.stop()" in service and "virtualDisplay?.release()" in service
assert "android:noHistory=\"false\"" in patch
assert "Other sharing stopped" in activity
assert "createScreenCaptureIntent()" in activity
assert "RavenGoblinReadOS.submit" not in service
assert "RavenOfficeBarService.signal" not in ocr
assert "semanticTopics = intent.getBooleanExtra(EXTRA_SEMANTIC_TOPICS, false)" in service
assert "now - lastTopicAt >= 15_000L" in service
assert "epoch == topicEpoch" in service and "instance === this@RavenScreenWatchService" in service
assert "RavenDialogueContextOS.ambientTopic(it.text)" in ocr
assert "topic_sample:$epoch" in service and "currentTopic = null" in service
assert "semanticTopics = true; requestCapture()" in activity
assert 'putString("last_text"' not in ocr and "putString(KEY_TEXT" not in ocr
assert "Mode.CHIP -> Mode.COMMENT" in overlay
assert "Mode.COMMENT -> Mode.FEED" in overlay and "Mode.FEED -> Mode.CHIP" in overlay
assert "Destination: none (provider not connected)" in overlay
assert "RavenOfficeBarService.signal" not in overlay
assert "FLAG_SECURE" in overlay and "previewBitmap?.recycle()" in overlay
print("LIVE_SCREEN_BRIDGE_STATIC_BOUNDARIES_PASS; Android compile and device behavior are separate")
assert "FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_SECURE" not in overlay
assert "setPreviewSecure(true)" in overlay and "setPreviewSecure(false)" in overlay
assert "Receiving permitted pixels" in service and "Screen changed · local pixels only" in service
assert "RavenScreenWatchService.status(context)" in overlay
assert "pendingReaction = null" in overlay
print("EYE_STATUS_AND_PREVIEW_SCOPE_STATIC_PASS")

login = (r / "RavenGridLoginActivity.kt").read_text()
assert "FLAG_SECURE" not in login and "setFlags(" not in login
assert "previewCleanupBlocked = true" in overlay and "root?.visibility = View.GONE" in overlay
assert "manager.removeViewImmediate(view)" in overlay and "private_preview_cleanup_pending" in overlay
assert "if (previewCleanupBlocked) return" in overlay
canary = (base / "device-canary.sh").read_text()
assert canary.index("certificate mismatch") < canary.index('adb install -r')
assert canary.index("INSPECT_ONLY: no installation performed") < canary.index('adb install -r')
assert canary.index("installed APK backup differs") < canary.index('adb install -r')
print("SCREENSHOT_AND_INSTALL_SAFETY_STATIC_PASS; real Galaxy screenshots and signer comparison pending")


# Goblin Voice local-only adapter boundaries and manifest transformation.
import ast
import re
import xml.etree.ElementTree as ET
voice = (r / "RavenGoblinVoice.kt").read_text()
dialog = (r / "RavenLocalChatDialog.kt").read_text()
session = (r / "RavenLocalChatSession.kt").read_text()
assert "createOnDeviceSpeechRecognizer(activity)" in voice
assert "createSpeechRecognizer(" not in voice
assert "isNetworkConnectionRequired" in voice
assert "SpeechRecognizer.RESULTS_RECOGNITION" in voice
assert "gate.accept(ticket, raw, foreground(), permitted())" in voice
assert "engine?.destroy()" in voice and "12_000L" in voice
assert "voice.close()" in dialog and "voice.pause()" in dialog
assert "Review speech draft, then Send. Nothing sent yet." in dialog
assert "RavenScreenWatchService.latestMotion(activity)" in dialog
assert "eyeMotion: RavenCommentaryContext.Motion? = null" in session
assert "Last fresh Goblin Eye motion category (not image or content): " in session
manifest_source = (base / "apply-ravenos-overlay.py").read_text()
node = next(n for n in ast.parse(manifest_source).body
            if isinstance(n, ast.FunctionDef) and n.name == "patch_goblin_voice_manifest")
ns = {"re": re}
exec(compile(ast.Module(body=[node], type_ignores=[]), "<manifest-function>", "exec"), ns)
patch_voice = ns["patch_goblin_voice_manifest"]
start = '<manifest xmlns:android="http://schemas.android.com/apk/res/android">\n'
end = '    <application android:label="preserve" />\n</manifest>'
name = "{http://schemas.android.com/apk/res/android}name"
a, b, mic = "android.speech.RecognitionService", "android.intent.action.TTS_SERVICE", "android.permission.RECORD_AUDIO"
fixtures = [start + end,
            start + '    <queries><package android:name="other" /></queries>\n' + end,
            start + f'    <uses-permission android:name="{mic}" />\n    <queries><intent><action android:name="{a}" /></intent></queries>\n' + end]
for i, fixture in enumerate(fixtures):
    out = patch_voice(fixture)
    root = ET.fromstring(out)
    assert [e.get(name) for e in root.findall("uses-permission")].count(mic) == 1
    assert [e.get(name) for e in root.findall("queries/intent/action")].count(a) == 1
    assert [e.get(name) for e in root.findall("queries/intent/action")].count(b) == 1
    assert root.find("application").get("{http://schemas.android.com/apk/res/android}label") == "preserve"
    assert patch_voice(out) == out
    if i == 1:
        assert root.find("queries/package").get(name) == "other"
for invalid in [start + "</manifest>", start + "    <queries />\n" + end]:
    try:
        patch_voice(invalid)
    except SystemExit:
        pass
    else:
        raise AssertionError("unsupported manifest accepted")
print("GOBLIN_VOICE_STATIC_AND_MANIFEST_BOUNDARIES_PASS; Android speech and audio behavior untested")


# Explicit local OCR stays within the existing secure, expiring preview.
read = overlay.split("private fun readScreenPreview(context: Context)", 1)[1].split("private fun clearInterpretation()", 1)[0]
clear = overlay.split("private fun clearPreview()", 1)[1].split("private fun detachPreviewWindow", 1)[0]
assert "RavenGoblinReadOS.readPreview(context, bitmap)" in read
assert overlay.count("RavenGoblinReadOS.readPreview(") == 1
assert "setOnClickListener { readScreenPreview(context) }" in overlay
assert "generation != previewGeneration || previewBitmap !== bitmap || !waitingRead" in read
assert read.count("RavenScreenWatchService.canReadPreview()") == 2
assert read.count("RavenGoblinReadOS.isEnabled(context)") == 2
assert read.count("setPreviewSecure(true)") == 2
assert "take(600)" in read and "nothing sent" in read
assert "RavenOfficeBarService" not in read and "RavenLlamaLocalProvider" not in read
assert clear.index('previewStatus?.text = ""') < clear.index("setPreviewSecure(false)")
assert "waitingRead = false" in clear
assert "return active && !service.stopping && service.contentVisible && service.unlocked()" in service
print("EYE_EXPLICIT_OCR_STATIC_PASS; device OCR and semantic inference untested")

# Wave 18: explicit interpretation and resident isolation are separate from OCR.
interpret = overlay.split("private fun interpretScreenPreview(context: Context)", 1)[1].split("private val handler", 1)[0]
remember = overlay.split("private fun remember(", 1)[1].split("private fun renderCurrent(", 1)[0]
assert "RavenLlamaLocalProvider.run(turn.request)" in interpret
assert "lastMember?.id != owner" in interpret
assert "generation != previewGeneration || previewBitmap !== bitmap" in interpret
assert "previewExcerpt = null" in interpret
assert "setOnClickListener { interpretScreenPreview(context) }" in overlay
assert "lastMember?.id != member.id" in remember
assert remember.index("clearPreview()") < remember.index("lastMember = member")
assert "clearInterpretation()" in clear and "previewExcerpt = null" in clear
print("EYE_INTERPRETATION_STATIC_SCOPE_PASS; native lifecycle and loopback trust remain separate")


# Native media conversation: public synthetic source boundaries only.
media_adapter = (r / "RavenPhoneSceneMediaAdapter.kt").read_text()
assert "if (!consent" in media_adapter
assert media_adapter.index("if (!consent") < media_adapter.index("getActiveSessions")
assert "singleOrNull()" in media_adapter
assert "isNotificationListenerAccessGranted(listener)" in media_adapter
assert "SystemClock.elapsedRealtime()" in media_adapter
assert "transportControls" not in media_adapter
assert "shareMedia.isChecked && foreground()" in dialog
assert "session.clearMediaContext()" in dialog
assert "RavenPhoneSceneOS.readSharedMedia(activity, true)" in dialog
assert "localOnly = true" in session
# Ordinary history is an independent, bounded buffer. Keep both request encodings
# tied to that buffer, and retain only successful non-local, non-sensor turns.
assert 'private val ordinaryTurns = ArrayList<Turn>()' in session
begin = session.split('fun begin(raw:', 1)[1].split('fun beginEyeInterpretation(', 1)[0]
assert begin.count('ordinaryTurns.forEach { turn ->') == 2
assert 'turns.forEach' not in begin and 'turns.takeLast' not in begin
assert 'window == null && eyeMotion == null).also' in begin
finish = session.split('fun finish(expected:', 1)[1].split('data class Media(', 1)[0]
assert finish.count('ordinaryTurns += turn') == 1
assert '''if (!localOnly && expected.retainOrdinary) {
                ordinaryTurns += turn
                while (ordinaryTurns.size > 2) ordinaryTurns.removeAt(0)
            }''' in finish
assert session.count('ordinaryTurns +=') == 1
assert session.count('ordinaryTurns.add') == 0
assert 'turns.isNotEmpty() || ordinaryTurns.isNotEmpty()' in session
assert 'turns.clear(); ordinaryTurns.clear(); pose = BodyPose.CLOSED' in session
print("MEDIA_CONTEXT_STATIC_BOUNDARIES_PASS; permission and timing behavior require device testing")


# Omni Awareness is inspection, not an authority or observation grant.
awareness = (r / "RavenAwarenessStatus.kt").read_text()
permission_deck = (r / "RavenPermissionDeck.kt").read_text()
system_deck = (r / "RavenSystemDeckPane.kt").read_text()
assert len(re.findall(r'lane\("[^"]+"', awareness)) == 20
assert 'Lane(name, availability, consent, execution, "Not assessed", evidence)' in awareness
assert "cannot retrieve window content" in awareness
inspect = permission_deck.split("fun showOmniAwareness", 1)[1].split("private fun safeStart", 1)[0]
assert "snapshot.omniAwarenessText()" in inspect
assert "requestPermissions" not in inspect
assert "RavenPermissionDeck.showOmniAwareness(activity)" in system_deck
assert "canonicalIntent(expected.raw)" in session and "120_000L" in session
print("OMNI_AWARENESS_STATIC_PASS; inventory is not live sensor evidence")
