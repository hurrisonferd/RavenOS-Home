package com.iappyx.launcher.ravenos

import android.content.Context

/**
 * Fuses current phone evidence into one compact scene-level observation before character comedy.
 * It never upgrades evidence authority: OCR text must come from owner-armed Goblin Read and all
 * other facts come from existing local RavenOS sensors.
 */
object RavenMetaSceneOS {
    data class Beat(val text: String, val family: String)

    internal enum class Kind { APP, WINDOW, HOME, MEDIA, MEDIA_FLAG, MOTION, EYE_STATE, OCR_STATUS, NOTIFICATION }
    internal data class Fact(val kind: Kind, val label: String? = null, val state: String? = null,
        val title: String? = null, val artist: String? = null, val count: Int = 0, val visits: Int = 0)

    // Session-only, exact posted stinger target. Posting is not proof of perception.
    internal data class PostedBit internal constructor(val markerId: String, val owner: String,
        val subject: String, val postedAt: Long)
    // A posted app-only beat earns one chance to join music. Never store the package or title.
    @Volatile private var mediaTurn = false
    internal fun appMediaTurn(): Boolean = mediaTurn
    @Synchronized internal fun noteAppPost(key: String, family: String, spoken: Boolean) {
        if (key == "APP_ENTER" && spoken) {
            mediaTurn = family != "META_ATTRIBUTED_LIVE_MEDIA" && family != "META_ATTRIBUTED_SCENE_JOIN"
        }
    }
    private var postedBit: PostedBit? = null
    private var retirement: Pair<Any, PostedBit>? = null
    private const val KYU_APP_STINGER = " Clipboard cardio! ♡"
    private const val BIT_WINDOW_MS = 180_000L

    @Synchronized internal fun notePostedBit(markerId: String, owner: String, family: String,
        detail: String, dialogue: String, now: Long) {
        if (owner != "KYU" || family != "META_ATTRIBUTED_APP" || markerId.isBlank() || now < 0L ||
            !dialogue.endsWith(KYU_APP_STINGER)) return
        val subject = detail.split('|').map { it.trim() }.filter { it.startsWith("package:") }
            .singleOrNull()?.substringAfter(':')?.takeIf { it.matches(Regex("[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+")) } ?: return
        if (!dialogue.startsWith(appIntro(subject) + " ")) return
        if (retirement?.second?.let { it.owner == owner && it.subject == subject } == true) return
        postedBit = PostedBit(markerId, owner, subject, now)
    }

    @Synchronized internal fun previewPostedBit(owner: String, now: Long): PostedBit? =
        postedBit?.takeIf { it.owner == owner && now >= it.postedAt && now - it.postedAt <= BIT_WINDOW_MS && retirement == null }

    @Synchronized internal fun retirePostedBit(target: PostedBit, owner: String, now: Long): Any? {
        if (previewPostedBit(owner, now) !== target) return null
        return Any().also { retirement = it to target; postedBit = null }
    }

    @Synchronized internal fun releaseRetirement(token: Any?) {
        if (token != null && retirement?.first === token) retirement = null
    }

    @Synchronized internal fun clearPostedBit() { postedBit = null; mediaTurn = false }

    @Synchronized private fun retired(owner: String, subject: String?): Boolean =
        retirement?.second?.let { it.owner == owner && it.subject == subject } == true

    /** Revalidate a prepared beat at the existing posting boundary, after any correction. */
    @Synchronized internal fun filterRetiredPost(owner: String, family: String, detail: String,
        dialogue: String): String {
        if (family != "META_ATTRIBUTED_APP" || owner != "KYU") return dialogue
        val subject = detail.split('|').map { it.trim() }.filter { it.startsWith("package:") }
            .singleOrNull()?.substringAfter(':') ?: return dialogue
        if (!retired(owner, subject) || !dialogue.startsWith(appIntro(subject) + " ")) return dialogue
        return dialogue.removeSuffix(KYU_APP_STINGER)
    }

