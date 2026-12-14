package com.iappyx.launcher.ravenos

import android.content.Context

/**
 * Android vertical slice of the private Goblin Vision stack.
 * MarkerBus -> LocalSense -> ComplexEvent -> rotating cast -> scene fusion -> commentary -> expression.
 */
object RavenGoblinBrain {
    data class Result(val member: RavenOfficeMember, val packet: RavenReactionPacket)

    private const val CAST_PREFS = "ravenos_goblin_cast_v2"
    private const val KEY_LAST_OWNER = "last_owner"

    fun react(
        context: Context,
        signal: String,
        detail: String,
        manualOwner: String?,
        quiet: Boolean,
        hauntMode: RavenHauntMode,
        record: Boolean = true,
        freshSignal: Boolean = false,
    ): Result {
        val marker = RavenMarkerBus.emit(context, signal, detail)
        val complex = RavenComplexEventOS.analyze(context, marker)
        if (complex.occurrence <= 0) return rejected(context, marker.id, manualOwner, quiet)
        val sense = RavenLocalSenseOS.resolve(marker)
        val episode = RavenEpisodeOS.phase(context, marker, complex)
        val attributedOnly = RavenMetaSceneOS.handles(marker.key)
        val callback = if (attributedOnly) RavenCallbackMemoryOS.Callback("", "")
            else RavenCallbackMemoryOS.observe(context, marker, complex)
        val member = cast(context, marker, complex, manualOwner, quiet)
        val meta = if (attributedOnly) null else RavenMetaCommentaryOS.compose(context, member, marker, complex, episode)
        val sceneBeat = if (attributedOnly) null else RavenMetaGoblinDialogueOS.select(context, member, marker, complex, episode)
        val ambient = freshSignal && sense.trusted && !quiet && marker.source == "ANDROID" && "BOUNDARY" !in marker.tags
        val baseScene = RavenMetaSceneOS.compose(context, member, marker, complex, callback,
            foreground = ambient && hauntMode.foregroundRouting && signal in setOf("FOREGROUND_APP","FOREGROUND_USAGE","APP_LAUNCH"),
            alerts = ambient && hauntMode.notificationRouting && signal == "NOTIFICATION_SENSE",
            eye = ambient && marker.key == "SCREEN_VISUAL" && RavenScreenWatchService.canReadPreview())
        val voiceFact = if (attributedOnly && sense.trusted && !quiet && marker.source == "ANDROID")
            RavenMetaSceneOS.observe(marker, complex) else null
        val voiceApp = RavenMetaSceneOS.voiceApp(voiceFact)
        val eyeTopic = if (voiceFact?.kind == RavenMetaSceneOS.Kind.MOTION &&
            marker.key == "SCREEN_VISUAL" && "VISUAL_CHANGE" in marker.tags &&
            marker.detail.split('|').containsAll(listOf("state:changed","raw_persist:false","cloud:false")))
            RavenScreenWatchService.eligibleTopic(marker.detail) else null
        val topicLine = eyeTopic?.let { RavenSceneVoice.topicLine(member.id,it) }
        val allowed = (!attributedOnly || baseScene.text.isNotBlank() || voiceApp != null || voiceFact?.kind == RavenMetaSceneOS.Kind.HOME || topicLine != null) &&
            RavenInterruptibilityOS.allow(context, marker, complex, hauntMode, quiet)
        // App-first on the first posted turn, then alternate with eligible media joins.
        val mediaTurn = voiceApp == null || RavenMetaSceneOS.appMediaTurn()
        val joined = if (mediaTurn && allowed && attributedOnly && sense.trusted && !quiet &&
            ((marker.key in setOf("APP_ENTER", "HOME_ENTER") &&
                RavenMediaSessionSenseOS.canUseAmbientReport(context)) ||
                (marker.key == "SCREEN_VISUAL" && RavenScreenWatchService.isActive(context)))) {
            val admitted = RavenMarkerBus.recent(context, 64)
            val fact = RavenMetaSceneOS.observe(marker, complex)
            if (fact != null && admitted.lastOrNull() == marker) {
                val reports = admitted.map {
                    RavenMetaSceneOS.SceneReport(it.id, it.key, it.detail, it.source, it.at, it.tags)
                }
                if (marker.key == "SCREEN_VISUAL") RavenMetaSceneOS.joinMotion(fact, member.id, marker.id, reports)
                else RavenMetaSceneOS.joinReports(fact, member.id, marker.id, reports)
            } else null
        } else null
        // Use a fresh, permission-checked player observation instead of extending a stale marker.
        val liveTitle = if (allowed && voiceFact != null &&
            mediaTurn && marker.key in setOf("APP_ENTER","HOME_ENTER") &&
            (voiceApp != null || voiceFact.kind == RavenMetaSceneOS.Kind.HOME))
            RavenMediaSessionSenseOS.ambientPlayingTitle(context) else null
        val eyeVoice = allowed && voiceFact?.kind == RavenMetaSceneOS.Kind.MOTION &&
            "VISUAL_CHANGE" in marker.tags && marker.detail.split('|').containsAll(listOf("state:changed","raw_persist:false","cloud:false")) &&
            RavenScreenWatchService.canReadPreview()
        val turns = RavenSitcomDirectorOS.motifCount(member.id, marker.key)
        fun castLine() = RavenSceneVoice.castLine(member.id, marker.key, turns, voiceApp,
            voiceFact?.count, voiceFact?.title)
        val voice = if (!allowed || !sense.trusted || quiet || "BOUNDARY" in marker.tags) null else when {
            topicLine != null -> topicLine
            liveTitle != null -> RavenSceneVoice.line(member.id, marker.key, voiceApp, liveTitle, null, complex.occurrence)
            joined != null -> null
            baseScene.family == "META_ATTRIBUTED_ALERT" || baseScene.family == "META_ATTRIBUTED_SWITCH" -> castLine()
            voiceApp != null && marker.key == "APP_ENTER" && complex.occurrence > 0 -> {
                val stage = RavenSitcomDirectorOS.officeStage(android.os.SystemClock.elapsedRealtime())
                (if (stage != 0 || turns % 4 != 3) RavenSceneVoice.officeLine(member.id,voiceApp,stage) else null)
                    ?: (if (turns % 3 == 2) RavenSceneVoice.line(member.id,marker.key,voiceApp,null,null,complex.occurrence) else null)
                    ?: castLine()
            }
            voiceFact?.kind == RavenMetaSceneOS.Kind.MEDIA && voiceFact.state == "PLAYING" ->
                (if (turns % 3 != 1) RavenSceneVoice.line(member.id,marker.key,null,voiceFact.title,null,complex.occurrence) else null)
                    ?: castLine()
            eyeVoice -> (if (turns % 3 == 2) RavenSceneVoice.line(member.id,marker.key,null,null,voiceFact?.count,complex.occurrence) else null)
                ?: castLine()
            voiceFact?.kind == RavenMetaSceneOS.Kind.HOME -> if (turns % 2 == 1) baseScene.text.ifBlank { castLine().orEmpty() } else castLine()
            marker.key == "SYSTEM_DECK_OPENED" -> (if (turns % 4 == 3) null else RavenSceneVoice.deck(member.id,
                turns - turns / 4,
                RavenSitcomDirectorOS.motifCount("ATOM", marker.key) > 0 &&
                    RavenSitcomDirectorOS.sceneComedyAllowed("ATOM", marker.key))) ?: castLine()
            else -> null
        }?.takeIf { it.length <= 196 }
        val liveVoice = voice != null && liveTitle != null
        val fusedScene = if (voice != null) RavenMetaSceneOS.Beat(voice, when {
            baseScene.family == "META_ATTRIBUTED_ALERT" || baseScene.family == "META_ATTRIBUTED_SWITCH" -> baseScene.family
            topicLine != null -> "META_ATTRIBUTED_EYE_TOPIC"
            liveVoice -> "META_ATTRIBUTED_LIVE_MEDIA"
            eyeVoice -> "META_ATTRIBUTED_EYE_VOICE"
            else -> if (attributedOnly) "META_ATTRIBUTED_VOICE" else "META_CHARACTER_VOICE"
        }) else joined?.let { RavenMetaSceneOS.Beat(it.text, "META_ATTRIBUTED_SCENE_JOIN") } ?: baseScene
        val visual = RavenVisualAtlas.resolve(member.id, marker, complex)
        val character = if (attributedOnly) null else RavenDialogueBank.select(member, marker, complex, visual, episode)

        // One compact visible beat: strongest fused phone truth first, then at most one employee stinger.
        // Rich telemetry and causal detail stay in evidence instead of becoming a visible thesis.
        val truth = fusedScene.text.ifBlank { sceneBeat?.text.orEmpty().ifBlank { meta?.text.orEmpty() } }.trim()
        // Historical comedy is downstream of current admission. Protect exact retired
        // app-burst receipts. Joined scenes keep their exact family and sensor-specific revalidation.
        val fact = if (attributedOnly && allowed) RavenMetaSceneOS.observe(marker, complex) else null
        val protectedScene = fact == null || fusedScene.family in setOf("META_ATTRIBUTED_ALERT","META_ATTRIBUTED_SWITCH") ||
            (marker.key == "APP_ENTER" && voice != null && RavenSceneVoice.postedStage(member.id,voice) >= 0) ||
            (fact.kind == RavenMetaSceneOS.Kind.APP && (fact.count >= 4 || fact.visits > 0)) ||
            (fact.kind == RavenMetaSceneOS.Kind.MEDIA && fact.state != "PLAYING")
        // Retire only the fictional style after feedback; keep observed facts in the ledger.
        // A rejected dynamic style can choose silence instead of recycling an unwanted joke.
        val sceneRetired = voice != null && !RavenSitcomDirectorOS.sceneComedyAllowed(member.id,marker.key)
        // The scene-specific line already carries the joke; don't append an unrelated stock coda.
        val showrunner = if (voice != null) RavenSitcomDialogueOS.composeScene(member.id, marker.key, truth,
            allowed, sense.trusted, quiet, "BOUNDARY" in marker.tags, protectedScene,
            RavenOfficeRegistry.member(manualOwner)?.routable == true,
            RavenOfficeRegistry.routableMembers.map { it.id }.toSet()) else RavenSitcomDialogueOS.compose(member.id, marker.key, truth, complex.occurrence,
            allowed, sense.trusted, quiet, "BOUNDARY" in marker.tags, protectedScene,
            RavenOfficeRegistry.member(manualOwner)?.routable == true,
            RavenOfficeRegistry.routableMembers.map { it.id }.toSet())
        val spoken = if (!allowed || sceneRetired) "" else buildString {
            append(showrunner.text)
            if (voice == null && character != null && character.text.isNotBlank() && character.text != truth) {
                if (isNotEmpty()) append("  ")
                append(character.text.trim())
            }
        }.replace(Regex("\\s+"), " ").trim().take(RavenSitcomDialogueOS.MAX_DIALOGUE)

        val authorNote = if (allowed && !sceneRetired) truth.take(176) else ""
        val presentation = RavenEmployeePresentation.packet(member, signal, detail, spoken)
        val dialogueFamily = if (!allowed || sceneRetired) "SILENCE" else if (voice != null) fusedScene.family else listOf(
            fusedScene.family,
            meta?.family.orEmpty(),
            sceneBeat?.family.orEmpty(),
            character?.family.orEmpty(),
        ).filter { it.isNotBlank() }.distinct().joinToString("+")
        val zone = RavenOfficeGeography.zone(member.id, marker, complex)
        val highlight = RavenHighlightOS.score(marker, complex, episode)
        val now = System.currentTimeMillis()
        val proof = "${sense.route}:${marker.source}:${marker.id}:${marker.key}" +
            (if (liveVoice) "|live-player" else if (voice != null) "" else joined?.let { "|prior:${it.priorKey}:${it.priorId}" } ?: "")
        val packet = RavenReactionPacket(
            markerId = marker.id,
            owner = member.id,
            emojiSoup = presentation.emojiSoup,
            kaomoji = presentation.kaomoji,
            accent = presentation.accent,
            lane = presentation.lane,
            signal = signal.trim().uppercase(),
            detail = detail.take(360),
            senseRoute = sense.route.name,
            sourceTrusted = sense.trusted,
            visualState = visual.state,
            pose = visual.pose,
            zone = zone.id,
            dialogue = spoken,
            authorNote = authorNote,
            dialogueFamily = dialogueFamily,
            occurrence = complex.occurrence,
            complexTags = complex.tags,
            episode = episode.name,
            highlight = highlight.clazz.name,
            highlightScore = highlight.value,
            interruptible = allowed && !sceneRetired,
            lifetimeMs = if (allowed) visual.lifetimeMs else 1200L,
            proof = proof,
            effectAuthority = "NONE",
            updatedAt = now,
            secondaryOwner = showrunner.secondaryOwner.takeUnless { sceneRetired },
            secondaryDialogue = if (sceneRetired) "" else showrunner.secondary,
            lootGene = showrunner.gene,
            lootReceiver = showrunner.receiver,
            lootEvent = if (showrunner.gene.isNotBlank()) marker.key else "",
            liveMediaTitle = liveTitle.takeIf { liveVoice },
        )
        if (record) RavenEvidenceBoard.record(context, packet)
        return Result(member, packet)
    }

