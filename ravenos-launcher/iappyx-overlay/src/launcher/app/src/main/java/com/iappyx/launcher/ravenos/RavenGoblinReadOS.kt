package com.iappyx.launcher.ravenos

import android.content.Context
import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

/** Local, one-shot preview OCR. No text or bitmap is written or emitted to the Office. */
object RavenGoblinReadOS {
    data class Reading(val text: String, val capturedAt: Long)
    private const val PREFS = "ravenos_goblin_read_v1"
    private const val KEY_ENABLED = "enabled"

    fun isEnabled(context: Context): Boolean = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_ENABLED, enabled).remove("last_text").remove("last_at").apply()
        if (!enabled) RavenGoblinVisionOverlay.clearScreenPreview(context)
    }

    fun clearLegacyReading(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove("last_text").remove("last_at").apply()
    }

    fun compact(context: Context): String = "GOBLIN_READ=" + if (isEnabled(context)) "ON · ASK ONLY" else "OFF"
    // Compatibility for old local consumers: there is deliberately no retained reading.
    fun latest(context: Context, now: Long = System.currentTimeMillis()): Reading? = null
    fun submit(context: Context, bitmap: Bitmap) { bitmap.recycle() }

    /** Consumes the one selected, consent-bound bitmap. Only a fixed topic code leaves OCR. */
    internal fun readAmbientTopic(bitmap: Bitmap, callback: (String?) -> Unit) {
        val recognizer = try { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) } catch (_: Exception) {
            bitmap.recycle(); callback(null); return
        }
        try {
            recognizer.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { callback(RavenDialogueContextOS.ambientTopic(it.text)) }
                .addOnFailureListener { callback(null) }
                .addOnCompleteListener { bitmap.recycle(); recognizer.close() }
        } catch (_: Exception) {
            bitmap.recycle(); recognizer.close(); callback(null)
        }
    }

    fun readPreview(context: Context, bitmap: Bitmap, callback: (String) -> Unit) {
        if (!isEnabled(context)) { callback(""); return }
        val copy = try { bitmap.copy(Bitmap.Config.ARGB_8888, false) } catch (_: Exception) { null }
            ?: run { callback(""); return }
        val recognizer = try { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) } catch (_: Exception) {
            copy.recycle(); callback(""); return
        }
        try {
            recognizer.process(InputImage.fromBitmap(copy, 0))
                .addOnSuccessListener { callback(it.text.take(4000)) }
                .addOnFailureListener { callback("") }
                .addOnCompleteListener { copy.recycle(); recognizer.close() }
        } catch (_: Exception) {
            copy.recycle()
            recognizer.close()
            callback("")
        }
    }
}