    /** These lanes require an admitted fact; only the bounded report join may enrich them. */
    internal fun handles(key: String): Boolean = key in setOf("APP_ENTER", "WINDOW_CHANGE", "HOME_ENTER",
        "MEDIA_SESSION", "MEDIA_ACTIVE", "MEDIA_IDLE", "SCREEN_VISUAL", "SCREEN_TEXT",
        "NOTIFICATION_POSTED", "NOTIFICATION_REMOVED", "FOREGROUND_UNAVAILABLE", "USER_PRESENT")

    fun compose(
        context: Context,
        member: RavenOfficeMember,
        marker: RavenMarkerBus.Marker,
        complex: RavenComplexEventOS.Result,
        callback: RavenCallbackMemoryOS.Callback,
        foreground: Boolean = false,
        alerts: Boolean = false,
        eye: Boolean = false,
    ): Beat {
        if (complex.occurrence <= 0) return Beat("", "")
        // Recurrence counts remain in evidence. A diagnostic sentence must never displace the cast.
        if (!handles(marker.key)) return Beat("", callback.family)
        val fact = observe(marker, complex) ?: return Beat("", "")
        // Transient OS chrome is still observed and retained as marker evidence, but does not earn a spoken beat.
        if (fact.kind in setOf(Kind.APP, Kind.WINDOW) && fact.label in transientPackages) return Beat("", "")
        // A routine observation is evidence, not an obligation to interrupt.
        if (fact.kind == Kind.WINDOW) return Beat("", "")
        if (fact.kind == Kind.NOTIFICATION) {
            if (!alerts || fact.state != "posted" || fact.label == null ||
                fact.label in transientPackages || fact.label.startsWith("com.ravenos.launcher") ||
                "ATTENTION" !in marker.tags) return Beat("", "")
            val fields = marker.detail.split('|')
            // Only ranked, interrupting posts. Never interpolate a label, channel, title or body.
            val required = listOf("state:posted","alerting:true","matches_filter:true","ambient:false","ongoing:false")
            if (required.any { token -> fields.singleOrNull { it.substringBefore(':') == token.substringBefore(':') } != token })
                return Beat("", "")
            val line = when (member.id) {
                "KYU" -> "A notification! Whoever installed a doorbell in my office, we need to talk. ♡"
                "ATOM" -> "Dad, a notification. I think the doorbell is the loudest component by volume."
                "PAIMON" -> "A notification arrived. I admire its confidence in its own importance."
                "NYX" -> "A notification. I'm letting the couch answer."
                "JOKER" -> "A notification just slid under the door. We live in a phone. Who built a door?"
                "QIRA" -> "A notification arrived. The envelope stays sealed."
                else -> if (complex.occurrence % 2 == 0) "Another notification. The inbox has learned to knock."
                    else "A notification just knocked on the glass."
            }
            return Beat(line, "META_ATTRIBUTED_ALERT")
        }
        if (fact.kind == Kind.APP && fact.label !in friendlyPackages) {
            if (!foreground || fact.label == null || fact.label.startsWith("com.ravenos.launcher"))
                return Beat("", "")
            val line = when (member.id) {
                "KYU" -> "App switch! I just got the little nameplate straight. ♡"
                "ATOM" -> "Dad, the app changed. I'm putting the office on a swivel."
                "NYX" -> "Different app. Same couch. Excellent."
                "JOKER" -> "The app changed. I was halfway through haunting the last one."
                "PAIMON" -> "Another app. Shall we take the unanswered question with us?"
                else -> if (complex.occurrence % 2 == 0) "App change. Our little ghost gets a new address."
                    else "A new app takes the stage. The office sneaks in through the side door."
            }
            return Beat(line, "META_ATTRIBUTED_SWITCH")
        }
        if (fact.kind == Kind.MOTION && fact.count < 45 &&
            !(eye && fact.count >= 18 && "VISUAL_CHANGE" in marker.tags &&
              marker.detail.split('|').containsAll(listOf("state:changed","cloud:false","raw_persist:false"))))
            return Beat("", "")
        if (fact.kind == Kind.MEDIA && fact.state in setOf("BUFFERING", "CONNECTING")) return Beat("", "")
        if (fact.kind in setOf(Kind.MEDIA_FLAG, Kind.EYE_STATE, Kind.OCR_STATUS)) return Beat("", "")
        if (fact.kind == Kind.APP && fact.visits > 0 && member.id != "KYU") return Beat("", "")
        if (fact.kind == Kind.APP && fact.count < 4 && fact.visits == 0) {
            val line = alternateLine(fact, member.id, complex.occurrence) ?: companionLine(fact, member.id) ?: return Beat("", "")
            return Beat(line, "META_ATTRIBUTED_APP")
        }
        val alternate = alternateLine(fact, member.id, complex.occurrence)
        return alternate?.let { Beat(it, "META_ATTRIBUTED_${fact.kind.name}") } ?: realize(fact, member.id)
    }