    /** No narrative, cast rotation, evidence record, or event-derived visual on rejection. */
    private fun rejected(context: Context, markerId: String, manualOwner: String?, quiet: Boolean): Result {
        val last = context.getSharedPreferences(CAST_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LAST_OWNER, null)
        val member = if (quiet) RavenOfficeRegistry.member("NYX")!! else
            RavenOfficeRegistry.member(manualOwner)?.takeIf { it.routable }
                ?: RavenOfficeRegistry.member(last)?.takeIf { it.routable }
                ?: RavenOfficeRegistry.member("NYX")!!
        return Result(member, RavenReactionPacket(
            markerId = markerId, owner = member.id, emojiSoup = member.emoji, kaomoji = "",
            accent = member.accent, lane = member.lane, signal = "NONE", detail = "",
            senseRoute = "SILENCE", sourceTrusted = false, visualState = "IDLE", pose = "PERCH",
            zone = "", dialogue = "", authorNote = "", dialogueFamily = "SILENCE",
            occurrence = 0, complexTags = emptySet(), episode = "", highlight = "",
            highlightScore = 0, interruptible = false, lifetimeMs = 0L,
            proof = "REJECTED_TEMPORAL", effectAuthority = "NONE", updatedAt = System.currentTimeMillis(),
        ))
    }

