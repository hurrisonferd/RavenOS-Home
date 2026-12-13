package com.iappyx.launcher.ravenos

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Raw Android callbacks become typed local markers before comedy, casting, or presentation. */
object RavenMarkerBus {
    private const val PREFS = "ravenos_marker_bus_v1"
    private const val KEY_RING = "ring"
    private const val MAX_MARKERS = 96

    data class Marker(
        val id: String,
        val key: String,
        val detail: String,
        val source: String,
        val at: Long,
        val salience: Int,
        val tags: Set<String>,
    ) {
        fun toJson(): JSONObject = JSONObject()
            .put("id", id)
            .put("key", key)
            .put("detail", detail)
            .put("source", source)
            .put("at", at)
            .put("salience", salience)
            .put("tags", JSONArray(tags.toList()))
    }

    /** Stage a report; it becomes history only after ComplexEventOS admits it. */
    @Synchronized
    fun emit(context: Context, rawKey: String, detail: String, source: String = "ANDROID"): Marker {
        val key = normalizeKey(rawKey, detail)
        val at = System.currentTimeMillis()
        val tags = deriveTags(key, detail)
        val marker = Marker(
            id = "$at-${stableHash("$key|$detail|$source")}",
            key = key,
            detail = detail.take(520),
            source = source,
            at = at,
            salience = salience(key, tags),
            tags = tags,
        )
        return marker
    }

    /** Single-ring admission transaction. Old unadmitted rows cannot influence new cognition. */
    @Synchronized
    internal fun admit(context: Context, marker: Marker, now: Long): RavenComplexEventOS.Result {
        val history = recent(context, MAX_MARKERS)
        // Reject replay across the full retained ring and preserve append chronology.
        if (history.any { it.id == marker.id } || history.lastOrNull()?.let { it.at > marker.at } == true) {
            return RavenComplexEventOS.Result(0, emptySet(), 0, "REJECTED_HISTORY")
        }
        val result = RavenComplexEventOS.analyzeRecent(history + marker, marker, now)
        if (result.occurrence <= 0) return result
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val ring = JSONArray()
        for (event in (history + marker).takeLast(MAX_MARKERS)) {
            ring.put(event.toJson().put("admitted", true))
        }
        prefs.edit().putString(KEY_RING, ring.toString()).apply()
        return result
    }