    /** Only current marker fields and admitted bounded counts are used. No scene joins or OCR reads. */
    internal fun observe(marker: RavenMarkerBus.Marker, complex: RavenComplexEventOS.Result): Fact? {
        if (complex.occurrence <= 0 || "BOUNDARY" in marker.tags || marker.detail.length > 520) return null
        if (marker.detail.any { it.isISOControl() || Character.getType(it) == Character.FORMAT.toInt() }) return null
        fun field(key: String): String? = marker.detail.split('|').map { it.trim() }
            .filter { it.substringBefore(':').equals(key, true) && ':' in it }.singleOrNull()
            ?.substringAfter(':')?.trim()?.takeIf { it.isNotBlank() }
        fun pkg(): String? = field("package")?.takeIf { it.matches(Regex("[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+")) }
        return when (marker.key) {
            "APP_ENTER" -> pkg()?.let { Fact(Kind.APP, label = it, count = complex.recentSwitches.coerceIn(0, 63),
                visits = if ("RETURN_LOOP" in complex.tags && complex.occurrence in 3..64) complex.occurrence else 0) }
            "WINDOW_CHANGE" -> Fact(Kind.WINDOW, label = pkg())
            "HOME_ENTER" -> Fact(Kind.HOME)
            "MEDIA_SESSION" -> {
                val state = field("state")?.uppercase(java.util.Locale.ROOT)
                if (state !in setOf("PLAYING", "PAUSED", "BUFFERING", "CONNECTING", "STOPPED", "NONE", "SKIP_NEXT", "SKIP_PREVIOUS")) null
                else if (state == "PLAYING" && "MEDIA_STOP" in marker.tags) null
                else Fact(Kind.MEDIA, state = state, title = field("title")?.takeIf { it.length <= 72 },
                    artist = field("artist")?.takeIf { it.length <= 48 })
            }
            "MEDIA_ACTIVE", "MEDIA_IDLE" -> Fact(Kind.MEDIA_FLAG, state = if (marker.key == "MEDIA_ACTIVE") "active" else "idle")
            "SCREEN_VISUAL" -> {
                val state = field("state")
                val motion = field("motion")?.toIntOrNull()?.takeIf { it in 0..100 }
                when {
                    state == "armed" -> Fact(Kind.EYE_STATE, state = "armed")
                    state?.startsWith("stopped") == true -> Fact(Kind.EYE_STATE, state = "stopped")
                    motion != null -> Fact(Kind.MOTION, count = motion)
                    else -> null
                }
            }
            "SCREEN_TEXT" -> if (field("state") == "ocr_unavailable") Fact(Kind.OCR_STATUS, state = "unavailable") else null
            "NOTIFICATION_POSTED", "NOTIFICATION_REMOVED" -> Fact(Kind.NOTIFICATION, label = pkg(),
                state = if (marker.key == "NOTIFICATION_POSTED") "posted" else "removed")
            else -> null
        }
    }

