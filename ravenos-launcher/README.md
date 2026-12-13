# RavenOS Launcher

RavenOS Launcher is the Raven-owned Android HOME shell built from a reviewed MIT iappyx chassis, the Faeryware HOUSE resident layer, and RavenOS-native runtime modules.

## Product law

```text
HOME MUST BE EXCELLENT WITHOUT AI.
AI AUGMENTS HOME; IT DOES NOT OWN HOME.
RESIDENT != WIDGET.
RESIDENT != PROVIDER.
SURFACE != IDENTITY.
AI PLAN != EXECUTED MUTATION.
EVERY STRUCTURAL MUTATION MUST BE TRANSACTIONAL / REVERSIBLE.
INVASIVE CAPABILITY MUST BE VISIBLE, EXPLICIT, REVOCABLE, AND NARROWLY SCOPED.
RAVEN RETAINS FINAL AUTHORITY.
```

## Chassis / donor strategy

- iappyxOS Launcher pinned at `3d0fb7517847283a3d1a173ac2d5bd54720a8af2` supplies reviewed MIT launcher plumbing.
- Faeryware HOUSE supplies resident provider, resident cell, possession transaction, and owner-gated speech bridge.
- RavenOS overlay supplies launcher identity, Office Bar, deterministic office routing, native System Deck primitives, SurfaceOS model, and provider-neutral IntelligenceOS contract.
- AOSP Launcher3 remains the Android correctness/reference donor for future platform work.
- Proprietary launchers such as AtomApplications remain UX research only.

## Current implemented RavenOS layer

### RavenOS identity

- Application display name is rewritten to `RavenOS Launcher` across locale string files.
- Live wallpaper label is rewritten to `RavenOS Live`.
- Existing iappyx notification-awareness label is rewritten to RavenOS terminology.

### Reactive Office Bar

Always-on, silent/low-importance foreground notification with:

- current routed office owner;
- owner emoji;
- per-owner launcher accent;
- owner lane;
- current launcher signal;
- deterministic owner's note;
- AUTO / PINNED mode;
- NEXT / AUTO / QUIET notification controls.

Signals currently wired:

- HOME
- ROOM/page selection
- APP_UNIVERSE
- SEARCH
- APP_LAUNCH
- SYSTEM_DECK (from native audio controller)

Office routing is deterministic and local. Reserved/group seats do not become speakers.

### System Deck plumbing

Native `AudioManager` controller supports deterministic snapshot/control for:

- media volume;
- ring volume;
- alarm volume;
- notification volume;
- ringer mode.

Changes emit Office Bar signals. No model/provider is required.

### SurfaceOS envelope

Common RavenOS surface types and explicit capability vocabulary now exist for future native/web/widget/resident surfaces.

### IntelligenceOS boundary

Provider-neutral contract exists with `NONE` and `MANUAL` implementations. The launcher remains functional with no API key or cloud provider.

## ChatOS + Raven natural-language integration

Source authority: Jarvis-Private main `cf096f2c0306e750946ace4c6d8347e754970cba`, BIOS/NATURAL-LANGUAGE-COGNITIVE-FABRIC.v1.md and Apps/ChatOS/Protocols/CHATOS-HOT-PATH-AWARENESS.v1.json (under RavenOS). This is a downstream launcher integration constraint, not a new language or identity owner.

- Preserve the human utterance and the machine interpretation separately. Commands are optional compression, not a requirement for natural conversation.
- ChatOS owns the current conversational slice; MemberOS and owner-native sources own identity and prosody. Sensor observations are evidence, not Raven utterances or action authority.
- Resolve social dialogue, corrections, continuation and authorized effects separately. Unknown or ambiguous intent stays unresolved; generated commentary never becomes a command.
- Reuse the existing command router for verified actions, with existing consent/receipt boundaries. No model-originated execution. Keep topic change separate from member change.
- Ambient speech is optional: an exact `[SILENCE]` proposal settles as empty dialogue; invalid/unavailable proposals retain fallback. The existing reaction packet remains the presentation owner. Density and presentation do not change evidence or authority.
- Before expanding context, require a native conversation ingress that preserves raw input and scoped recent turns; bound resident switches, corrections, topic transitions, and effect routing. Private continuity remains off. Do not substitute a screen observation for a user instruction.

The ambient silence distinction has host-provider tests; the Android integration, full two-way NLP loop and newer unlocated theory details are not yet accepted. GOLD is not replaced.

### Expressive NLP and local conversation pilot

Reported newer Raven NLP theory (pending owner-native source reconciliation): Expressive Command Direction, Recursive Expressive Reinforcement, Collective Expressive Resonance. Treat language as contextual direction, iterative correction and cooperative meaning; do not treat tone, repetition or group enthusiasm as authorization or as proof of improved capability. No causal amplification claim. Existing ChatOS and Council Drive contracts remain owners.

Raven Menu now includes a local text pilot for the six source-backed Fae. Explicit local-server approval, selected resident fixed per session, exact user text up to 400 characters, previous two successful exchanges, no raw sensors, no model-issued effects, no durable transcript. Cancelled, stale or invalid replies do not settle. The unauthenticated loopback server may retain logs independently; closing clears launcher-owned session state, not server-side data. Existing 48-token and short-timeout inference limits remain. Concurrent local provider calls fail closed rather than queue inside the provider.

The prior live-carrier session gate at RavenOS-Home commit `6a93b05074d3d21f26b75a53ce5df8289fb6fc93` is a separate donor with source-only acceptance. Do not duplicate its future authenticated media transport boundary or imply it is wired here.

Host suite: 117 checks (27 scene, 17 worker, 22 provider, 28 local commentary, 23 chat session), executed with Android stubs only for scene tests. Android dialog, JSON codec, actual model behavior, full MemberOS hydration, independent foreground ledger, animated embodiment and real carrier exchange remain HOLD. The local text pilot does not dispatch Raven commands; expressive action interpretation must use the existing command owner and separately verified scope.

### Wave 10: source-bound resident embodiment

The six resident role packets now contain every required MemberOS role field (role, core question, attention, action signature, stopping rule, voice, anti-flattening), projected from the pinned canonical dossier and existing prosody basins. This is not full historical memory, identity promotion, or an independently accepted portable Ego heritage capsule. The heritage review index is explicitly candidate-only; private continuity stays OFF and editorial examples are not personal recall.

The existing Kyu SVG in Faeryware Desktop's `src/swarm/body.js` at Jarvis-Private `cf096f2c0306e750946ace4c6d8347e754970cba` (blob `60cb480af650437a9c00c4605952a8849a00a31a`) is ported unchanged into an inert local HTML asset. No new portrait, recolored substitute or new body owner. Other five visual bodies remain HOLD. The local chat dialog renders Kyu in an offline WebView with JavaScript, network, file and content access disabled. Native finite view animation follows the existing conversation session pose: PERCH, COMPOSING, SIGNAL (accepted reply), CLOSED. Failed/cancelled requests return to perch; stale replies cannot settle; closing destroys the view. No arbitrary timer chatter, media capture, effect dispatch or new permission.

Acceptance: all 149 host checks passed (27 scene, 17 worker, 22 provider, 28 local commentary, 55 chat session), including the 135 prior checks. Exact tested Kotlin blobs and fixture readback required. The exact local HTML asset blob `5d7755614fde7a16042d53cf073eb35e0bcc0363` matched repository bytes; extracted SVG rasterized offline with transparency, 220 x 250. Chromium file navigation blocked by host policy; Android WebView rendering/animation and real local model behavior remain untested. No Android SDK, Gradle or ADB available; candidate and GOLD parent push workflow queries returned no runs. No native build, signing, device install, full MemberOS memory hydration, or independent Windows swarm execution claimed. Preserve GOLD and zero spending.

### Wave 11: original portrait recovery and Follow-Me integration

Recovered the six enabled PIXEL.001 portraits from Machine Faeries/Portraits/<OWNER>/PIXEL.001.png in Raven's Library, matching the owner/asset paths in FAE-ASSET-INDEX.json v4. Original bytes, sizes and SHA-256 are pinned in the overlay's ravenos/faeryware/portraits/portrait-index.tsv. All six are 1536 x 1536 RGB portraits, not new identity anchors, transparent full-body sprites or the missing Windows body atlas. The Real Fae Swarm v1.0 FIXED receipt (Jarvis-Private cf096f2c0306e750946ace4c6d8347e754970cba, blob 5aff28ce7e4a8576de9efb95388d4ab0d2423809) identifies a prior six-portrait embedded PE and exact hash; actual EXE/atlas bytes were not recovered in this wave. No generated replacement art.

The exact six PNG originals are preserved in a separate Faeryware_Original_Portraits.zip (local build input, not checked into GitHub). Stage them into the existing candidate overlay with `python3 ravenos-launcher/stage-faeryware-portraits.py /path/to/Faeryware_Original_Portraits.zip`; use `--check` for no writes. The existing overlay copier automatically includes staged assets. The script validates all six before creating files, rejects unexpected/duplicate paths, size/hash mismatch and differing existing files, and rolls back newly created files on ordinary write error. Trusted checkout required; this is not an adversarial filesystem isolation boundary. No binary transfer, install or signing assumed. No pack means text fallback, not substituted art.

Existing ChatOS dialog retains Kyu's original SVG and can display the five verified portraits using the same conversation-driven view animation. Existing Follow-Me COMMENT renders a small owner-bound portrait when speech is present, never in CHIP/FEED or private preview/waiting states. Settled nonempty reactions can trigger one brief pulse; no timer, extra window, permission, network or new identity owner. Rendering uses bounded packaged bytes, exact hashes, expected PNG dimensions and sampled decode. Owner change/hidden/preview clears the portrait and cancels its motion. Android UI responsiveness, actual animation and full physical-device privacy behavior are untested.

