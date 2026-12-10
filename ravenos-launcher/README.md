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