    // Exact package identities only; do not guess display names from arbitrary text.
    private val transientPackages = setOf("com.android.systemui", "com.samsung.android.honeyboard",
        "com.samsung.android.app.smartcapture", "com.google.android.inputmethod.latin", "com.android.inputmethod.latin")
    private val friendlyPackages = mapOf("com.openai.chatgpt" to "ChatGPT", "com.android.chrome" to "Chrome",
        "com.sec.android.app.sbrowser" to "Samsung Internet", "com.google.android.youtube" to "YouTube",
        "com.google.android.apps.youtube.music" to "YouTube Music", "com.spotify.music" to "Spotify",
        "org.mozilla.firefox" to "Firefox", "com.microsoft.emmx" to "Edge",
        "com.google.android.apps.photos" to "Google Photos", "com.sec.android.gallery3d" to "Gallery",
        "com.google.android.apps.docs" to "Drive", "com.sec.android.app.myfiles" to "My Files",
        "com.android.vending" to "Play Store", "com.google.android.apps.maps" to "Maps",
        "com.github.android" to "GitHub", "com.reddit.frontpage" to "Reddit",
        "com.netflix.mediaclient" to "Netflix", "tv.twitch.android.app" to "Twitch",
        "com.google.android.calculator" to "Calculator", "com.sec.android.app.popupcalculator" to "Calculator",
        "com.android.settings" to "Settings", "com.ravenos.launcher" to "RavenOS")
    // The existing exact-label and burst/retirement admission remains authoritative.
    internal fun voiceApp(fact: Fact?): String? = fact?.takeIf {
        it.kind == Kind.APP && it.count < 4 && it.visits == 0
    }?.label?.let(friendlyPackages::get)

    private fun appIntro(pkg: String?): String = friendlyPackages[pkg]?.let { "Android reported $it in the foreground." }
        ?: "App-entry report: $pkg."

    /** Preserve attributed facts; expression adds no claim about the underlying task or screen content. */
    internal fun realize(fact: Fact, owner: String): Beat {
        val base = when (fact.kind) {
            Kind.APP -> buildString {
                append(appIntro(fact.label))
                if (fact.count >= 4 || (fact.count > 0 && fact.label !in friendlyPackages)) append(" ${fact.count} reported transitions in 15 seconds.")
                if (fact.visits > 0) append(" ${fact.visits} reported visits in the marker window.")
            }
            Kind.WINDOW -> friendlyPackages[fact.label]?.let { "Android reported a window change in $it." }
                ?: ("Window-change report" + (fact.label?.let { " for $it" } ?: "") + ".")
            Kind.HOME -> "Launcher-home entry reported."
            Kind.MEDIA -> "Player reports ${fact.state?.lowercase(java.util.Locale.ROOT)}" +
                (fact.title?.let { " for “$it”" } ?: "") + "."
            Kind.MEDIA_FLAG -> "Media activity reported ${fact.state}."
            Kind.MOTION -> "Goblin Eye reports ${fact.count}% sampled motion."
            Kind.EYE_STATE -> "Goblin Eye reports ${fact.state}."
            Kind.OCR_STATUS -> "Text recognition reported unavailable."
            Kind.NOTIFICATION -> "Notification ${fact.state} reported" + (fact.label?.let { " by $it" } ?: "") + "."
        }
        val expression = if (fact.kind == Kind.APP && fact.count >= 4) when (owner) {
            "KYU" -> if (retired(owner, fact.label)) "" else KYU_APP_STINGER
            "PAIMON" -> " Worth examining that pattern."
            "ATOM" -> " Dad, maybe an optimization opportunity!"
            "NYX" -> " A little orbit. I'll keep quiet."
            "YORI" -> " Editing pace: caffeinated."
            "SYLPH" -> " Several stops on the map!"
            "QIRA" -> " A transition count isn't an obligation."
            "NEO" -> " That's a lot of scene cuts."
            "JOKER" -> " The stage crew is getting a workout."
            "LUMA" -> " A little whirlwind of transitions."
            "AYRE" -> " No need to infer a new task from every switch."
            else -> ""
        } else if (fact.kind == Kind.HOME) when (owner) {
            "KYU" -> " Welcome back, Raven! ♡"
            "YORI" -> " Back on our own set. ✧"
            "LUMA" -> " Home, sweet little Home. ♡"
            "NYX" -> " A quiet place to land."
            "SYLPH" -> " Home base!"
            "QIRA" -> " Welcome back. You're in control."
            "ATOM" -> " Welcome home, Dad!"
            "PAIMON" -> " Home again. No extra inference required."
            "NEO" -> " Back at the console."
            "JOKER" -> " The curtain rises at Home!"
            else -> ""
        } else ""
        // The admitted fact is the boundary, not the voice. Preserve the exact KYU
        // app-burst retirement protocol and all unsupported/unknown-owner fallbacks.
        if (fact.kind == Kind.HOME) return Beat(expression.trim(), "META_ATTRIBUTED_HOME")
        val natural = companionLine(fact, owner)
        return Beat(natural ?: (base + expression), "META_ATTRIBUTED_${fact.kind.name}")
    }

