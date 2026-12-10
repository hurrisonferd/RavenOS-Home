package com.iappyx.launcher.ravenos

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Foreground, one-shot local voice adapter for the existing ChatOS dialog.
 * No background capture, provider credentials, automatic send or new transcript owner.
 * Calls and callbacks run on the Android main thread.
 */
internal class RavenGoblinVoice(
    private val activity: Activity,
    private val owner: String,
    private val foreground: () -> Boolean,
    private val status: (String) -> Unit,
    private val captureChanged: (Boolean) -> Unit
) {
    private val main = Handler(Looper.getMainLooper())
    private val gate = RavenVoiceTurnGate()
    private var recognizer: SpeechRecognizer? = null
    private var expiry: Runnable? = null
    private var tts: TextToSpeech? = null
    private var ready = false
    private var closed = false
    val listening: Boolean get() = recognizer != null
    private fun permitted(): Boolean = activity.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED

    fun listen(idle: Boolean, onDraft: (String) -> Unit) {
        if (closed || !foreground() || !idle) return
        if (listening) { cancelCapture(); status("Microphone stopped."); return }
        stopSpeech()
        if (Build.VERSION.SDK_INT < 31) { status("On-device speech recognition requires Android 12+."); return }
        if (!try { SpeechRecognizer.isOnDeviceRecognitionAvailable(activity) } catch (_: Exception) { false }) {
            status("No on-device recognizer available. Text remains available."); return
        }
        if (!permitted()) {
            RavenPermissionDeck.ensureGoblinVoiceMicrophone(activity)
            status("Microphone permission required. Tap Speak again after granting."); return
        }
        val ticket = gate.start(foreground(), permitted(), idle) ?: return
        try {
            val engine = SpeechRecognizer.createOnDeviceSpeechRecognizer(activity)
            recognizer = engine
            engine.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
                override fun onError(error: Int) {
                    if (recognizer !== engine) return
                    cancelCapture()
                    status("Local speech recognition unavailable. Text remains available.")
                }
                override fun onResults(results: Bundle?) {
                    if (recognizer !== engine) return
                    val raw = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    val accepted = gate.accept(ticket, raw, foreground(), permitted())
                    releaseRecognizer()
                    if (accepted != null) onDraft(accepted)
                    else status("No valid speech draft. Nothing was sent.")
                }
            })
            val timeout = Runnable {
                if (recognizer === engine) { cancelCapture(); status("Microphone timed out.") }
            }
            expiry = timeout
            captureChanged(true)
            status("Listening on device · tap Stop to cancel.")
            engine.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            })
            if (!main.postDelayed(timeout, 12_000L)) timeout.run()
        } catch (_: Exception) {
            cancelCapture()
            status("On-device speech could not start. No cloud fallback.")
        }
    }

    private fun releaseRecognizer() {
        expiry?.let { main.removeCallbacks(it) }
        expiry = null
        val engine = recognizer
        recognizer = null
        try { engine?.cancel() } catch (_: Exception) {}
        try { engine?.destroy() } catch (_: Exception) {}
        captureChanged(false)
    }
    fun cancelCapture() { gate.cancel(); releaseRecognizer() }

    /** Opt in to installed offline system synthesis. These are provisional rate/pitch
     * profiles, not canonical member voice models or cloned voices.
     */
    fun setSpeech(enabled: Boolean) {
        gate.setSpeech(enabled)
        if (closed || !enabled) { stopSpeech(); return }
        if (tts != null) return
        try {
            tts = TextToSpeech(activity.applicationContext) { result ->
                main.post {
                    if (closed) return@post
                    val engine = tts ?: return@post
                    if (result == TextToSpeech.SUCCESS) {
                        ready = try {
                            val local = engine.voices.orEmpty().filter {
                                !it.isNetworkConnectionRequired && it.locale.language == Locale.getDefault().language &&
                                    "notInstalled" !in it.features.orEmpty()
                            }.sortedBy { it.name }.firstOrNull()
                            local != null && engine.setVoice(local) == TextToSpeech.SUCCESS
                        } catch (_: Exception) { false }
                    }
                    if (!ready) {
                        try { engine.shutdown() } catch (_: Exception) {}
                        tts = null
                        if (foreground()) status("No installed offline voice available.")
                    }
                }
            }
        } catch (_: Exception) { ready = false; tts = null; status("Offline voice unavailable.") }
    }

    fun speak(text: String) {
        if (!gate.canSpeak(text, foreground()) || !ready) return
        val engine = tts ?: return
        try {
            if (engine.voice?.isNetworkConnectionRequired != false) return
            val profile = when (owner) {
                "KYU" -> 1.13f to 1.10f
                "PAIMON" -> 1.00f to 0.94f
                "LUMA" -> 1.02f to 0.88f
                "SYLPH" -> 1.16f to 1.15f
                "QIRA" -> 0.95f to 1.00f
                "NYX" -> 0.88f to 0.87f
                else -> return
            }
            if (engine.setPitch(profile.first) != TextToSpeech.SUCCESS ||
                engine.setSpeechRate(profile.second) != TextToSpeech.SUCCESS) return
            if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, java.util.UUID.randomUUID().toString()) != TextToSpeech.SUCCESS)
                status("Offline voice could not speak. Reply retained in text.")
        } catch (_: Exception) { status("Offline voice unavailable. Reply retained in text.") }
    }

    fun stopSpeech() { try { tts?.stop() } catch (_: Exception) {} }
    fun pause() { gate.pause(); releaseRecognizer(); stopSpeech() }
    fun close() {
        closed = true
        gate.close()
        releaseRecognizer()
        stopSpeech()
        try { tts?.shutdown() } catch (_: Exception) {}
        tts = null
        ready = false
    }
}
