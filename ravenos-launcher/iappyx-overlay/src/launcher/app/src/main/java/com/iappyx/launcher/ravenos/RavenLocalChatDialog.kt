package com.iappyx.launcher.ravenos

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.iappyx.launcher.LauncherActivity
import java.util.concurrent.Executor

/** Explicit local conversation pilot in the existing launcher, not a new identity/effect owner. */
internal object RavenLocalChatDialog {
    fun choose(activity: LauncherActivity) {
        val owners = RavenLocalChatSession.OWNERS
        AlertDialog.Builder(activity)
            .setTitle("ChatOS · local text pilot")
            .setItems(owners.toTypedArray()) { _, index ->
                val owner = owners[index]
                AlertDialog.Builder(activity)
                    .setTitle("Talk to $owner locally?")
                    .setMessage("Typed text and the last two successful exchanges go to the loopback server at 127.0.0.1:9931. A separate unchecked option can share the last observed launcher/other-app window category, never the package name. This endpoint is not authenticated; only use a server you trust. No screen, microphone, private memory or commands. Closing clears the launcher session, but the server may log input.")
                    .setPositiveButton("Open chat") { _, _ -> show(activity, owner) }
                    .setNegativeButton("Cancel", null).show()
            }
            .setNegativeButton("Close", null).show()
    }

    private fun show(activity: LauncherActivity, owner: String) {
        val session = RavenLocalChatSession(owner)
        val resident = checkNotNull(RavenCommentaryContext.resident(owner))
        val main = Handler(Looper.getMainLooper())
        val worker = RavenCommentaryWorker<RavenLocalChatSession.Pending, RavenIntelligenceResult>(
            Executor { task -> main.post(task) }, { SystemClock.elapsedRealtime() })
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (16 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
        }
        val transcript = TextView(activity).apply { textSize = 16f; text = "Session only · ${resident.marker} $owner" }
        val shareWindow = android.widget.CheckBox(activity).apply {
            text = "Share recent window category (optional)"
            isChecked = false
        }
        val scroll = ScrollView(activity).apply {
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.TRANSPARENT)
                setStroke((resources.displayMetrics.density).toInt().coerceAtLeast(1), resident.color.toInt())
                cornerRadius = 12 * resources.displayMetrics.density
            }
            val pad = (12 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
            addView(transcript)
        }
        val height = (220 * activity.resources.displayMetrics.density).toInt()
        root.addView(scroll, LinearLayout.LayoutParams(-1, height))
        val input = EditText(activity).apply { hint = "Talk naturally (up to 400 characters)"; maxLines = 4 }
        val status = TextView(activity)
        val send = Button(activity).apply { text = "SEND" }
        root.addView(input)
        root.addView(shareWindow)
        root.addView(send)
        root.addView(status)
        val dialog = AlertDialog.Builder(activity).setTitle("${resident.marker} $owner · ChatOS")
            .setView(root).setNegativeButton("Close", null).create()
        var timeout: Runnable? = null
        var active = true
        fun render() {
            transcript.text = session.history().joinToString("\n\n") { "Raven: ${it.raw}\n${resident.marker} $owner: ${it.reply}" }
                .ifBlank { "Session only · ${resident.marker} $owner" }
        }
        fun reset(message: String) {
            timeout?.let { main.removeCallbacks(it) }
            timeout = null
            send.isEnabled = true
            input.isEnabled = true
            status.text = message
        }
        send.setOnClickListener {
            if (!active) return@setOnClickListener
            val interactive = if (shareWindow.isChecked) try {
                activity.getSystemService(android.os.PowerManager::class.java)?.isInteractive
            } catch (_: Exception) { null } else null
            val window = if (shareWindow.isChecked)
                RavenCommentaryContext.windowObservation.current(SystemClock.elapsedRealtime(), interactive)
            else null
            val pending = session.begin(input.text.toString(), window)
            if (pending == null) {
                status.text = "Enter 1–400 characters; only one message at a time."
                return@setOnClickListener
            }
            send.isEnabled = false
            input.isEnabled = false
            status.text = "Waiting for local model…"
            val submitted = worker.submit(pending, 3_500L, { turn ->
                RavenLlamaLocalProvider.run(turn.request)
            }) { response ->
                if (!active) return@submit
                val text = session.finish(pending, response, RavenLlamaLocalProvider.id)
                if (text != null) { input.setText(""); render(); reset("") }
                else reset("Local reply unavailable or invalid. Your input is still here.")
            }
            if (!submitted) {
                session.cancel(pending)
                reset("Local worker unavailable.")
            } else {
                val expire = Runnable {
                    worker.invalidate()
                    session.cancel(pending)
                    reset("Local reply timed out. Your input is still here.")
                }
                timeout = expire
                if (!main.postDelayed(expire, 3_500L)) expire.run()
            }
        }
        dialog.setOnDismissListener {
            active = false
            timeout?.let { main.removeCallbacks(it) }
            worker.close()
            session.close()
            input.setText("")
            transcript.text = ""
        }
        dialog.show()
    }
}
