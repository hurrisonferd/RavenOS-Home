package com.iappyx.launcher.ravenos

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/** Explicit, diagnostic-only OAuth journey. No persisted tokens, enrollment or media authority. */
private object GridLogin {
    const val CLIENT = "c1c721de-2887-4e57-8745-010c61f070cc"
    val attempt = RavenOAuthAttempt { SystemClock.elapsedRealtime() }
}

class RavenGridLoginActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val status = TextView(this).apply { text = "GridMCP login check. No screen, microphone or device access." }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(status)
            addView(Button(this@RavenGridLoginActivity).apply {
                text = "Sign in to GridMCP"
                setOnClickListener {
                    val launch = GridLogin.attempt.begin(GridLogin.CLIENT)
                    if (launch == null) { status.text = "Login unavailable"; return@setOnClickListener }
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(launch.url)).addCategory(Intent.CATEGORY_BROWSABLE))
                        status.text = "Complete sign-in in your browser."
                    } catch (_: Exception) { GridLogin.attempt.cancel(); status.text = "Browser unavailable" }
                }
            })
            addView(Button(this@RavenGridLoginActivity).apply {
                text = "Cancel login"
                setOnClickListener { GridLogin.attempt.cancel(); finish() }
            })
        })
    }
}

class RavenGridLoginCallbackActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val status = TextView(this).apply { text = "Checking GridMCP login…" }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(status)
            addView(Button(this@RavenGridLoginCallbackActivity).apply { text = "Close"; setOnClickListener { finish() } })
        })
        val raw = intent.takeIf { it.action == Intent.ACTION_VIEW }?.dataString
        val exchange = raw?.let { GridLogin.attempt.acceptCallback(it) }
        intent.data = null // No callback data needed after validation.
        if (exchange == null) { status.text = "Invalid or expired login. Restart from Goblin Vision Control."; return }
        Thread {
            val result = try { GridAuthCanary.run(exchange) } catch (_: Exception) { "Login check failed. No media or device access enabled." }
            runOnUiThread { if (!isFinishing && !isDestroyed) status.text = result }
        }.start()
    }
}

private object GridAuthCanary {
    private const val RESOURCE = "https://sbzuxijvffumsmrdjeik.supabase.co/functions/v1/grid-mcp"
    private const val TOKEN = "https://sbzuxijvffumsmrdjeik.supabase.co/auth/v1/oauth/token"
    private fun post(url: String, body: String, type: String, token: String? = null, protocol: String? = null): String {
        require(url == TOKEN || url == RESOURCE)
        val connection = URL(url).openConnection() as HttpsURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 8000
            connection.readTimeout = 8000
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", type)
            connection.setRequestProperty("Accept", if (url == RESOURCE) "application/json, text/event-stream" else "application/json")
            if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
            if (protocol != null) connection.setRequestProperty("MCP-Protocol-Version", protocol)
            val bytes = body.toByteArray(Charsets.UTF_8)
            connection.setFixedLengthStreamingMode(bytes.size)
            connection.outputStream.use { it.write(bytes) }
            val code = connection.responseCode
            require(code == 200 || code == 202 || code == 204)
            if (code != 200) return ""
            require(connection.contentType?.substringBefore(';')?.trim() == "application/json")
            return connection.inputStream.use { input ->
                val out = ByteArrayOutputStream(); val chunk = ByteArray(4096)
                while (true) { val n = input.read(chunk); if (n < 0) break; require(out.size() + n <= 65536); out.write(chunk, 0, n) }
                out.toString("UTF-8")
            }
        } finally { connection.disconnect() }
    }
    fun run(exchange: RavenOAuthAttempt.Exchange): String {
        require(exchange.tokenEndpoint == TOKEN)
        val tokenReply = JSONObject(post(TOKEN, exchange.formBody, "application/x-www-form-urlencoded"))
        require(tokenReply.optString("token_type").equals("bearer", ignoreCase = true))
        val token = tokenReply.getString("access_token")
        require(token.length in 20..8192 && token.matches(Regex("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+")))
        val init = JSONObject(post(RESOURCE, """{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-11-25","capabilities":{},"clientInfo":{"name":"Meta Goblin login canary","version":"0.9.3-candidate"}}}""", "application/json", token))
        require(init.getInt("id") == 1 && !init.has("error"))
        val details = init.getJSONObject("result")
        require(details.getJSONObject("serverInfo").getString("name") == "GridMCP")
        val protocol = details.getString("protocolVersion")
        require(protocol in setOf("2025-11-25", "2025-06-18", "2025-03-26", "2024-11-05"))
        post(RESOURCE, """{"jsonrpc":"2.0","method":"notifications/initialized"}""", "application/json", token, protocol)
        val check = JSONObject(post(RESOURCE, """{"jsonrpc":"2.0","id":2,"method":"tools/call","params":{"name":"grid_status","arguments":{}}}""", "application/json", token, protocol))
        require(check.getInt("id") == 2 && !check.has("error"))
        val result = check.getJSONObject("result"); require(!result.optBoolean("isError", false))
        val receipt = JSONObject(result.getJSONArray("content").getJSONObject(0).getString("text"))
        require(receipt.getString("carrier") == "META_GOBLIN" && receipt.getString("status") == "FIXTURE_READY" && receipt.getString("effect_authority") == "NONE" && !receipt.getBoolean("private_data"))
        return "GridMCP authenticated fixture accepted. No media, private context or device authority enabled."
    }
}