    private fun cast(
        context: Context,
        marker: RavenMarkerBus.Marker,
        complex: RavenComplexEventOS.Result,
        manualOwner: String?,
        quiet: Boolean,
    ): RavenOfficeMember {
        if (quiet) return RavenOfficeRegistry.member("NYX")!!
        RavenOfficeRegistry.member(manualOwner)?.takeIf { it.routable }?.let { return it }

        val domainIds = when {
            marker.key == "SCREEN_TEXT" -> listOf("PAIMON", "NEO", "MYSTRA", "SYLPH", "JOKER", "KYU", "ATOM")
            "BOUNDARY" in marker.tags -> listOf("QIRA", "KYU", "AHTI", "ERIS")
            "ERROR" in marker.tags && complex.occurrence >= 3 -> listOf("KYU", "PAIMON", "ATOM", "THOR", "ERIS")
            "ERROR" in marker.tags -> listOf("PAIMON", "ATOM", "THOR", "LUCIFER", "KYU")
            "RECOVERY" in marker.tags -> listOf("LUMA", "NYX", "AYRE", "LILITH")
            "VISION" in marker.tags -> when (RavenScreenWatchService.eligibleTopic(marker.detail)) {
                "GOBLIN" -> listOf("KYU","PAIMON","ATOM","JOKER","LILITH","NYX","YORI","SYLPH")
                "BUILD" -> listOf("ATOM","THOR","PAIMON","KYU","JOKER")
                "MUSIC" -> listOf("SYLPH","YORI","KYU","NYX","JOKER")
                "ANIMATION" -> listOf("KYU","ATOM","EDISON","SYLPH","MYSTRA")
                "GAME" -> listOf("NEO","JOKER","THOR","AYRE","NYX")
                "SHOW" -> listOf("YORI","LUMA","JOKER","PAIMON","ERIS")
                "DIALOGUE" -> listOf("KYU","PAIMON","JOKER","LILITH","ATOM")
                else -> listOf("PAIMON", "SYLPH", "NEO", "NYX", "MYSTRA", "JOKER")
            }
            "DISCOVERY" in marker.tags || "APP_SWITCH_BURST" in complex.tags -> listOf("SYLPH", "PAIMON", "NEO", "JOKER", "ERIS")
            "MUSIC" in marker.tags -> listOf("LUMA", "YORI", "SYLPH", "AYRE", "LILITH", "JOKER")
            "COMMUNICATION" in marker.tags -> listOf("QIRA", "KYU", "LILITH", "JARVIS", "JOKER")
            marker.key == "SYSTEM_DECK_OPENED" -> listOf("ATOM", "EDISON", "THOR", "PAIMON", "KYU", "NYX", "JOKER", "YORI")
            "BUILD" in marker.tags -> listOf("ATOM", "EDISON", "THOR", "PAIMON", "PYTHAGORAS")
            else -> emptyList()
        }

        val roster = RavenOfficeRegistry.routableMembers
        val domain = domainIds.mapNotNull(RavenOfficeRegistry::member).filter { it.routable }
        val last = context.getSharedPreferences(CAST_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LAST_OWNER, null)

        // Every third occurrence opens the floor to the full routable office. Other turns
        // retain domain affinity. This keeps specialists useful without trapping the haunt in one cast.
        val pool = when {
            roster.isEmpty() -> domain
            complex.occurrence % 3 == 0 -> roster
            domain.isNotEmpty() -> domain
            else -> roster
        }
        val withoutRepeat = pool.filterNot { it.id == last }.ifEmpty { pool }
        val chosen = if (withoutRepeat.isNotEmpty()) {
            val offset = stableIndex("${marker.key}|${marker.detail}|${complex.occurrence}|office", withoutRepeat.size)
            val id = RavenSitcomDirectorOS.chooseCast(withoutRepeat.map { it.id },offset)
            withoutRepeat.firstOrNull { it.id==id } ?: withoutRepeat[offset]
        } else {
            RavenOfficeRegistry.route(marker.key, marker.detail)
        }

        return chosen
    }