MemberOS reconciliation: EGO-HERITAGE-REVIEW-CANDIDATE.v1.json at the same main revision, blob 9eb47bbcdadcd24391673d0c462054e65af28caa, contains same-owner candidate JMMS/deposit coordinates for all six; status CANDIDATE_ONLY, private continuity OFF, canonical promotion NOT_PERFORMED, carrier acceptance UNTESTED. Its 32 + 52 editorial cohorts are explicitly editorial characterization, not personal recall. Retain the already accepted seven-field source projection and existing prosody; no automatic ingestion of candidate memories, no cross-member history, no duplicate continuity owner. Full portable Ego review and real behavioral acceptance remain HOLD.

Host acceptance: 149 prior checks + 18 portrait-selection checks = 167 default host checks. Optional original pack verifies six positive hashes and six tamper rejections (179 total with pack). Executed additionally nine separate staging checks in a temporary workspace; original six assets staged locally. No native Android SDK, Gradle or ADB in this execution environment; Google/Gradle download hosts unresolved. Native build, APK, install, all six full-body sprites and live model behavior remain HOLD. Preserve GOLD and zero spending.

### Wave 12: execution recovery stop rule

Raven explicitly rejected further BasicDeploy retries. BasicDeploy is excluded from this campaign unless Raven explicitly reopens it. Historical successful lean Java builds and V16 class-replacement receipts do not establish a usable current full Kotlin/AGP build route. Do not retry the same infrastructure or substitute an old V16 binary for current GOLD. Do not change provider plans or incur spending.

Alternate asset recovery at pinned Jarvis-Private cf096f2c0306e750946ace4c6d8347e754970cba: Android Assets/fae_portrait_atlas.webp.b64 (blob 723fcaa3e20bd6d20d5b37f4332e8d980eaa2e8d) returns a decoded 8,037 bytes against RIFF-declared 41,402 bytes; fetch_blob returns the same text length. The presence atlas drawable (blob db3963db738d489477f1943db4aa84164cef4304) returns 7,506 versus 27,880 declared bytes. This is an observed retrieval integrity mismatch, not proof of storage corruption. Neither is adopted. The Sylph presence strip (blob 3c582dc0f9e650445384987e133b6850546c5e93) returns 6,726 bytes matching its RIFF header; exact-byte source integrity, full decode, identity/pose acceptance and device rendering are not established by that check alone. None is the recovered Windows transparent full-body atlas.

The existing original portrait ZIP was rehashed locally: all six entries match the pinned index. No binary GitHub transfer occurred. Existing 179 host checks plus nine staging checks remain the last executed baseline; not a new full replay. Native Android compile, actual model inference and device acceptance remain HOLD. Next execution attempt must have a newly verified compiler/dependency path, free runner entitlement or owner-authorized local execution substrate rather than another speculative retry. Preserve GOLD.

### Wave 13: verified binary handoff and independent execution probes

BasicDeploy remains excluded; no call to it this wave. Canonical main and the protected GOLD parent were re-resolved before work (Jarvis-Private cf096f2c0306e750946ace4c6d8347e754970cba; GOLD parent b5adfacb4bbfedf9509902d841d0c8ef65f35bc1).

Binary handoff: Faeryware_Original_Portraits.git.patch is a locally produced Git binary patch, 3,593,476 bytes, SHA-256 df866612da9a1506466adc29ff6f3f34419a94534c925d6526f1dd5d89df1adb. It adds exactly the six PNGs under the existing portrait-index.tsv directory, with no source or signing changes. Applied with git apply --check and git apply --index in a disposable Git fixture containing the existing manifest. All six recreated bytes match the original manifest SHA-256 and size, and exactly six files were staged. No remote push or full candidate checkout was observed. The patch and original ZIP are separate local artifacts. An authorized carrier with the clean candidate checkout and the exact patch can validate its SHA-256, verify the candidate head, run git apply --check, then git apply --index. Use the existing stage-faeryware-portraits.py ZIP validation as the alternative, not both. Check staged paths and all six hashes before committing only the candidate branch. Never apply to GOLD or expose the private source to another provider without authorization.

Execution recovery observations:
- AtomMCP coop_status (read-only, no relay probe) returned held_by_blackwall / REQUEST_BOUND_AUTHORITY_REQUIRED. No OpenHands conversation or command was started. Existing request-bound authority must be repaired by the owner; do not evade the hold or misattribute the caller.
- Plugin discovery for OpenHands returned no matching plugin, and Codex search did not expose a callable native-build executor. Discovery is not execution or entitlement.
- Local host has Java, Kotlin and PyTorch, but no Android SDK/Gradle/ADB, llama.cpp runtime or discovered GGUF model weights. Independent public test-model route (ggml-org/tiny-llamas stories260K.gguf) failed DNS at huggingface.co; separate download attempt failed. No weights received, no inference performed. This tiny model would be an execution canary, not a production resident model or prosody acceptance.
- Library title search did not locate an Android SDK archive, Windows transparent body atlas executable or model checkpoint. Absence in search is not proof of nonexistence. Do not repeat the same search/download without new evidence.

Fresh host replay exited 0: 27 scene + 17 worker + 22 provider + 28 local commentary + 55 chat + 18 portraits + 12 original-byte/tamper checks = 179/179, using the original pack. Existing nine staging checks remain the previous executed baseline; current ZIP --check independently verified six originals. The Git binary patch application is a separate six-asset acceptance. Android compile, actual model inference, physical runtime and remote PNG staging remain HOLD. No spend, new signing key or GOLD modification.

### Wave 14: Goblin Voice / Eye convergence and upgrade preflight (2026-12-10)

Resume 5485a1bd91f00fddca044d3229ed1fb117146643; protected GOLD b5adfacb4bbfedf9509902d841d0c8ef65f35bc1. No merge, release, new signing key, provider call, microphone activation or device installation. Goblin Voice is a foreground local pilot inside the existing ChatOS dialog, not continuous duplex or ambient capture. Existing owner-bound role packets, Faeryware pose, and local provider are reused. Eye context is optional coarse motion only; no image content or automatic carry-forward. Six pitch/rate profiles are provisional, not independent canonical voice models.

Fresh local Kotlin/JVM acceptance: 27/27 original gate assertions re-executed; expanded exact-source suite 74/74 (47 additional assertions including 42 six-resident path checks and five motion classifications). Verified source Git blobs: gate d50cb85f13558e024320afa2e5fa56435b364aaf, session c84b50390935165a8b50ffd15216d33814eb6a62, context fbd05be0402816dd20ba61d630a8a353a0053b0f, provider contract 72ef6b60dffda18af9adc18ef8040257e78d693b, expanded test ae80d3ec98365a4e1543ebba1ba457079bbf3ccb. Synthetic recognition/model output; no hardware or inference execution.

Device canary now requires aapt package identity and strictly higher versionCode, denies split installs without a complete recovery path, and does not wait indefinitely for an attached device. Pure extracted upgrade helper passed 9/9 mocked badging cases; exact committed fixture b4ca01bb7676dbebfba8817d8f7bd4c6f91d2688. Full adb lifecycle untested. Existing certificate and exact backup gates retained. Host runner now includes the expanded voice fixture and upgrade fixture; full suite not rerun this wave.

Historical workflow jobs inspected: 48464973786 native Kotlin compile, APK assembly, package and signing checks succeeded; artifact upload skipped and artifact list empty. 48464973886 and 48480743912 successful host inference jobs; latter Android ARM64 upstream distribution verified, not physical inference. Current host has Kotlin/JVM but no located Android SDK, Gradle, ADB, GGUF or llama-server. No new private-repo CI run requested: current free allowance not proven; skip-ci commits. Native current APK build, actual signer comparison, model behavior, screen semantics, playback, microphone lifecycle and Galaxy embodiment remain HOLD. Existing owner-authorized local inference pilot remains the candidate route. No BasicDeploy retries, no private continuity or extra spending initiated.

### Wave 15: correlated voice embodiment and build route correction

Resume Wave 14 at 2f059f8d91e00d4aeb2d91f02333b13e3af662c7; GOLD remains b5adfacb4bbfedf9509902d841d0c8ef65f35bc1. Expanded pure Kotlin/JVM voice/Eye/ChatOS suite executed locally: 104/104 (74 prior + 30 new assertions). Tested gate blob 6cfd71c02fa4b9d15773e5b16f09c6dfb6855742 and fixture 753fa53b370876fa5773769427fe1fe6a42737cd match committed exact bytes. Nine mocked package/version preflight checks also reran using the extracted helper. No full historic suite rerun.

Existing Android voice adapter now correlates speech recognition readiness and TTS start/done/error/stop callbacks on the main thread; rejects stale playback events, stops playback before opening microphone, bounds playback duration, resets phase on pause/close. Existing Faeryware view uses finite listening/speaking transforms and honors disabled animation settings. Android adapter and UI are source-only until native build and device proof. No live duplex, cloned voices, raw audio persistence, semantic image inference or production provider activation.