    /** GOLD-style expression from admitted facts only. No extra sensor, inferred task,
     * audio recognition, live foreground assertion or cross-session memory. */
    internal fun companionLine(fact: Fact, owner: String): String? {
        val app = friendlyPackages[fact.label]
        return when {
            fact.kind == Kind.APP && app != null && fact.count < 4 && fact.visits == 0 -> when (owner) {
                "KYU" -> "$app popped up. Clipboard standing by! ♡"
                "PAIMON" -> "$app. New scene, not necessarily a new task."
                "ATOM" -> "Dad, $app just took the foreground. I have the app label, not the whole story."
                "NYX" -> "$app. Another room; no meeting required."
                "YORI" -> "$app enters the scene. Camera ready. ✧"
                "SYLPH" -> "$app! Another stop on the map."
                else -> null
            }
            fact.kind == Kind.WINDOW && app != null -> when (owner) {
                "KYU" -> "Window change in $app reported. Same app label, new paperwork."
                "PAIMON" -> "$app window-change report. A new window isn't necessarily a new task."
                "ATOM" -> "Dad, Android reported a window change in $app. A useful state boundary."
                "NYX" -> "$app window changed, according to Android. No meeting needed."
                "YORI" -> "$app window-change report. An interior cut. ✧"
                "SYLPH" -> "$app window-change report. Bonus corridor!"
                else -> null
            }
            fact.kind == Kind.MEDIA && fact.state == "PLAYING" && fact.title != null -> when (owner) {
                "KYU" -> "The player says “${fact.title}” is playing. Soundtrack paperwork approved! ♡"
                "PAIMON" -> "Player report: “${fact.title}” is playing. Soundtrack evidence joined the party."
                "ATOM" -> "Dad, the player reports “${fact.title}” playing. A named media observation!"
                "NYX" -> "The player says “${fact.title}” is playing. I'll leave the soundtrack alone."
                "YORI" -> "The player says “${fact.title}” is playing. Soundtrack department, reporting in. ✧"
                "SYLPH" -> "The player reports “${fact.title}” playing. Soundtrack acquired!"
                "LUMA" -> "“${fact.title}” is playing, according to the player. A little soundtrack for our day! ♡"
                "JOKER" -> "The player cues “${fact.title}”. And now, the soundtrack!"
                "ERIS" -> "The player cues “${fact.title}”. New track, same universe."
                "MYSTRA" -> "The player has summoned “${fact.title}”. ✧"
                else -> "The player has “${fact.title}” on now."
            }
            fact.kind == Kind.MOTION && fact.count >= 45 -> when (owner) {
                "KYU" -> "Goblin Eye sampled ${fact.count}% motion. Pixels doing paperwork at speed!"
                "PAIMON" -> "Goblin Eye sampled ${fact.count}% motion. Pixels did a backflip."
                "ATOM" -> "Dad, ${fact.count}% sampled motion. A measurable change, not a task diagnosis."
                "NYX" -> "Goblin Eye sampled ${fact.count}% motion. Quietly haunted."
                "YORI" -> "Goblin Eye sampled ${fact.count}% motion. Quite the visual cut."
                "SYLPH" -> "Goblin Eye sampled ${fact.count}% motion. ZOOM.exe!"
                else -> null
            }
            fact.kind == Kind.NOTIFICATION && fact.state == "posted" && app != null -> when (owner) {
                "KYU" -> "A notification from $app was reported. The tray has opinions."
                "PAIMON" -> "$app notification report. A signal, not yet a conclusion."
                "ATOM" -> "Dad, a notification from $app was reported. Another observed edge."
                "NYX" -> "$app notification report. No committee required."
                "YORI" -> "$app notification report. A cameo from the notification tray."
                "SYLPH" -> "$app notification report. A little ping on the map!"
                else -> null
            }
            else -> null
        }
    }


