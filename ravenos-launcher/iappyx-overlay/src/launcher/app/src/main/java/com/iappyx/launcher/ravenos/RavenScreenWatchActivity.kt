package com.iappyx.launcher.ravenos

import android.app.Activity
import android.app.AlertDialog
import android.widget.Toast
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.core.content.ContextCompat

/**
 * Tiny consent trampoline for Goblin Eye.
 * Android owns the screen-capture consent UI; RavenOS never caches or reuses a grant.
 */
class RavenScreenWatchActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (RavenScreenWatchService.isActive(this)) {
            RavenScreenWatchService.stop(this)
            finish()
            return
        }
        if (savedInstanceState?.getBoolean("consent_launched") == true) {
            consentLaunched = true
            semanticTopics = savedInstanceState.getBoolean("semantic_topics", false)
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Start Goblin Eye?")
            .setMessage("Stop Gemini Live screen sharing or any other screen share first. In Android's chooser, select only the app you want to share (for example ChatGPT). Goblin Eye cannot inspect another app's projection status. No screen data is sent. Choose local topics only if you want automatic, local OCR topic commentary. No raw text is retained.")
            .setNegativeButton("Cancel") { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .setPositiveButton("Other sharing stopped") { _, _ -> requestCapture() }
            .setNeutralButton("With local topics") { _, _ -> semanticTopics = true; requestCapture() }
            .show()
    }

    private var consentLaunched = false
    private var semanticTopics = false

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("consent_launched", consentLaunched)
        outState.putBoolean("semantic_topics", semanticTopics)
        super.onSaveInstanceState(outState)
    }

    private fun requestCapture() {
        if (consentLaunched) return
        val manager = getSystemService(MediaProjectionManager::class.java) ?: run {
            finish()
            return
        }
        try {
            consentLaunched = true
            startActivityForResult(manager.createScreenCaptureIntent(), REQUEST_CAPTURE)
        } catch (_: Throwable) {
            finish()
        }
    }

    @Deprecated("Deprecated in Android SDK; retained for the system MediaProjection consent result.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CAPTURE && resultCode == RESULT_OK && data != null) {
            val start = Intent(this, RavenScreenWatchService::class.java)
                .setAction(RavenScreenWatchService.ACTION_START)
                .putExtra(RavenScreenWatchService.EXTRA_RESULT_CODE, resultCode)
                .putExtra(RavenScreenWatchService.EXTRA_RESULT_DATA, data)
                .putExtra(RavenScreenWatchService.EXTRA_SEMANTIC_TOPICS, semanticTopics)
            try { ContextCompat.startForegroundService(this, start) } catch (_: Exception) {
                Toast.makeText(this, "Goblin Eye could not start", Toast.LENGTH_SHORT).show()
            }
        }
        finish()
    }

    companion object {
        private const val REQUEST_CAPTURE = 0x4756
    }
}