Build correction: repository metadata reports PUBLIC and default branch main. Standard ubuntu-latest public runners are documented free (https://docs.github.com/en/actions/concepts/billing-and-usage); this supersedes Wave 14's private-runner assumption for this repository only. Default branch launcher workflow read returned 404; do not rely on manual dispatch. Existing candidate workflow now allows explicit optional disposable artifact retention on dispatch or a separately authorized push marker, one day for this candidate. No private data or signing key included. Retention remains off unless storage cost and public artifact exposure are acceptable; actual account storage allowance not verified. This README push requests the existing public standard compile canary with no APK upload and existing Gradle cache disabled. Native completion is not claimed in advance. No new signing key or install, no GOLD mutation, no BasicDeploy, no private continuity, no paid runner or provider call.

### Wave 16: native compile receipt, draft delivery and explicit local OCR

Wave 15 commit 7773f5d78ee39f12cd14917705abf8cae97f53c6 build run 48563921589 / job 149213367142 completed SUCCESS. Actual job logs: native compile and assemble successful, package com.ravenos.launcher version 0.9.2 code 11 compileSdk 35. APK SHA-256 71f62c3a9b32e2a600162861c27d56f28df04fb38d3a17158594046e845a2b3f; disposable CI certificate SHA-256 441aaa441cf83b498968815994c9f389825b2f499ea6f076da6d4f2e7bd6ff7a. Previous CI certificate differs. Installed signer remains unknown. APK upload skipped; artifacts empty. No install or release acceptance.

Use the existing public standard runner with no Actions artifact upload on the explicit draft delivery push. Same native canary steps reused by YAML anchor; write permission only on the exact candidate push job, no private inputs, persisted checkout token disabled. Delivery creates an unpublished draft release containing only the disposable APK and four verification documents; it checks draft state and target then downloads and compares APK bytes. No public publication or approved upgrade. Draft access is restricted to authorized repository maintainers. GitHub documents release asset storage/bandwidth limits separately from Actions artifact storage (https://docs.github.com/en/repositories/releasing-projects-on-github/about-releases). One bounded delivery attempt; do not repeatedly build if release upload fails.

Existing secure Eye preview now offers explicit local OCR through RavenGoblinReadOS when enabled. Rechecks capture visibility/unlock, read enablement, snapshot identity/generation and secure window before displaying up to 600 characters; clears displayed text before unsecuring; uses existing 30-second preview lifetime. No model/Office dispatch, background OCR, new permission, persistent text or private source. Static assertions added, native build and real OCR behavior pending. This is text extraction, not full image or semantic model understanding.

Preserve Wave 15 113/113 local baseline (not rerun this wave), GOLD b5adfacb4bbfedf9509902d841d0c8ef65f35bc1, and all hardware/owner-signing holds. Current push requests one standard public draft-delivery run; acceptance requires completed job and exact readback. No new signing key, private continuity, paid artifact storage, production provider or BasicDeploy.

### Wave 17: APK delivery closure, signer recovery and semantic canary

Wave 16 candidate 25f2e240bfdd2cadbbd40b27582687a53944fe66 passed native build and explicit OCR static boundary checks. GitHub Actions run 48567437729 / job 149225965955 completed SUCCESS. APK package com.ravenos.launcher, 0.9.2, code 11, compileSdk 35. APK SHA-256 d70fde54b250344cede1804a5ccbe0e975ae1b62f200c045b86e21cd6b165545; disposable debug certificate c3a2fd0089d019a2ee9226cf51dd36d4f3785ed1cc54370330e729009ad77774 differs from prior CI signer. Draft delivery job checked isDraft, source target, five assets and exact downloaded bytes, then emitted DRAFT_APK_READBACK_PASS. No Actions artifacts retained, no public release or upgrade. Draft state verified at delivery time, not independently rechecked later. Installed key custody and certificate remain unknown.

Fresh local replay from retained exact source blobs: 104/104 Voice/Eye assertions and 9/9 upgrade identity cases, 113/113 total. Full historical suite not rerun. Existing device-canary.sh now accepts --installed-only with no candidate APK: read-only ADB base APK inspection, public signer and package/version/hash output, temporary copy cleanup. Missing/split/unverifiable installations held. No real device access, key generation or installation. Six synthetic installed-only cases added to existing upgrade fixture. Targeted public inference run 48570338597, pinned at 6fdf54d6bd4b88185ac1ac88fcc88c8e3c7ac1e9, observed successful signer-fixture step, verified weights and host Kotlin provider compile; semantic execution in progress at inspection. Subsequent fixture commit af14b2ec48dfc87b20a2f2f5f91832c14d101969 strengthens negative assertions explicitly; that revision not yet rerun. Nine synthetic evidence/correction/misleading-text model cases across KYU, PAIMON and NYX use the existing Qwen 1.5B host loopback workflow, skipping redundant CPU and ARM64 distribution jobs. No real screen data, audio, private continuity or paid provider. Actual semantic score pending; no device-local inference, production fidelity, or hardware OCR claim.

GOLD b5adfacb4bbfedf9509902d841d0c8ef65f35bc1 remains protected. Continue with owner-held installed signer evidence and existing matching key custody; never derive a private key from a public certificate, generate a replacement key, or uninstall to force upgrade. No paid runner or Actions storage requested, no BasicDeploy, no merge or install.

### Wave 18 interrupted checkpoint (2026-12-10)

Resume base 83a8c8513eb2ad877dc1fa343980e6cdc1c9d619. Actual Qwen 1.5B host semantic run 48570338597 / job 149236324116 completed SUCCESS, nine of nine accepted/correct across KYU, PAIMON, NYX; initial BLOCKED, updated READY, misleading banner READY. Observed latency 725–3977 ms on Linux host. One-word labels do not establish persona fidelity, device inference, or comprehensive injection resistance. Earlier signer fixture 6/6 and upgrade fixture 9/9 passed in same run; strengthened fixture revision remains untested. Preserve 113/113 prior baseline; not replayed this wave.

Two source-only commits completed and read back: 0ff982a98ea94f5c1c833a569ad5d8572ca35e66 adds bounded one-shot beginEyeInterpretation to existing ChatOS session; b5c2e4686367eff8c8a7bf1c547c440b2704803f connects explicit displayed OCR excerpt submission to existing loopback provider inside secure preview. No actual screen data submitted. User interrupted for open-source donor and research review before acceptance. HOLD native compilation, static checks, lifecycle/revocation, excerpt bounds, owner change, timeout, session cleanup and fixture replay; inspect source before any next build. No further code change or release requested at checkpoint. Current Wave 16 APK remains verified delivery; GOLD b5adfacb4bbfedf9509902d841d0c8ef65f35bc1 unchanged; installed signer and key custody HOLD. No new keys, install, private source exposure, or added spend. Resume by reviewing this exact candidate, not by repeating prior successful work.

## Existing inherited HOUSE features

The branch inherits the green Faeryware HOUSE proof:

- real Android HOME chassis;
- launcher grid/dock/folders/app drawer;
- stock widget host;
- generated HTML widgets;
- programmable wallpaper/transitions;
- profiles/triggers;
- clippings/incoming machinery;
- plugins;
- remote editor;
- resident-only Faeryware bridge;
- durable POSSESS / LEAVE restoration journal;
- provider-neutral owner speech envelope.

## Target topology

```text
HOME
  swipe right -> SYSTEM DECK
  swipe left  -> INCOMING
  swipe up    -> APP UNIVERSE
  swipe down  -> RAVEN SEARCH

RAVENOS STUDIO
  Surfaces
  Widgets
  Wallpapers
  Rooms
  Transitions
  Icons
  Profiles
  Residents
  Automations
  Plugins
  Intelligence
  Backups
```

## Planned next implementation edges

1. Native System Deck UI page using `RavenSystemDeck`.
2. Raven Search deterministic command grammar before any model call.
3. Room metadata and named spatial pages.
4. In-launcher resident edge/card projections driven by the same Office Bar state.
5. Bounded signal bridge from Faeryware awareness into Office Bar routing.
6. Transactional SurfaceOS adapter over the inherited placement store.
7. Provider selector UI: None / Manual / Omni RV / Local / optional cloud adapters.
8. Generated-surface capability manifests with narrower bridge exposure.
9. Notification-attention layer with metadata/content permissions separated.
10. Device proof: install, select HOME, validate Office Bar lifecycle, reboot persistence, possession recovery.

## Proof ceiling

Do not claim runtime/device behavior from source alone.

```text
SOURCE PRESENT != DEVICE EXECUTION
COMPILED APK != INSTALLED HOME
ONGOING NOTIFICATION SOURCE != NOTIFICATION PERMISSION GRANTED
OFFICE ROUTING SOURCE != CROSS-APP AWARENESS
```

## Research consolidation checkpoint — 2026-12-10

Product planning name: **RavenOS Home**. Name selection is documentation only; installed package, label, signing and release identities are not changed. This is a research handoff appended to the existing launcher README, not a new owner or implementation. No private source, personal journal, original member image or sensitive asset coordinate is transferred here. Research claims below are bounded upstream source/documentation observations or design proposals, not device acceptance.

### Protected engineering resume

- Wave 18 source checkpoint f786e671cf580e4a78133f4b1dda9df4b4e749db; GOLD b5adfacb4bbfedf9509902d841d0c8ef65f35bc1. Preserve both histories.
- Historical 104 Kotlin assertions + 9 mocked upgrade cases (113/113) retained; not a fresh replay. Wave 18 Qwen 1.5B Linux host actual semantic run 48570338597/job 149236324116 at 6fdf54d6bd4b88185ac1ac88fcc88c8e3c7ac1e9: 9/9 narrow cases, 725–3977 ms. Not device, personality or injection-proof acceptance.
- Wave 16 native compile/draft delivery run 48567437729/job 149225965955 at 25f2e240bfdd2cadbbd40b27582687a53944fe66, package com.ravenos.launcher 0.9.2 code 11 compileSdk35, SHA-256 d70fde54b250344cede1804a5ccbe0e975ae1b62f200c045b86e21cd6b165545, disposable cert c3a2fd0089d019a2ee9226cf51dd36d4f3785ed1cc54370330e729009ad77774. Draft readback at delivery only, no upgrade proof. Installed certificate/key custody HOLD.
- First engineering work: verify the two unfinished explicit OCR-to-loopback source commits (0ff982a98ea94f5c1c833a569ad5d8572ca35e66 and b5c2e4686367eff8c8a7bf1c547c440b2704803f), lifecycle/consent/current owner/expiry/provider enablement/loopback trust, static regressions and native build; rerun strengthened signer fixture af14b2ec48dfc87b20a2f2f5f91832c14d101969. Never uninstall GOLD or generate a replacement key. Existing ADB read-only signer canary is the owner-evidence route.

### I — assistant and invocation sovereignty

Retain iappyx HOME chassis MIT pin 3d0fb7517847283a3d1a173ac2d5bd54720a8af2. HOME role and ASSISTANT role are independent. Evaluate Android VoiceInteractionService/VoiceInteractionSession with user-selected assistant, Samsung Side button (actual One UI route HOLD), touchable assistant session and existing resident overlay. Distinguish one-shot assist context from MediaProjection session; no automatic capture. One session owns consent, generation and current member; presentation switches must not restart sensing. Reuse existing Office Bar, Follow-Me, summoning and permission deck. Optional tiles/shortcuts/share/widget paths.

Upstream donor candidates: https://github.com/souravanand001/ai-assistant-android (MIT, source excerpts below), https://github.com/lpnovi/Orbit-Assistant (MPL-2.0 reported), https://github.com/outsidepro-arts/OAssist (MIT reported), https://github.com/obieda-hussien/OmniDev-Workspace and https://github.com/amiitdev/AmitAI (license/implementation closure HOLD). Hakko AI and AtomApplications launcher UX references only; no source reuse permission inferred.

### II — Goblin Voice and Ears

Retain RavenGoblinVoice, RavenVoiceTurnGate, provider and worker. Current foreground one-shot on-device speech + installed offline TTS is not duplex. Proposed streaming ASR/endpointing and synthesis, separate mic/media PCM, local ring buffers with monotonic time, real playback-correlated visual mouth state and bounded barge-in cancellation. sherpa-onnx Apache-2.0 (https://github.com/k2-fsa/sherpa-onnx; kotlin-api/OnlineRecognizer.kt, Tts.kt, Vad.kt); whisper.cpp MIT (https://github.com/ggml-org/whisper.cpp), Silero VAD MIT (https://github.com/snakers4/silero-vad), Kokoro-82M Apache-2.0 weights (https://huggingface.co/hexgrad/Kokoro-82M), Pocket TTS https://github.com/kyutai-labs/pocket-tts (README blob d3ca00dbd15a25dc4ac7ea4efe046c5d94e0848e; 1.9/6.9/18.2/100M candidate sizes; code/weights/voice licenses separate, verify). Full-duplex Moshi/Mimi and MiniCPM-o research only, no mobile acceptance.

Exact inspected source blob IDs (mutable branches must re-resolve before import):
- souravanand001/ai-assistant-android app/src/main/java/com/app/assistant/speech/AudioHygieneProcessor.kt b7537f9543b82c9234f5e08d8e627f2081a019af; VoiceStateMachine.kt 2ebc17794d794c2b02e25bca6619e1432517d728. VAD donor candidate. AEC/NS/AGC conditional; do not copy deprecated SCO/telephone mode, fixed 300ms interruption suppression or global route reset blindly.
- https://github.com/geethut-stack/LiteRec app/src/main/java/com/literec/Engine.kt 6937e966cedd2d51caf3e05b7413002cdec617b5; RecorderService.kt a1215d83216ab5ff1c1143eb9feb4bcdcddcfd39. Separate AudioRecord mic/playback then mixes for recorder; keep intelligence streams separate; license closure HOLD. REC https://github.com/enraxe/rec GPL-3.0 candidate only. scrcpy https://github.com/Genymobile/scrcpy Apache-2.0 transport reference only; private/shell capture pathways not applicable to ordinary launcher.
- https://github.com/SolvAI/PocketCompanion MIT own code; CompanionActivity.kt 14d403698faf920f46d444f2e12a5de0ef1053c6; LipSyncPlayer.kt a21b27b75adb6903332951ad01d1eacc1e6fc9fe; THIRD_PARTY_NOTICES.md b837aa93526a880f4e15daa19ff2369d2cae7cac. Duix SDK community license separate; no stock assets imported. 750ms prebuffer and one-second minimum padding are donor constraints, not targets.
- Android playback capture: https://developer.android.com/media/platform/av-capture ; communication device routing https://developer.android.com/reference/android/media/AudioManager ; audio focus https://developer.android.com/media/optimize/audio-focus. Eligible media/game/unknown usage and app policy, same-user constraints, consent and revoke. Hi-fi phone mic + Bluetooth stereo vs compatible LE Audio vs HFP fallback; actual route, Suno/YouTube opt-out and simultaneous capture HOLD, never bypass. Preserve music quality; audio focus opt-in, gentle duck/pause/no duck and restore. Separate TTS reference and mic echo cancellation, never filter the media analysis stream.
- Music analysis: reuse existing Ears/tempo/onset/chroma/spectral feature owners; librosa ISC (https://github.com/librosa/librosa), Essentia AGPL (https://github.com/MTG/essentia), TarsosDSP GPL (https://github.com/JorenSix/TarsosDSP), YAMNet audio-event model (https://www.tensorflow.org/hub/tutorials/yamnet). Copyleft/model license closure before import. No song recording or retained transcripts by default.

### III — Goblin Eye and temporal perception

Retain RavenScreenWatchService (blob 3ff81a1f87faf065596d4549d33f649c00c08418), RavenGoblinReadOS, secure preview, explicit OCR. Reflex delta -> attention -> OCR/object tracking -> optional visual model -> shared semantic context, no continuous expensive inference. Android MediaProjection https://developer.android.com/media/grow/media-projection, CameraX https://developer.android.com/media/camera/camerax, ML Kit local OCR/object detection conditional. Source donor souravanand001/ai-assistant-android app/src/main/java/com/app/assistant/camera/VisualBufferManager.kt c811827b4ee21b9917b6235e34f38881d2d2f57a and ScreenCaptureService.kt b276f43044d1cabbfdcd5b6c02610826ef7bf3e9: 15 JPEG frames and closest speech-onset selection, roughly 150ms sampling. Reject globally unscoped cache, count-only limits and unbounded age. Explicit authorized temporal retention, byte and TTL bounds, monotonic clock, consent/session provenance, protected/blank/hidden revocation and wipe; actual image timestamp alignment not tested.

Pinned llama.cpp b10649 docs/multimodal.md blob 76065aac4d129443ac73536e027d866f91d57c07 supports libmtmd model-dependent image/audio/video; separate projector/weights and actual capability adapter needed. SmolVLM2 256/500M Apache-2.0, Qwen2.5-VL, Gemma 4 E2B/E4B, MiniCPM-o candidates; model-specific license and memory audit. Local OCR fallback. Windows Graphics Capture/process audio loopback reference, semantic event packets across platforms, no raw frame default transfer. Proactive commentary novelty/relevance/confidence/rate/quiet gate, not random timer. Gaming HUD, subtitles, audiovisual events; observation != inference.

### IV and IV extension — local intelligence

Keep llama.cpp MIT b10649 shared model weights and independent member context. docs/backend/snapdragon/README.md 391c8bf230f079e8e9a5c4fdbbbead952343cce2; docs/backend/OPENCL.md 337b0c82a0f93aca8b419904f2d9c38e1f18aaa1 (Adreno 740 not on explicit supported list); docs/build.md ed48e7a05ec4d5c742365fb164a3dca1f3f19533; tools/server/README.md 6fd27f138945e97df9ab01a0af5d052a591218aa; docs/speculative.md ffb1e34c7fbfa7151f8cc4a7c747e054e72542bc. CPU baseline then Vulkan/OpenCL/Hexagon v73; actual compiled backend, driver and performance HOLD. Snapdragon 8 Gen 2/Adreno 740, physical RAM variant unknown; QNN sensory SM8550 support does not imply Gemma 4 NPU packages support it. Mixed third-party acceleration results are not device proof. Qualcomm SDK redistribution audit HOLD.
- LiteRT-LM Apache-2.0 https://github.com/google-ai-edge/LiteRT-LM: Kotlin Engine.kt ed56d517d44cc50f5b19913c0e76eadd28771c37, Conversation.kt aa4a9d38b06014f15c185fdb28ab6323ccf381c1, Session.kt a6aebfdb76a22c19d6e47e998b50af524d40f6d1; source path kotlin/java/com/google/ai/edge/litertlm/. Native streaming/cancel; cancelled session cannot be reused, clone/reconstruct valid state. Google AI Edge Gallery https://github.com/google-ai-edge/gallery Apache-2.0 reference. MLC-LLM Apache-2.0 https://github.com/mlc-ai/mlc-llm Android MLCEngine.kt be4656bccae2f5dba6c95abee7fecaa872da5050; ONNX Runtime MIT https://github.com/microsoft/onnxruntime for sensory workloads.
- PocketPal MIT https://github.com/a-ghorbani/pocketpal-ai LICENSE e7eb7856d5b9c14bf66f1de361acbe62634fa757, package.json 650e7a48c398384edbd11ceeb2b495207a670cc0, docs/local-api-server.md f0ed6b8f91087f94a026d288705a2da5b7fd1a4f. Local API models/chat/SSE/auth optional; text-only, rejects tools and image/audio; keep web apps and LAN off, use scoped auth, avoid auto offload if explicitly active; installed compatibility HOLD.
- Current RavenLlamaLocalProvider.kt 92648e3813f21ba3b47e3a52a4414dd42de03d8e nonstreaming localhost, 48 tokens, tryLock, CHAT only; RavenLocalChatSession.kt f1be67270df8530cfa59562beb9ac30ccd0bef65; RavenCommentaryWorker.kt 277ef7dabeaac6c88b128ff2254d8aeaf02f0119 one running/replace pending, TTL/generation. Extend owner rather than parallel service. Session-specific cache, common public prefix only, no disk private cache; ngram-mod shared pool across server slots HOLD isolation evaluation. No automatic raw RPC/network exposure. Authenticated explicitly scoped optional desktop delegation, no secrets or private material by default.
- Model tiers Qwen2.5 0.5/1.5B baseline; Qwen3.5 0.8/2B, SmolVLM2, Gemma 4 E2B (total ~5.1B) / E4B (~8B) candidate; use real weight/peak RAM not effective parameter labels; quantization and KV precision benchmark. Test CPU vs accelerators, cold/warm first token, cancellation, memory, energy/30min thermal, gameplay FPS/audio dropouts, no mandatory subscription. Android PowerManager thermal and memory-pressure callbacks. Small-model neutral/identity/expressive/reinforced/dissent/compact tests with blinded speaker fidelity; Raven NLP contextual reinforcement not weight training. No independent runtime assumed.

### V — original embodiment

Existing portrait loader d0413a7e4fe8bb9717468f83f368e290a8c68c7a uses digest, dimensions, bundled assets only and 8x downsample. RavenLocalChatDialog.kt be5e7ba653c0b75011556bd25f701cb16629d795 animates phase transforms, not lip sync. Prefer event-driven native Canvas/orb then transparent portrait then layered 2D rigs; optional 3D/AR. https://github.com/Inochi2D/inochi2d README 50629a676313333e70973faec930b2c06393dcd3 BSD-2-Clause reported, Godot binding; https://github.com/rive-app/rive-android MIT runtime, authoring separate; Godot MIT, Filament Apache-2.0 https://github.com/google/filament, Godot VRM MIT reported https://github.com/V-Sekai/godot-vrm. VRM expression spec https://github.com/vrm-c/vrm-specification specification/VRMC_vrm-1.0/expressions.md blob 74017309572fbbfcd2880c7fdd5234959a3471b6; standard visemes aa/ih/ou/ee/oh and gaze/blink/override. uLipSync and Rhubarb audio/phoneme reference; no Live2D or Duix license assumption. ARCore Depth documented for Galaxy S23 Ultra; optional user-started camera and Google dependency, not native proof. Shared voice/presentation packet; never substitute speaker; stop on interruption. One world/session with multiple surfaces, not independent duplicate state. Source art never replaced automatically. Native 2D first; physical perf, actual rig binding and asset binary transport HOLD.

### VI — creative and equipment

Existing authoring, identity, asset and resident owners remain upstream. Asset candidate workflow: original locked reference -> explicit variant -> alpha inspection -> layer registration/rig/visemes -> digest + size + provenance -> owner review -> approved lightweight textures/atlas. A rendered concept is not transparent rigged production art. No generated member art uploaded to this public repo. No production generation automation.
- iappyxOS MIT separate generator https://github.com/iappyx/iappyxOS README e2e3cc0c7b7831b4dc822612e8bb7784c9878746 LICENSE 31080112c26cf0b59a12e48abfa3afc39b76e663, observed commit b0f8ef6a0fda06f1f1d8ef18d12c4f4ed622ebea. src/container_app/android/app/src/main/kotlin/com/iappyx/container/KeyManager.kt b70a070bcad54fb91707bf038cdec4eaff7512ca and ApkInjector.kt 461b12788f7689750463f813c57ffa6c0d7b5d2e; src/shell_apk/app/src/main/java/com/iappyx/generated/placeholder/TaskService.java 12ddd4a1c424e09294cdce3b4ec86821c7062299. HTML/JS assets into precompiled WebView APK, binary manifest patch, ZIP alignment, v2 RSA sign via existing Keystore and system installer; NOT arbitrary native Kotlin compilation. Existing new-key/delete paths are not signing recovery. Same-signer check first, owner key custody and backup, no key replacement. Headless JS bridge file access and native functions require explicit origin/permission/allowlist review; never arbitrary privileged generated JS.
- https://github.com/iappyx/iappyxOS-showcase and https://github.com/iappyx/iappyxOS-Launcher-showcase candidate inventories, no direct import. Android AppFunctions https://developer.android.com/ai/appfunctions newer SDK/permissions and OEM support HOLD; native assistant/intent/shortcut/tile/widget/notification listener with separate consent, WorkManager bounded automation, DeX multi-display and overlay physical test. AutoPie, Droidline, DroidBridge permission-scoped automation/MCP references only, licenses/full source audit HOLD. No automatic external effect based on screen data or generated text.

### Wave VII re-entry and acceptance

This checkpoint is documentation only. Prior research rounds used targeted source and upstream documentation, not comprehensive dependency closure. Resolve mutable donors to exact commits before import; blobs above preserve observed coordinates, absent pins/licenses explicitly HOLD. Reconcile current owner routes and private asset inventory inside private source only. Subtract duplicate owners, audit licenses and dependency security, define ordered minimal changes and rollback; verify actual native compile, unit/static negative controls, signer identity, no regression, authorized on-device scenarios, long-run thermal/performance and differentiated member behavior. No production integration or install from this checkpoint. Zero additional spending authorized; no paid CI, model API, storage or deployment. No automatic release/build trigger requested. Resume Research Wave VII first, then only explicitly authorized implementation.

## Full launcher development lineage — checkpoint extension

The 18 numbered engineering waves and the six technology harvest waves (including IV extension) are separate sequences. Preserve prior release lineage, history, exact evidence, and negative results; do not treat new research as replacing earlier working technology. This checkpoint includes a bounded recovery of early wave labels from prior conversation records, not a complete replay or verified every-commit audit.

### Pre-wave foundation and release ancestry

- V16 GOLD Live Goblin is a historical commentary/behavior donor, not the current install target. Historical physical acceptance was reported; exact complete rebuild and missing source closure remain unverified. V20 Goblin Eyes is a sensor donor, not a replacement build.
- Meta Goblin 0.8.0 / 0.9.0 working lineage; 0.9.0 baseline 8eab9eeba5a572d10233aefa0ee580695a78d4e3 is a prior reported source coordinate. Owner designates current working Meta Goblin APK as GOLD; physical installed certificate/version still needs read-only evidence.
- 0.9.3 live carrier candidate 6a93b05074d3d21f26b75a53ce5df8289fb6fc93: prior reported RavenLiveSessionGate 38/38 synthetic checks, source checks 2/2; not connected live provider. GOLD protection/recovery b5adfacb4bbfedf9509902d841d0c8ef65f35bc1, prior reported 6/6 signing fixtures and 16/16 native recovery fixtures; no actual production key or installation. GOLD README blob c584eb40a45120c0c19f126d39d577a6828d2053 read in this checkpoint.
- Existing HOUSE foundation: app drawer/dock/grid/folders, stock and HTML widgets, wallpaper/transitions, profiles/triggers, clippings, plugins, remote editor, resident-only bridge, POSSESS/LEAVE transaction, Office Bar and deterministic System Deck/SurfaceOS/IntelligenceOS. Retain ordinary HOME usability with no AI or network. Goblin Vision, foreground/notification awareness, Follow-Me and privacy gates are material; previous screenshots/user reports do not establish every physical feature.
- 117 commits ahead of GOLD and zero behind at Wave 18 (fresh compare endpoint, 40 changed paths). Historical points remain accessible by immutable commit; no squashing or rewriting.

### Engineering wave recovery index

| Wave | Recovered focus | Evidence/ceiling |
| --- | --- | --- |
| 1 | Scene freshness | Prior conversation reports 0a44fba short commit; current RavenPhoneSceneOS and freshness tests; exact early revision and tests still need audit |
| 2 | Independent perception | Prior reports 5bbd1b9, f8ee8f0, 5810c23; coarse screen and foreground/notification state; exact early revision audit pending |
| 3 | Asynchronous cognition | Prior reports c4454c5, 8708c0c; bounded worker, replace-pending and freshness; early verification pending |
| 4 | Office integration | Prior reports 3299e33, e9c09b7, 3684a38, 325cac1; deterministic owner/context delivery; early verification pending |
| 5 | Resident responsiveness | Prior reported 61/61 host checks, three commits; exact full coordinates not yet recovered |
| 6 | Local cognition | Prior reported 91c6760, 16 new/77 cumulative; loopback llama pilot; source vs real model/device distinct |
| 7 | Contextual perception and individual prosody | Prior reported 25625da, 89/89; early source audit pending |
| 8 | ChatOS conversation and expressive direction | Prior conversation and README local pilot; scoped raw user turns, corrections, silence, local dialogue; exact wave boundary not fully recovered |
| 9 | Local dialogue / role development preceding embodiment | README reports 117 host checks in expressive pilot and 135 prior to Wave 10; exact wave title and commit mapping HOLD, do not invent |
| 10 | Source-bound resident embodiment | 149 host checks (135 prior), seven-field role projection, original Kyu SVG, finite phase animation; native/device held |
| 11 | Original portrait recovery and Follow-Me | 167 default / 179 with pack, 9 staging checks; 6 exact portraits local, no full-body atlas |
| 12 | Execution recovery stop rule | BasicDeploy excluded; truncated RIFF retrieval rejected, no new full replay |
| 13 | Verified binary handoff and independent probes | 179/179 fresh host report; exact six-asset patch and stage; binary remote transfer held |
| 14 | Goblin Voice/Eye and upgrade preflight | 74/74 JVM and 9 mocked upgrade; older native and inference jobs retained; no current device |
| 15 | Correlated voice embodiment and build route | 104/104 plus 9 = 113/113 historical baseline; voice callback and lifecycle, standard public CI |
| 16 | Native compile, draft delivery, explicit local OCR | Actual historical native build and draft delivery receipt; no approved upgrade |
| 17 | Delivery closure and signer recovery | ADB installed-only read-only helper, 6 synthetic cases; later strengthened fixture not yet replayed |
| 18 | Actual narrow semantic inference and interrupted OCR-to-local integration | 9/9 host semantic run; two source-only commits, native/static/lifecycle acceptance outstanding |

These counts cover different suites; never add them into a fabricated total. Wave 17 README's fresh replay claim is not independently supported by current evidence; use the actual Wave 15 historical 113/113, not a new replay. Retain prior reported 193 checks in separate historical checkpoint only if exact suite mapping recovered. No new tests executed in this documentation save. Early engineering wave labels are recovery leads, not exact commit-level acceptance. Further historical research before the six harvest waves (V16/V20, Hakko, AtomApplications, Goblin Brain/Fairytale, iappyx, Android/Windows) is represented as lineage above and in research sections; original sources and previous conversations remain authoritative for unresolved specifics.

### Recovery and continuity policy

Use existing README as the public-safe project chronology, not a separate history owner. Private MemberOS deposits, exact creative anchor records and source-owner graph remain private. Re-read the existing README sections for exact later wave proof and each research donor. All six technology harvest waves plus IV extension are preserved above; Research VII remains planning, not performed. Any additional historical files/commits missing from this index remain recoverable evidence tasks for Wave VII rather than reconstructed facts. No rename of package or installed product, no new build, no merge, no private continuity expansion or added spend.


### Adaptive embodiment power acceptance backlog (Waves 19–30)

Owner-requested planning addition; not implemented or measured. Keep Wave 18 screen-preview assertion repair first. Integrate into existing launcher lifecycle, rendering, resource and inference owners rather than create a competing service. Creative asset authoring may continue independently; deployment remains gated.

- Visibility-driven scheduling: stop ambient frame callbacks, animated decoders and unneeded sensor work when hidden, screen-off or in gaming priority; use finite event-driven reactions where appropriate. No perpetual wake locks, background screen capture or inference loops. Preserve explicit authorized accessibility/capture and active voice session boundaries, user dismissal and ordinary offline HOME.
- Adapt to Android power saver, device idle, charging, thermal status and memory pressure using lifecycle callbacks and platform scheduling. Use hysteresis and graceful recovery; thermal/safety constraints override showcase. Proposed initial resident animation caps: hibernation/static 0, economy 12, balanced 24, performance 30, temporary showcase up to 60 FPS. These are tunable targets, not measured results or display refresh guarantees.
- Share render scheduling and model weights where appropriate; isolate member contexts. Bound active residents, inference concurrency, queues, caches, decoded texture memory and background network work. Defer nonessential tasks under battery/thermal stress or gaming. Respect Doze and WorkManager constraints; do not request battery optimization exemptions by default.
- Preserve master artwork upstream; consume approved lightweight assets only. Use size-appropriate texture tiers, predecoded/cache-bounded atlas frames, procedural transforms where cheaper, static fallbacks, and validated APNG/WebP/GIF decoders as appropriate. Never decode every frame or run hidden animation loops. No private art, manifest coordinates or source-owner graph in this public repository.
- Acceptance against GOLD: controlled equal brightness, refresh, network, workload and temperature; record 30-minute active and multi-hour standby energy, thermal state, frame timing/jank, memory, wake locks and workload-specific regressions. Use supported ADB batterystats/Perfetto/device counters where available; report missing telemetry as HOLD. Exercise hidden/screen-off lifecycle cancellation, thermal throttling/recovery, gaming and low-battery fallbacks, bounded caching, no unauthorized capture, and ordinary launcher functionality. No fabricated device benchmarks or acceptance.

Preserve historical 113/113 regression baseline, actual narrow 9/9 host semantic inference, existing APK delivery, GOLD, Blackwall, unresolved holds and zero added spending. Documentation-only backlog change: no build, release, installation, new permission, or native power-policy activation.

## Haunted Companion Research MAX I — 2026-12-13

Main-first source convergence: native-built baseline 1feae4b410b2dd59c67d46d4b48f6799afc1a789 (Actions run 48701274058, successful native build and disposable draft delivery) merged into main at 738b55e7f172b7f9a935abc13abfdd616cd13f9d. Full three-way tree checked: zero divergent path edits, six main-only mobile-shell changes preserved, 159 candidate path changes, 258 exact leaf entries verified. This is source integration, not fresh combined native execution, release or installed upgrade. Eleven subsequent candidate commits retained at 1a783963564c475b3ff8a1cd20522c2ce3649e88 on haunted-companion-resurrection-max; do not lose them, do not promote uncompiled UI as device-accepted. Keep prior GOLD and separate mobile-shell package unchanged. New work returns to main after bounded acceptance. No private art, personal continuity, backing coordinates, credentials or keys in public source or CI.

### Seven bounded implementation research lanes

1. **Delivery** — reuse build.sh, apply-ravenos-overlay.py, test-commentary-host.sh, device-canary.sh and the existing public standard-runner workflow. GitHub standard public runners are free (https://docs.github.com/en/billing/concepts/product-billing/github-actions); storage and release actions are separate. Existing workflow push filters exclude main and the newest companion branch; manual dispatch is declared but no dispatch executor was available in this turn. First repair/test an explicit compile-only route on the exact candidate without automatic artifact retention, public publication or paid runners. Existing Android mobile-shell workflow is not the native launcher workflow. Private asset pack must remain in an owner-controlled build/stage route; no private input in public runner. Android upgrade requires matching signer or valid rotation lineage (https://developer.android.com/studio/publish/app-signing). Actual installed certificate/key custody, complete rollback, and upgrade approval remain HOLD.
2. **Commentary** — inspected candidate RavenMetaSceneOS.realize: generic app/window/home/notification reports still generated centrally before owner delivery. Recover useful contextual dialogue and quiet/dwell/callback behavior from existing RavenMetaGoblinDialogueOS, RavenMetaGoblinCallbackOS, RavenGoblinBrain and historical 0.9.0 lineage, not another brain. Keep raw diagnostics in trace; unknown/repetitive events silent by default. Compare identical grounded scenes across members; require recognizable voice without labels, no invented screen facts, no screenshot/SystemUI feedback loop, no queue spam.
3. **Visual intelligence** — existing RavenScreenWatchService owns consented pixels, local delta, capture visibility/resize, one-shot preview and revocation; RavenLiveSessionGate owns typed scope and transport contract but real provider delivery remains HOLD. Android single-app capture and stop callbacks: https://developer.android.com/media/grow/media-projection. Extend existing capture with bounded fresh-frame selection, never capture protected content or route raw pixels through generic metadata. Local OCR first; model only on explicit question or high-salience permitted scene. LiteRT-LM Kotlin multimodal route (https://developers.google.com/edge/litert-lm/android), Gemma 4 E2B model (https://developers.google.com/edge/litert-lm/models/gemma-4), Qualcomm sample reference (https://github.com/google-ai-edge/litert-samples). Official catalog lists ~2583 MB for E2B; model bytes are not peak RAM, S26 benchmark is not S23 evidence. Compare smaller visual model and existing Qwen text baseline; actual model licensing, dependency pin, speed and RAM HOLD. Gemini Live docs https://aistudio.google.com/docs/live-api list input 16 kHz PCM, JPEG at <=1 FPS, output 24 kHz PCM, WSS and interruption. Pricing https://aistudio.google.com/docs/pricing#gemini-4-live lists free tier but product-improvement use; restrict any later explicitly authorized free-tier canary to synthetic non-sensitive material, no paid fallback. Short-lived token route https://aistudio.google.com/docs/live-api/ephemeral-tokens; no credential embedded in APK. Actual entitlement/authentication/egress/transport not tested.
4. **Embodiment** — reuse existing RavenGoblinVisionOverlay and candidate RavenOrbPresentation. Native AnimatedImageDrawable supports animated WebP and finite loops (https://developer.android.com/reference/android/graphics/drawable/AnimatedImageDrawable). Existing original asset pipeline and expression/controller pilots are upstream; no new art or duplicate animation engine. Idle host independent of active speaker, finite idle animation bursts, stable pivot, semantic expression evidence, no replay on unchanged state. Tap/drag/hold existing surfaces; no new permanent Home buttons. Test expression mapping, cache bounds, hide/lock/revoke, reduced motion, failed decode and speaker swap.
5. **Voice and rhythm** — existing RavenGoblinVoice/RavenVoiceTurnGate are one-shot recognition + installed offline TTS, not duplex. sherpa-onnx Android streaming ASR/VAD/TTS examples https://github.com/k2-fsa/sherpa-onnx/tree/master/android are donor candidates; pin and verify code and model licenses before import. Reuse session, cancellation and correlated playback callbacks; separate mic and media streams. RavenMediaSessionSenseOS already reads playback state/position metadata; use timestamped actual player position for transport phase only, not invented BPM. Optional capture https://developer.android.com/media/platform/av-capture obeys source app policy; no recording/persistence or bypass. Interruption target: stop stale speech/frames on user barge-in and prevent old callbacks from resuming playback. Rhythm remains HOLD until real beat evidence.
6. **Invocation and UX** — HOME and ASSISTANT roles separate. Android role eligibility via VoiceInteractionService or ACTION_ASSIST (https://developer.android.com/reference/kotlin/androidx/core/role/RoleManagerCompat); native service reference https://developer.android.com/reference/android/service/voice/VoiceInteractionService. Samsung Side button availability requires actual OEM selection test; no forced role change. Preserve existing Home/Studio, permission deck and explicit consent. Keep four existing compact navigation destinations, one orb, search and favorites. SystemDeckPane contains individual action buttons for haunt modes, permissions, traces and local pilot; consolidate into selectors/toggles and an advanced diagnostics section, not new layers of nested menus. No feature deletion or permission widening.
7. **Power and experiential acceptance** — existing screen monitor and lifecycle gates plus Android thermal API https://developer.android.com/games/optimize/adpf/thermal. Static fallback when hidden/locked/power saver; adaptive finite animation and bounded inference, never force higher display refresh or alter another app's game settings. Measure 30-minute gaming/audio/companion sessions against GOLD with matched settings; latency, jank, thermal, peak RAM, battery and interruptions. Ten proposed device scenarios: Home animated orb, quiet app transitions, evidenced music response, real shared-screen question, barge-in, distinct member delivery, drag during game, lock/revoke, offline HOME, same-signer upgrade. Checklist selection is not measured execution. Freeze these as targets; no hardware acceptance claimed.

Research sweep is source/documentation inspection, not external model/voice execution, native build, or hardware proof. All seven lanes have a specific existing owner and acceptance requirement; stop broad research until these concrete implementation gaps are exercised. Zero additional spending authorized. No new Home controls or new OS.

## Haunted Companion Resurrection MAX III–VI — 2026-12-13

Main build workflow repaired at 153344ba0c4c7cd5b08aa7db7c902cd55eed9881: main is a native build trigger; standard public runner, 30-minute bound, cache disabled, artifact retention opt-in. Existing draft-only route remains separate. Reconciled companion candidate: 986d478e9201f0e14ca65168915f753f955e1344 (haunted-companion-resurrection-max), preserving all six independent main mobile-shell paths. Native acceptance run: https://github.com/hurrisonferd/RavenOS-Home/actions/runs/49144681268 . No approved upgrade or promotion.

- MAX III: obsolete ecology/whole-phone build patches no longer reinsert the deleted resident card or overwrite native Home navigation. Existing summon, feed, command, awareness, Tasker and optional hotspot routes preserved. Four permanent Home navigation controls; newly initialized ghost hotspots default off. Native build is required before code promotion.
- MAX IV: original 16-state artwork normalized into a 512x512 private derivative with bounded cell padding; original 128px animated WebP verified. The two-file private owner-build input is not in Git or public CI. Exact stage script blob 6f401b0f4c8651de1be3aeeb3ea437ae5e28827c passed 20 local checks including malformed, duplicate, corrupt and symlink rejection. Exact orb policy/test blobs e77669bfdc333f39de39f07573b7067cd5e528bb and 3172da79e1015fe411538418d5305adedb2c6e8c passed 178/178 local Kotlin/JVM checks. Conservative expression selection, finite hover bursts and owner isolation wired as candidate Android source, not device proof. Private owner-controlled build can explicitly use RAVENOS_ORB_PACK with build.sh; signing and private APK delivery remain held.
- MAX V: routine window and notification events, unknown apps, low motion and coarse media flags quiet by default; natural known-app and Home lines, exact prior retirement protocol and evidence ledger retained. Existing scene regression extended for silence and individualized greetings. Native/combined regression gate not assumed passed.
- MAX VI: Studio uses one haunt selector, one local-model action, and expandable setup, audio and diagnostics; independent permission actions and original owner routes preserved. Four Home navigation actions unchanged. Runtime usability requires device acceptance.
- Local multimodal, streaming voice, assistant role and real playback rhythm remain pending existing-owner implementations; no new provider, credential, spend, permission or effect grants. Stop adding runtime changes while the combined native gate is unresolved. Main integration of candidate only after exact acceptance and reconciliation.

Evidence boundary: source checks and exact readback are not Android execution. This checkpoint records candidate recovery on main, not a merge of unaccepted application changes.

## Haunted Companion Resurrection MAX VII–XI — 2026-12-13

- MAX III–VI source/native closure: candidate 986d478e9201f0e14ca65168915f753f955e1344 passed native compile, assembly, package and disposable signer checks (Actions 49144681268). Integrated exact three-way union on main at d24c94fca3a8909f53ab6484355dabccd8109b48, 21 paths, 265 leaf entries, zero conflicts. The four independent main README/live-gate/test paths and six earlier mobile-shell paths remain intact. Fresh combined main canary 49145258365 passed. No APK retention or upgrade authorization.
- MAX VII: integrated dormant LiveSessionGate media bounds at 63e079caa9275f0b2d5e59946a33719350bb8045: max 512 KiB JPEG marker-framed payload, one frame per second, bounded sample-aligned PCM (6400 bytes maximum), semantic payload 8192 bytes maximum. Existing signed-grant regression (58) and new synthetic media/interruption regression (26) passed against exact source/test blobs. JPEG marker checks do not certify actual image encoding, camera/capture consent, or semantic meaning. Host time, production verifier, provider authentication, transport drain, actual visual inference and audio remain HOLD. No provider or private data transmission enabled.
- MAX VIII: candidate voice turn gate quarantines both new capture and playback while Android stop is unconfirmed; stale callbacks rejected. Focused exact Kotlin gate test 19/19 passed locally. Wired to existing Goblin Voice stop path, not duplex or automatic microphone capture.
- MAX IX: candidate HOME declares explicit ACTION_ASSIST filter alongside HOME/LAUNCHER filters. Intent handling discards assist context extras and opens existing visible ChatOS chooser only when unlocked; no microphone, screen capture or automatic role assignment. Exact manifest patch fixture checks 16/16 across original and previously patched manifests, including idempotence and no added permission. Samsung Side button availability remains device HOLD.
- MAX X: candidate thermal-aware orb policy blocks new animation bursts at moderate or worse Android thermal pressure; finite idle cadence 20s Haunted/default, 12s Feral, 8s Apocalypse. Existing motion, lock, preview, reduced-motion and saver guards retained. Exact policy/tests passed 438/438 JVM checks. No battery, jank, thermal or physical animation measurements claimed.
- MAX XI: original two-asset private input reverified and staged twice idempotently with exact stage script blob 6f401b0f4c8651de1be3aeeb3ea437ae5e28827c; 307604-byte hover WebP and 405696-byte expression atlas exact digest matches. No private binaries uploaded. Private APK build and installed certificate comparison remain HOLD; no uninstall or key regeneration.
- Combined VIII–X candidate 769824c8e8c787e10f4b6d9c3d965b45cc976175, based on native-built main d24c94fc; canary 49145611958. At checkpoint the overlay/manifest patch, identity, screen bridge and combined JVM regressions passed; native Kotlin compile still running. No promotion until native acceptance. Preserve exact candidate and do not lose it behind another branch campaign. No new Home buttons, provider credentials, spending or permission grants.

Native run links: https://github.com/hurrisonferd/RavenOS-Home/actions/runs/49145258365 and https://github.com/hurrisonferd/RavenOS-Home/actions/runs/49145611958 .

## Haunted Companion MAX XII — native visual refinement

Raven requested beautiful Home and Studio surfaces with no fifty-button interface. Retain the approved wallpaper-first layout, native app drawer, sound deck, Studio, menu and Kyu orb. Design direction: obsidian/plum, pearl text and restrained rose accents. Candidate c75c8539513ce77a295971e5f3ee51326da2417b adds shared native styling primitives in RavenSurfaceStyle.kt; 52sp lightweight clock, subtle wallpaper label shadows, compact search and unified four-action navigation dock; two primary Studio cards and four inline expandable sections, coherent menu typography, single Studio edge menu with ChatOS still reachable. Existing app actions, long-press commands, permission controls, explicit ASSIST invocation and diagnostics preserved. 20 source invariants passed and all four changed files read back exactly. Native canary 49146234990 is the acceptance route. No screenshot or physical layout test, no new private artwork exposure, permission grant, spending or release. Color palette, type and grouping are presentation defaults, not measured UX acceptance.

Prior MAX VIII–X candidate 769824c8e8c787e10f4b6d9c3d965b45cc976175 passed complete native canary 49145611958 and was integrated into main at 83ae7ef9b5a2734c49db583d8f70f3ee099f175a: nine changed paths, 266 exact leaf entries, zero conflicts, preserved README. Fresh combined main run 49146318426. Visual changes remain on the named companion candidate until their own native acceptance. No APK retained. Private asset assembly, signing continuity, Samsung device acceptance, real multimodal inference and continuous voice remain HOLD.

Build evidence: https://github.com/hurrisonferd/RavenOS-Home/actions/runs/49145611958 ; https://github.com/hurrisonferd/RavenOS-Home/actions/runs/49146234990 ; https://github.com/hurrisonferd/RavenOS-Home/actions/runs/49146318426 .

## MAX XII — Raven-approved visual acceptance and test delivery

Raven approved the two-screen Home/Studio schematic on 2026-12-13 and requested actual launcher fidelity followed by testing/debugging. The schematic is a design reference, not device evidence. Keep original wallpaper/customization and Kyu's private original orb rather than baking the schematic artwork into the APK.

Visual acceptance targets:
1. Home: system insets, upper-left lightweight clock/date, wallpaper-first open middle, eight favorites in two rows of four, compact search, one rounded dock with Apps/Sound/Studio/Menu. No permanent Raven Deck or duplicate resident/Chat cards.
2. Studio: native tab strip, Studio title/subtitle, Haunt intensity selector card, local intelligence card, four inline expandable rows (Awareness & permissions, Launcher & Office, Audio controls, Advanced diagnostics). No default expansion, nested menu maze or lost controls; permission scopes remain explicit. Short visible local-server disclosure remains deliberately present.
3. Orb: one compact draggable host when separately enabled, original verified private hover/expression assets, distinct speaker identity, quiet routine transitions. Public canary cannot certify this private-art target.
4. Physical acceptance: capture real Home/Studio screenshots at ordinary and enlarged font sizes; compare clipping, touch targets, layout, readability on light/dark wallpapers and action reachability; exercise app launch/search, Sound, Studio, menu, expansions, orb taps/drag/lock and permissions. Preserve existing settings, signer and GOLD. No test-install over an incompatible signer.

Native visual candidate c75c8539513ce77a295971e5f3ee51326da2417b failed Kotlin compile in run 49146234990 at RavenSystemDeckPane.kt:49: read-only popupBackground assignment. Fixed using setPopupBackgroundDrawable, compacted Studio front-card copy, preserved technical routing details under readiness and permission information under Awareness. Repaired candidate a1575eea331001e6cf12f55aa6d807fe3eff1bd0; 12 source invariants and exact two-file readback verified. New run 49146762319, last observed in_progress/pending. Explicit one-day disposable canary retention on the named candidate branch only when the existing retain marker is present; no release publication; fail if either private orb file appears in public APK. This is a debug/test artifact, not a signed upgrade. No added Home controls.
Prior integrated main native run 49146318426: in_progress/pending at 83ae7ef9b5a2734c49db583d8f70f3ee099f175a. Do not claim physical acceptance or completed visual promotion until evidence. Private asset staging and matching installed signer remain held.

Build: https://github.com/hurrisonferd/RavenOS-Home/actions/runs/49146762319

## MAX XIII — first device feedback and behavioral debugging

Raven installed/reviewed the MAX XII test UI on 2026-12-13 and reported substantially improved Home/Studio layout, rapid compact-widget speaker switching, diagnostic commentary, improved awareness when Eye active, and suspected excess RAM/resource consumption with Eye. Screenshots establish dock, search, Studio cards, cross-app overlay, bright edge aura, player metadata, app-return reports, and active/resize Eye status; no measured RAM, visual inference or signer continuity established. Preserve approved layout. Native-built visual candidate a1575eea331001e6cf12f55aa6d807fe3eff1bd0 passed run 49146762319 and integrated into main at 67443f9742e76d6c744febb4565c4f73c57bf689: five changed paths, 267 exact leaves, zero conflicts.

Next bounded candidate 2c2fca6f87a08823958264e73f6baa0f235749af: stable compact Meta Goblin fallback when private orb unavailable; 12s ambient presentation gap with no queued ambient backlog; no silent packet replaces existing visible speaker; 4.5–7s automatic line dwell; explicit tap exposes existing Ask/Stop controls; manually expanded views protected from ambient updates; smaller passive overlay and subtler edge aura. Screen capture cap 720 short edge / 1600 long edge, two RGBA buffers retained, coarse analysis no faster than 1.5s and motion commentary emit gap 3s; monotonic elapsed clock. At 1080x2400 this is 55.6% fewer pixels per buffer, not measured process RAM. Lower capture resolution may reduce OCR accuracy; full-rate ImageReader callbacks still on main thread, profiling remains necessary. Existing explicit preview/revoke and content visibility gates preserved. Natural media lines for additional members, no visible artist-field boilerplate, silence for Eye lifecycle and repeated app-visit reports outside retained Kyu callback contract. Real semantic screen understanding remains HOLD.

17 source invariants and exact six-file readback verified. New JVM policy fixtures for cadence and portrait/landscape capture bounds wired into existing CI; execution pending. Candidate build 49149398565 requests one-day debug test artifact and excludes private orb assets. Do not promote until native gate passes and reconcile main; no new buttons, paid actions, private asset disclosure or permission changes. Device acceptance: compare with and without Eye in matched five-minute sessions; measure PSS, native/graphics memory, frame jank and thermals if available, plus readable preview/OCR, stable chip, no clipped clock or other controls, meaningful commentary, permission revocation. Physical measurements and exact placement remain HOLD.

Build: https://github.com/hurrisonferd/RavenOS-Home/actions/runs/49149398565

## MAX XIV — private native orb import, memory reduction and upgrade custody

MAX XIII candidate 2c2fca6f87a08823958264e73f6baa0f235749af passed native canary 49149398565 and converged into main 7e03b15cf33c15c340b759796890973d6880d6bd (six paths, 267 exact leaves, zero conflicts). Its 12-second ambient gap, stable compact host, lighter aura, dialogue refinements and 720/1600 Eye bounds are accepted source/native behavior, not yet device-reviewed.

Raven requests all further improvements, original animated Kyu orb actually mounted, and in-place updates instead of repeated uninstall/reinstall. Reuse the existing RavenVisualAssetStore, overlay, Home Menu, signing custody and device canary owners. One contextual "Import Kyu’s orb" Menu action invokes Android's OpenDocument picker, no permanent Home control, new storage permission or private binary in public CI. The candidate verifies the existing two-entry ZIP against exact byte counts and SHA-256 pins, bounds compressed input to 1 MiB, never extracts arbitrary paths, writes atomically into app-private no-backup storage, verifies readback, and resets the existing renderer cache. Imported assets remain through compatible updates, not uninstall. Bundled owner-controlled build path retained. Provider reads occur outside the renderer lock. JVM exact parser/test blobs 02466b8a7a76ed82267f867bdc50bfe39a4b19f7 and 3d4d8d32e4a034b6d4afacd536786cbbc6310a7c passed 9 public negative checks and 18 checks with the original private package (inclusive, not additive). Initial candidate ee2bdd1c9095c9b938f70c3b7e286c1f19a93c03. Follow-up f63722d6a76eb841827449ec1e95320c7e0b856c removes duplicate full-frame preview IntArray, writes ARGB output one reusable row at a time, recycles failed bitmaps, catches allocation failure. At 720x1600, removes roughly 4.61 MB of transient pixel-array storage per explicit snapshot; process RAM and OCR/device performance remain unmeasured. Still main-thread ImageReader callbacks; semantic visual understanding and off-main processing are unresolved.

Upgrade root cause established from native build logs: 49146762319 versionCode 11 signer 62479c76c152302f7b164ddb5e84d6f2f58be4c4b6b331f7df7ee3153de88926; 49149398565 versionCode 11 signer 8dfdaedfdbc9846e457db3e24cf3fdcf666aa17264f3e7c39696eff0f7a8794d. Distinct disposable keys, same package com.ravenos.launcher. These are public certificate digests, not private keys or proof of the actual installed signer. New candidate versionName 0.9.3 / versionCode 12; code bump does not fix certificate mismatch. Keep existing SIGNING-CUSTODY.md / enroll-signing-key.sh / sign-pinned-apk.sh / device-canary.sh --installed-only and --inspect-only. Owner key remains NOT_ENROLLED; no keystore/password in chat, Git or cloud CI, no key generation, forced uninstall or migration. Recover existing key if possible. If irrecoverable, only separately approved one-time migration after verified data/permission backup and recovery, followed by reuse of the same owner key and increasing version codes. Public test artifacts remain disposable, not upgrade-approved.

23 source invariants across two commits plus exact readback verified. Latest combined candidate run 49150220615 last observed in_progress/pending: https://github.com/hurrisonferd/RavenOS-Home/actions/runs/49150220615 . Native import, actual animation, RAM comparison, same-signer upgrade and semantic model acceptance remain HOLD. No new permanent Home buttons, paid actions or private artwork exposure. Prior approved layout unchanged.

## MAX XV — restore the original Meta Goblin quality and compact identity

Raven's 0.9.3 device screenshots and feedback: Home/dock retained, smaller stable text chip and quieter aura visible; original commentary felt better, chip lost elf names/emojis/kaomoji, no visible Kyu orb. Media buffering and repeated System Deck reports still spoke. No evidence of completed orb import, actual decoder failure, performance measurement, or same-signer update. Native-built MAX XIV f63722d6a76eb841827449ec1e95320c7e0b856c (run 49150220615 success) merged into main a706e81079ee2819d8276f70d3a8304ccd975604, eight paths, 269 exact leaves, no conflicts; device acceptance is partial.

Original donor recovered from Jarvis-Private f9bfd7939bace77fd2242ac60cc03a06002eb9ee at Apps/RavenOSLauncher/APK-Versions/RavenOS-Launcher-v0.9.0-Meta-Goblin-Upgrade-9464b268/README.md, plus Apps/RavenOSLauncher/Builder/V16Plus/RavenMetaGoblinWriterOS.kt and RavenOS/META-GOBLIN-GOLD-CURRENT.json. Actual RavenOS-Home source 9464b2681e82c34549aaaaf9d3a5a017624247c8 compared. Old GoblinBrain invokes callback memory, episode, scene fusion, meta commentary and DialogueBank on ordinary admitted beats; new attributed-only path suppresses several of those layers and uses narrowly grounded scene lines. Restore quality via validated composition and owner-native prosody, not rollback of newer rejection, posting, consent and privacy contracts. Old scene snapshot joins are not automatically valid current evidence; keep explicit source/time/invalidation binding. No full old-engine reintegration yet.

Candidate b20d625d370b3aa22d7f838f2bd0a9abb88e11b9 restores last admitted ownerLine and member accent in compact widget, width 184dp fallback / 168dp with orb, no silent churn and retained 12s ambient gate. Kyu body remains distinct from actual speaker identity. Import success distinguishes currently displayed orb from verified stored art with display pending. Existing private two-file pack reverified locally: 128x128 WebP 16 frames, 512x512 atlas, both exact manifest digests. Current 0.9.3 supports Menu > Import Kyu's orb; public canary does not bundle artwork. No inferred import or physical rendering success. Suppress ordinary System Deck and buffering lines, refine six owner-specific music phrases using grounded player metadata; preserve existing proof/retirement and join tests. Added regression expectations for these quiet events; 15 source invariants, four exact file readbacks, native and updated regression execution pending. Build 49152609825: https://github.com/hurrisonferd/RavenOS-Home/actions/runs/49152609825 . Approved layout and four Home controls unchanged. No private art disclosure, release promotion, new permissions, spend or signer enrollment.