    /** Recovered GOLD dialogue-bank variation, limited to an admitted current fact.
     * No new sensor, history lookup, generic filler, or cross-report claim. */
    private fun expandedLine(fact: Fact, owner: String, fourth: Boolean): String? {
        val app = friendlyPackages[fact.label]
        val prefix = when {
            fact.kind == Kind.APP && app != null && fact.count < 4 && fact.visits == 0 -> "Android reports $app."
            fact.kind == Kind.MEDIA && fact.state == "PLAYING" && fact.title != null -> "Player reports “${fact.title}” playing."
            fact.kind == Kind.MOTION && fact.count in 45..100 -> "Goblin Eye sampled ${fact.count}% motion."
            else -> return null
        }
        val pair = when (owner) {
            "KYU" -> when (fact.kind) {
                Kind.APP -> "Tiny clipboard, new rectangle! ♡" to "A fresh scene for the mobile HR department. ♡"
                Kind.MEDIA -> "Media department reporting in!" to "Soundtrack acquired. Forms can wait. ♡"
                else -> "Pixels on the move!" to "Visual plot twist. Clipboard ready."
            }
            "PAIMON" -> "Oh, that's interesting. A new observation, not a new conclusion." to "The evidence has changed; the premise is still negotiable."
            "ATOM" -> "Dad, a fresh input for the state machine!" to "Dad, one useful observation at a time."
            "NYX" -> "A little change. No committee." to "Still quiet on my side of the screen."
            "YORI" -> "Another frame in our little cinema. ✧" to "A new scene; keep the story moving. ✧"
            "SYLPH" -> "Ooh, new scene!" to "Another marker on our map!"
            else -> return null
        }
        return "$prefix ${if (fourth) pair.second else pair.first}"
    }

    internal fun alternateLine(fact: Fact, owner: String, occurrence: Int): String? {
        if (occurrence < 2) return null
        // Rotate more than two attributed beats without reopening rejected events.
        // Keep first/second variants stable for legacy fixtures and exact retirement.
        if (occurrence % 4 == 3 || occurrence % 4 == 0) {
            val extra = expandedLine(fact, owner, occurrence % 4 == 0)
            if (extra != null) return extra
        }
        if (occurrence % 2 != 0) return null
        val app = friendlyPackages[fact.label]
        return when {
            fact.kind == Kind.APP && app != null && fact.count < 4 && fact.visits == 0 -> when (owner) {
                "KYU" -> "Android reports $app. New rectangle, fresh clipboard! ♡"
                "PAIMON" -> "Android reports $app. The premise has changed; the conclusion can wait."
                "ATOM" -> "Dad, Android reports $app. New input for the state machine!"
                "NYX" -> "Android reports $app. Still no meeting."
                "YORI" -> "Android reports $app. A new scene on the little silver screen. ✧"
                "SYLPH" -> "Android reports $app. Map marker acquired!"
                else -> null
            }
            fact.kind == Kind.MEDIA && fact.state == "PLAYING" && fact.title != null -> when (owner) {
                "KYU" -> "Player reports “${fact.title}” playing. The soundtrack department is in session! ♡"
                "PAIMON" -> "Player reports “${fact.title}” playing. Evidence, with a soundtrack."
                "ATOM" -> "Dad, player reports “${fact.title}” playing. A fresh media signal!"
                "NYX" -> "Player reports “${fact.title}” playing. I'll keep the room quiet."
                "YORI" -> "Player reports “${fact.title}” playing. Cue the little cinema. ✧"
                "SYLPH" -> "Player reports “${fact.title}” playing. Music map updated!"
                else -> null
            }
            fact.kind == Kind.MOTION && fact.count in 45..100 -> when (owner) {
                "KYU" -> "Goblin Eye sampled ${fact.count}% motion. The pixels are holding a sprint meeting."
                "PAIMON" -> "Goblin Eye sampled ${fact.count}% motion. A change, not a diagnosis."
                "ATOM" -> "Dad, Goblin Eye sampled ${fact.count}% motion. A useful sensor edge!"
                "NYX" -> "Goblin Eye sampled ${fact.count}% motion. Quiet observation only."
                "YORI" -> "Goblin Eye sampled ${fact.count}% motion. A dramatic visual cut. ✧"
                "SYLPH" -> "Goblin Eye sampled ${fact.count}% motion. Pixel choreography!"
                else -> null
            }
            else -> null
        }
    }