    /** Selection is provisional. The existing presentation owner acknowledges a posted beat. */
    internal fun settlePostedCast(context: Context, packet: RavenReactionPacket, manualOwner: String?, quiet: Boolean,
        posted: RavenMarkerBus.Marker) {
        if (posted.id != packet.markerId || "BOUNDARY" in posted.tags) return
        // Use the admitted key used by composeScene. Raw signals like HOME would miss the episode ledger.
        val event = posted.key
        if (quiet || packet.occurrence <= 0 || !packet.interruptible || packet.dialogue.isBlank()) return
        val member = RavenOfficeRegistry.member(packet.owner)?.takeIf { it.routable } ?: return
        if (packet.sourceTrusted && packet.dialogueFamily.startsWith("META_ATTRIBUTED_") &&
            packet.lootGene.isNotBlank() && packet.dialogue.contains(packet.lootGene))
            RavenSitcomDirectorOS.markGenePosted(packet.markerId,member.id,packet.lootEvent,
                packet.lootReceiver,packet.lootGene)
        if (packet.sourceTrusted && packet.dialogueFamily in setOf("META_ATTRIBUTED_ALERT","META_ATTRIBUTED_SWITCH","META_ATTRIBUTED_VOICE",
            "META_ATTRIBUTED_LIVE_MEDIA","META_ATTRIBUTED_EYE_VOICE","META_ATTRIBUTED_EYE_TOPIC","META_CHARACTER_VOICE"))
            RavenSitcomDirectorOS.markScenePosted(packet.markerId,member.id,event,
                if (event == "APP_ENTER" && packet.dialogueFamily == "META_ATTRIBUTED_VOICE")
                    RavenSceneVoice.postedStage(member.id,packet.dialogue) else -1,
                android.os.SystemClock.elapsedRealtime())
        if (packet.sourceTrusted && packet.dialogueFamily.startsWith("META_ATTRIBUTED_"))
            RavenSitcomDirectorOS.settleEpisode(packet.markerId,member.id,event,
                (packet.highlightScore/4).coerceIn(0,3),packet.occurrence>1,packet.dialogue)
        if (RavenOfficeRegistry.member(manualOwner)?.routable == true) return
        RavenSitcomDirectorOS.markCastPosted(packet.markerId,member.id)
        context.getSharedPreferences(CAST_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_LAST_OWNER, member.id).apply()
        packet.secondaryOwner?.let { secondary ->
            if (packet.secondaryDialogue.isNotBlank() && RavenOfficeRegistry.member(secondary)?.routable == true)
                RavenSitcomDirectorOS.markPosted(packet.markerId,member.id,secondary)
        }
    }

    private fun stableIndex(text: String, size: Int): Int {
        if (size <= 1) return 0
        var hash = 0x811C9DC5.toInt()
        for (c in text) {
            hash = hash xor c.code
            hash *= 16777619
        }
        return (hash and Int.MAX_VALUE) % size
    }
}