    @Synchronized
    fun recent(context: Context, limit: Int = 24): List<Marker> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val ring = readArray(prefs.getString(KEY_RING, null))
        val out = ArrayList<Marker>()
        for (i in 0 until ring.length()) {
            val obj = ring.optJSONObject(i) ?: continue
            if (!obj.optBoolean("admitted", false)) continue
            val tags = linkedSetOf<String>()
            val arr = obj.optJSONArray("tags")
            if (arr != null) for (j in 0 until arr.length()) arr.optString(j).takeIf { it.isNotBlank() }?.let(tags::add)
            out += Marker(
                id = obj.optString("id"),
                key = obj.optString("key"),
                detail = obj.optString("detail"),
                source = obj.optString("source", "ANDROID"),
                at = obj.optLong("at"),
                salience = obj.optInt("salience", 1),
                tags = tags,
            )
        }
        return out.takeLast(limit.coerceIn(1, MAX_MARKERS))
    }

    @Synchronized
    fun clear(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    private fun normalizeKey(raw: String, detail: String): String = when (raw.trim().uppercase()) {
        "FOREGROUND_APP", "FOREGROUND_USAGE", "APP_LAUNCH" -> "APP_ENTER"
        "FOREGROUND_WINDOW" -> "WINDOW_CHANGE"
        "NOTIFICATION", "NOTIFICATION_SENSE" -> if (detail.contains("state:removed", true)) "NOTIFICATION_REMOVED" else "NOTIFICATION_POSTED"
        "MEDIA", "MUSIC" -> if (detail.contains("inactive", true) || detail.contains("stopped", true)) "MEDIA_IDLE" else "MEDIA_ACTIVE"
        "MEDIA_SESSION" -> "MEDIA_SESSION"
        "SCREEN_VISUAL" -> "SCREEN_VISUAL"
        "SCREEN_TEXT" -> "SCREEN_TEXT"
        "POWER" -> "POWER_CHANGED"
        "BATTERY" -> "BATTERY_CHANGED"
        "HOME" -> "HOME_ENTER"
        "ROOM" -> "ROOM_CHANGED"
        "SEARCH" -> "SEARCH_OPENED"
        "SYSTEM_DECK" -> "SYSTEM_DECK_OPENED"
        "APP_UNIVERSE" -> "APP_UNIVERSE_OPENED"
        else -> raw.trim().uppercase().ifBlank { "UNKNOWN" }
    }

    private fun deriveTags(key: String, detail: String): Set<String> {
        val tags = linkedSetOf<String>()
        when {
            key.startsWith("APP_") -> tags += "APP"
            key == "WINDOW_CHANGE" -> {
                tags += "APP"
                tags += "WINDOW"
            }
            key.startsWith("NOTIFICATION") -> tags += "NOTIFICATION"
            key.startsWith("MEDIA") -> tags += "MEDIA"
            key == "SCREEN_VISUAL" -> tags += "VISION"
            key == "SCREEN_TEXT" -> {
                tags += "VISION"
                tags += "TEXT"
            }
            key.startsWith("BATTERY") || key.startsWith("POWER") -> tags += "POWER"
            key.contains("ERROR") || key.contains("FAIL") || key.contains("CONFLICT") -> tags += "ERROR"
            key.contains("HOME") -> tags += "HOME"
        }
        val d = detail.lowercase()
        if (listOf("spotify", "music", "soundcloud", "youtube.music", "audio", "state:playing", "track:").any(d::contains)) tags += "MUSIC"
        if (key == "MEDIA_IDLE" || d.contains("state:paused") || d.contains("state:stopped")) tags += "MEDIA_STOP"
        if (d.contains("state:changed") && key == "SCREEN_VISUAL") tags += "VISUAL_CHANGE"
        if (key == "SCREEN_TEXT" && d.contains("state:visible")) tags += "VISIBLE_TEXT"
        if (key == "SCREEN_TEXT" && d.contains("suppressed_sensitive")) tags += "BOUNDARY"
        if (listOf("github", "gitlab", "termux", "studio", "code", "build").any(d::contains)) tags += "BUILD"
        if (listOf("chrome", "firefox", "browser", "opera", "reddit", "wikipedia").any(d::contains)) tags += "DISCOVERY"
        if (listOf("permission", "settings", "auth", "security", "wallet", "bank").any(d::contains)) tags += "BOUNDARY"
        if (listOf("gmail", "messages", "discord", "slack", "telegram", "whatsapp", "conversation:true").any(d::contains)) tags += "COMMUNICATION"
        if (listOf("low", "critical", "fail", "error", "denied", "alerting:true").any(d::contains)) tags += "ATTENTION"
        if (listOf("success", "passed", "complete", "green", "done").any(d::contains)) tags += "SUCCESS"
        if (listOf("charging", "restored", "recovered").any(d::contains)) tags += "RECOVERY"
        return tags
    }

    private fun salience(key: String, tags: Set<String>): Int {
        var score = 2
        if ("ERROR" in tags) score += 5
        if ("ATTENTION" in tags) score += 3
        if ("SUCCESS" in tags) score += 2
        if ("BOUNDARY" in tags) score += 2
        if ("VISIBLE_TEXT" in tags) score += 2
        if ("VISION" in tags) score += 1
        if (key == "WINDOW_CHANGE") score -= 1
        if (key == "HOME_ENTER" || key == "ROOM_CHANGED" || key == "MEDIA_IDLE") score -= 1
        return score.coerceIn(0, 10)
    }

    private fun readArray(raw: String?): JSONArray = try { JSONArray(raw ?: "[]") } catch (_: Throwable) { JSONArray() }

    private fun stableHash(text: String): String {
        var hash = 0x811C9DC5.toInt()
        for (c in text) {
            hash = hash xor c.code
            hash *= 16777619
        }
        return (hash and Int.MAX_VALUE).toString(16)
    }
}