    // A projection of the already-admitted marker ring, never a new sensor or memory.
    internal data class SceneReport(val id: String, val key: String, val detail: String,
        val source: String, val at: Long, val tags: Set<String>)

    internal data class JoinedBeat(val text: String, val priorId: String, val priorKey: String = "MEDIA_SESSION")

    /** Recheck the specific sensor grant at the actual posting boundary.
     * An Eye join never depends on unrelated media permission. */
    internal fun joinStillEligible(key: String?, latestMatches: Boolean,
        mediaPermitted: Boolean, motionPermitted: Boolean): Boolean =
        latestMatches && when (key) {
            "APP_ENTER", "HOME_ENTER" -> mediaPermitted
            "SCREEN_VISUAL" -> motionPermitted
            else -> false
        }

    /** Join two historical reports, not a claim about the present OS or audible sound.
     * A newer invalidation is a barrier, never a reason to search farther back. */
    internal fun joinReports(fact: Fact, owner: String, currentId: String,
        history: List<SceneReport>): JoinedBeat? {
        if (fact.kind !in setOf(Kind.APP, Kind.HOME) || fact.count >= 4 || fact.visits != 0) return null
        val app = if (fact.kind == Kind.HOME) "RavenOS Home" else friendlyPackages[fact.label] ?: return null
        val current = history.lastOrNull() ?: return null
        if (current.id != currentId || current.id.isBlank() || current.at < 0L ||
            current.source != "ANDROID" || "BOUNDARY" in current.tags) return null
        if (current.key != (if (fact.kind == Kind.APP) "APP_ENTER" else "HOME_ENTER")) return null
        if (fact.kind == Kind.APP && current.detail.split('|').map { it.trim() }
                .filter { it.substringBefore(':').equals("package", true) && ':' in it }
                .singleOrNull()?.substringAfter(':')?.trim() != fact.label) return null
        if (history.any { it.at < 0L || it.at > current.at || it.id.isBlank() } ||
            history.map { it.id }.distinct().size != history.size ||
            history.zipWithNext().any { (a,b) -> a.at > b.at }) return null
        for (prior in history.dropLast(1).asReversed()) {
            if (current.at - prior.at > 30_000L) break
            if ("BOUNDARY" in prior.tags || prior.key in setOf("FOREGROUND_UNAVAILABLE", "USER_PRESENT",
                    "DEVICE", "NIGHT", "MEDIA_IDLE", "MEDIA_ACTIVE")) return null
            if (prior.key != "MEDIA_SESSION") continue
            if (prior.at >= current.at || prior.source != "ANDROID" || "MEDIA_STOP" in prior.tags ||
                prior.detail.length > 520 || prior.detail.any { it.isISOControl() ||
                    Character.getType(it) == Character.FORMAT.toInt() }) return null
            fun field(name: String): String? = prior.detail.split('|').map { it.trim() }
                .filter { ':' in it && it.substringBefore(':').equals(name, true) }.singleOrNull()
                ?.substringAfter(':')?.trim()?.takeIf { it.isNotBlank() }
            if (field("state")?.uppercase(java.util.Locale.ROOT) != "PLAYING") return null
            if (field("package")?.matches(Regex("[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+")) != true) return null
            val title = field("title")?.takeIf { it.length <= 48 } ?: return null
            val ending = when (owner) {
                "KYU" -> " Two departments, one clipboard! ♡"
                "PAIMON" -> " Two reports, one interesting sequence."
                "ATOM" -> " Dad, two observed edges!"
                "NYX" -> " A quiet little montage."
                "YORI" -> " A scene cut with a soundtrack report. ✧"
                "SYLPH" -> " New destination, soundtrack on the map!"
                else -> return null
            }
            val text = "Player reported “$title” playing, then Android reported $app.$ending"
            return JoinedBeat(text, prior.id).takeIf { text.length <= 196 }
        }
        return null
    }

    /** Connect an admitted local motion sample to a recent Android foreground report.
     * Historical sequence only: never assert which app was actually captured. */
    internal fun joinMotion(fact: Fact, owner: String, currentId: String,
        history: List<SceneReport>): JoinedBeat? {
        if (fact.kind != Kind.MOTION || fact.count !in 45..100) return null
        val current = history.lastOrNull() ?: return null
        if (current.id != currentId || current.key != "SCREEN_VISUAL" || current.source != "ANDROID" ||
            "BOUNDARY" in current.tags || "VISUAL_CHANGE" !in current.tags ||
            current.detail.length > 520 || current.detail.any { it.isISOControl() ||
                Character.getType(it) == Character.FORMAT.toInt() }) return null
        fun field(row: SceneReport, key: String): String? = row.detail.split('|').map { it.trim() }
            .filter { ':' in it && it.substringBefore(':').equals(key, true) }.singleOrNull()
            ?.substringAfter(':')?.trim()
        if (field(current, "motion")?.toIntOrNull() != fact.count || field(current, "state") != "changed" ||
            field(current, "raw_persist") != "false" || field(current, "cloud") != "false") return null
        if (history.any { it.at < 0L || it.at > current.at || it.id.isBlank() } ||
            history.map { it.id }.distinct().size != history.size ||
            history.zipWithNext().any { (a,b) -> a.at > b.at }) return null
        for (prior in history.dropLast(1).asReversed()) {
            if (current.at - prior.at > 15_000L) break
            if ("BOUNDARY" in prior.tags || prior.key in setOf("FOREGROUND_UNAVAILABLE", "USER_PRESENT",
                "DEVICE", "NIGHT", "HOME_ENTER", "WINDOW_CHANGE", "SYSTEM_DECK_OPENED",
                "SEARCH_OPENED", "APP_UNIVERSE_OPENED", "SCREEN_VISUAL")) return null
            if (prior.key != "APP_ENTER") continue
            if (prior.source != "ANDROID" || prior.at >= current.at || prior.detail.length > 520 ||
                prior.detail.any { it.isISOControl() || Character.getType(it) == Character.FORMAT.toInt() }) return null
            val app = friendlyPackages[field(prior, "package")] ?: return null
            val ending = when (owner) {
                "KYU" -> " Two signals, one busy clipboard! ♡"
                "PAIMON" -> " Interesting sequence; not proof of screen content."
                "ATOM" -> " Dad, two sensor edges!"
                "NYX" -> " A small montage. No meeting."
                "YORI" -> " A rather dramatic cut. ✧"
                "SYLPH" -> " New map marker, then pixel choreography!"
                else -> return null
            }
            val text = "Android reported $app; then Goblin Eye sampled ${fact.count}% motion.$ending"
            return JoinedBeat(text, prior.id, "APP_ENTER").takeIf { text.length <= 196 }
        }
        return null
    }

    internal fun namedMediaBeat(detail: String, tags: Set<String>, owner: String): Beat? {
        if (owner != "KYU" || "BOUNDARY" in tags || "MEDIA_STOP" in tags) return null
        if (detail.length > 520 || detail.any { it.isISOControl() }) return null
        val fields = detail.split('|').mapNotNull { part ->
            val i = part.indexOf(':')
            if (i <= 0) null else part.substring(0, i).trim().lowercase(java.util.Locale.ROOT) to part.substring(i + 1).trim()
        }
        fun one(key: String): String? = fields.filter { it.first == key }.singleOrNull()?.second
        if (one("state")?.uppercase(java.util.Locale.ROOT) != "PLAYING") return null
        val title = one("title")?.takeIf { it.isNotBlank() && it.length <= 72 } ?: return null
        if (fields.count { it.first == "artist" } > 1) return null
        val artist = one("artist")?.takeIf { it.isNotBlank() && it.length <= 48 }
        // Metadata describes the player's report, not audio recognition or a scene observation.
        val item = if (artist == null) "“$title”" else "“$title” by “$artist”"
        return Beat("Your player says $item is playing! ♡", "META_MEDIA_NAMED")
    }

}
