#!/usr/bin/env bash
set -euo pipefail

APK="${1:-RavenOS-Launcher-debug.apk}"
PKG="com.ravenos.launcher"
MODE="${2:---inspect-only}"
if [[ "$APK" == "--installed-only" ]]; then
  [[ "$#" == 1 ]] || { echo "BLOCKED: --installed-only takes no other arguments" >&2; exit 2; }
  MODE="--installed-only"
fi
[[ "$MODE" == "--inspect-only" || "$MODE" == "--install" || "$MODE" == "--installed-only" && "$APK" == "--installed-only" ]] || {
  echo "BLOCKED: use --installed-only, --inspect-only, or --install" >&2; exit 2;
}

if ! command -v adb >/dev/null 2>&1; then
  echo "BLOCKED: adb is not installed or not on PATH" >&2
  exit 2
fi
if [[ "$MODE" != "--installed-only" && ! -s "$APK" ]]; then
  echo "BLOCKED: APK not found: $APK" >&2
  exit 2
fi
SIGNER="${APKSIGNER:-$(command -v apksigner || true)}"
if [[ -z "$SIGNER" && -n "${ANDROID_HOME:-}" ]]; then
  SIGNER="$(find "$ANDROID_HOME/build-tools" -type f -name apksigner | sort -V | tail -1)"
fi
[[ -x "$SIGNER" ]] || { echo "BLOCKED: apksigner required" >&2; exit 2; }
AAPT="${AAPT:-$(command -v aapt || true)}"
if [[ -z "$AAPT" && -n "${ANDROID_HOME:-}" ]]; then
  AAPT="$(find "$ANDROID_HOME/build-tools" -type f -name aapt | sort -V | tail -1)"
fi
[[ -x "$AAPT" ]] || { echo "BLOCKED: aapt required for package/version checks" >&2; exit 2; }
[[ "$(adb get-state 2>/dev/null)" == "device" ]] || { echo "HOLD: connect one authorized device; no waiting or installation" >&2; exit 2; }
SERIAL="$(adb get-serialno)"
CERT_TMP="$(mktemp -d)"
trap 'rm -rf "$CERT_TMP"' EXIT
cert_digests() {
  local report
  report="$("$SIGNER" verify --verbose --print-certs "$1")" || return 1
  # Build-tools output may use either Signer #1 or V2 Signer: labels.
  printf '%s\n' "$report" | sed -nE 's/^(V[0-9.]+ )?Signer( #[0-9]+)?:? certificate SHA-256 digest: ([0-9A-Fa-f]{64})[[:space:]]*$/\3/p' | tr '[:upper:]' '[:lower:]' | sort -u
}
if [[ "$MODE" != "--installed-only" ]]; then
  CANDIDATE_CERTS="$(cert_digests "$APK")"
  [[ -n "$CANDIDATE_CERTS" ]] || { echo "BLOCKED: candidate signature missing" >&2; exit 2; }
  printf 'candidate certificate SHA-256:\n%s\n' "$CANDIDATE_CERTS"
fi
INSTALLED_PATHS="$(adb shell pm path "$PKG" | tr -d '\r')"
[[ "$(printf '%s\n' "$INSTALLED_PATHS" | grep -c '^package:' || true)" == "1" ]] || {
  echo "HOLD: missing package or split APK install; single-base backup is insufficient" >&2; exit 2;
}
INSTALLED_BASE="$(printf '%s\n' "$INSTALLED_PATHS" | sed -n 's/^package:\(.*\/base\.apk\)$/\1/p')"
[[ -n "$INSTALLED_BASE" ]] || { echo "BLOCKED: existing launcher base APK not found; upgrade-only canary" >&2; exit 2; }
adb pull "$INSTALLED_BASE" "$CERT_TMP/installed.apk" >/dev/null
INSTALLED_CERTS="$(cert_digests "$CERT_TMP/installed.apk")"
[[ -n "$INSTALLED_CERTS" ]] || { echo "BLOCKED: installed signature unavailable" >&2; exit 2; }
printf 'installed certificate SHA-256:\n%s\n' "$INSTALLED_CERTS"
if [[ "$MODE" == "--installed-only" ]]; then
  installed_report="$("$AAPT" dump badging "$CERT_TMP/installed.apk")"
  package_line="$(printf '%s\n' "$installed_report" | grep -E "^package: name='com\.ravenos\.launcher' versionCode='[0-9]{1,10}' " || true)"
  [[ -n "$package_line" && "$package_line" != *$'\n'* ]] || { echo "HOLD: installed package identity ambiguous" >&2; exit 2; }
  printf '%s\n' "$package_line"
  printf 'installed APK SHA-256: '
  sha256sum "$CERT_TMP/installed.apk" | cut -d ' ' -f 1
  echo "INSTALLED_ONLY: no install, signing, or launcher data mutation performed"
  exit 0
fi
[[ "$CANDIDATE_CERTS" == "$INSTALLED_CERTS" ]] || { echo "HOLD: certificate mismatch; never uninstall to force upgrade" >&2; exit 2; }
echo "PASS: signing certificate sets match"
# Preflight only: no install or package mutation here.
require_upgrade_identity() {
  local candidate_report installed_report candidate_code installed_code
  candidate_report="$("$AAPT" dump badging "$1")" || return 1
  installed_report="$("$AAPT" dump badging "$2")" || return 1
  candidate_code="$(printf '%s\n' "$candidate_report" | sed -nE "s/^package: name='com\.ravenos\.launcher' versionCode='([0-9]{1,10})'.*$/\1/p")"
  installed_code="$(printf '%s\n' "$installed_report" | sed -nE "s/^package: name='com\.ravenos\.launcher' versionCode='([0-9]{1,10})'.*$/\1/p")"
  [[ "$candidate_code" =~ ^[0-9]{1,10}$ && "$installed_code" =~ ^[0-9]{1,10}$ ]] || {
    echo "HOLD: package identity or versionCode unavailable" >&2; return 1;
  }
  (( 10#$candidate_code > 10#$installed_code )) || {
    echo "HOLD: candidate versionCode must exceed installed versionCode" >&2; return 1;
  }
  printf 'PASS: package identity and upgrade versionCode (%s -> %s)\n' "$installed_code" "$candidate_code"
}
require_upgrade_identity "$APK" "$CERT_TMP/installed.apk" || exit 2
if [[ "$MODE" == "--inspect-only" ]]; then
  echo "INSPECT_ONLY: no installation performed"
  exit 0
fi
[[ "${RAVEN_HOME_BACKUP_VERIFIED:-}" == "YES" ]] || { echo "HOLD: verify Home recovery/backup before --install" >&2; exit 2; }
[[ "${RAVEN_INSTALLED_APK_BACKUP:-}" != "" && -s "$RAVEN_INSTALLED_APK_BACKUP" ]] || { echo "HOLD: supply exact installed APK backup path" >&2; exit 2; }
cmp -s "$CERT_TMP/installed.apk" "$RAVEN_INSTALLED_APK_BACKUP" || { echo "HOLD: installed APK backup differs" >&2; exit 2; }
echo "RAVENOS DEVICE CANARY"
echo "device=$SERIAL"
echo "apk=$APK"

printf '\n[1/8] inspect packaged haunted surfaces\n'
if command -v unzip >/dev/null 2>&1; then
  unzip -l "$APK" | grep -F 'assets/widgets/ravenos_office.html' >/dev/null \
    || { echo "FAIL: bundled RavenOS Office widget missing from APK" >&2; exit 1; }
  unzip -l "$APK" | grep -F 'assets/wallpapers/ravenos_office.html' >/dev/null \
    || { echo "FAIL: bundled RavenOS Office wallpaper missing from APK" >&2; exit 1; }
  echo "PASS: bundled Office widget + Office wallpaper packaged"
else
  echo "PENDING: unzip unavailable; packaged asset inspection skipped"
fi

printf '\n[2/8] install distinct RavenOS package\n'
adb install -r "$APK"
PATH_RESULT="$(adb shell pm path "$PKG" | tr -d '\r')"
[[ "$PATH_RESULT" == package:* ]] || { echo "FAIL: $PKG not installed" >&2; exit 1; }
echo "PASS: $PATH_RESULT"

printf '\n[3/8] verify package identity + services\n'
PACKAGE_DUMP="$(adb shell dumpsys package "$PKG" 2>/dev/null | tr -d '\r')"
grep -m1 -E 'versionName=|versionCode=' <<<"$PACKAGE_DUMP" || true
if grep -q 'IappyxWallpaperService' <<<"$PACKAGE_DUMP"; then
  echo "PASS: RavenOS live-wallpaper service registered"
else
  echo "FAIL: RavenOS live-wallpaper service not registered" >&2
  exit 1
fi
if grep -q 'RavenScreenWatchService' <<<"$PACKAGE_DUMP"; then
  echo "PASS: owner-armed Goblin Eye service registered"
else
  echo "FAIL: Goblin Eye MediaProjection service not registered" >&2
  exit 1
fi
echo "PASS: package=$PKG"

printf '\n[4/8] launch RavenOS\n'
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null
sleep 2
echo "PASS: launch intent sent"

printf '\n[5/8] HOME role\n'
HOME_HOLDERS="$(adb shell cmd role get-role-holders android.app.role.HOME 2>/dev/null | tr -d '\r' || true)"
if grep -qx "$PKG" <<<"$HOME_HOLDERS"; then
  echo "PASS: RavenOS owns HOME"
else
  echo "PENDING: RavenOS is not default HOME yet"
  echo "Action: System Deck -> MAKE RAVENOS DEFAULT HOME"
fi

printf '\n[6/8] Office Bar / Goblin Eye notification channels\n'
NOTIF_DUMP="$(adb shell dumpsys notification 2>/dev/null || true)"
if grep -q 'ravenos_office_bar' <<<"$NOTIF_DUMP"; then
  echo "PASS: RavenOS Office Bar channel observed"
else
  echo "PENDING: Office Bar channel not observed yet"
  echo "Action: open System Deck -> WAKE OFFICE BAR"
fi
if grep -q 'ravenos_goblin_eye' <<<"$NOTIF_DUMP"; then
  echo "PASS: Goblin Eye channel already observed"
else
  echo "PENDING: Goblin Eye channel appears after first owner-armed capture session"
fi

printf '\n[7/8] awareness grants\n'
NOTIF_LISTENERS="$(adb shell settings get secure enabled_notification_listeners 2>/dev/null | tr -d '\r' || true)"
ACCESSIBILITY="$(adb shell settings get secure enabled_accessibility_services 2>/dev/null | tr -d '\r' || true)"
if grep -q "$PKG" <<<"$NOTIF_LISTENERS"; then
  echo "PASS: notification + media-session awareness enabled"
else
  echo "PENDING: notification awareness disabled"
fi
if grep -q "$PKG" <<<"$ACCESSIBILITY"; then
  echo "PASS: foreground awareness enabled"
else
  echo "PENDING: foreground awareness disabled"
fi

printf '\n[8/8] deterministic / cross-surface live canary\n'
cat <<'EOF'
On-device checks:
  1. HOME: confirm the small R edge tab is visible without blocking ordinary icon/widget interaction.
  2. Tap R -> Raven Menu opens with Quick Deck / Home / Apps / Search / System / Gesture controls.
  3. Long-press R -> RavenOS Gesture Controls opens directly.
  4. Open Quick Deck -> MEDIA/RING/ALARM sliders work immediately without entering Studio or configuring AI.
  5. From Quick Deck, Home / Apps / Search / System buttons each reach the expected destination.
  6. System Deck -> NAVIGATION / ERGONOMICS shows current UP/DOWN mappings and exposes OPEN RAVEN MENU / CONFIGURE GESTURES / RESET GESTURES.
  7. Raven Search: `gestures` -> returns current mapping. `gesture up menu` -> upward swipe opens Raven Menu. `gesture down none` -> downward launcher action is disabled while the R edge tab still works.
  8. Raven Search: `gestures off` -> both vertical launcher gestures stop firing. Explicit R menu must still reach Apps/Search/System. `gesture reset` restores Up=Apps / Down=Search.
  9. Raven Search: `quick deck` -> native Quick Deck opens.
 10. HAUNTED Home Whisper should be visibly smaller than the earlier billboard-sized build; LIVED-IN is smaller still. FERAL/APOCALYPSE deliberately scale larger.
 11. Swipe into SYSTEM Deck and confirm APP = com.ravenos.launcher.
 12. Run LOCAL RAVENOS CANARY and record readiness.
 13. Raven Search: media 37 -> media volume should become 37%.
 14. Raven Search: office kyu -> Office Bar, Home Whisper, and Home Aura all switch to 💗 KYU / KYU accent / KYU note.
 15. In SYSTEM Deck -> SURFACE INTEGRITY, refresh. CANONICAL should be SETTLED/CURRENT; OFFICE_BAR should be POSTED/CURRENT; HOME_AURA and HOME_WHISPER should be RENDERED/CURRENT. FOLLOW_ME may be INACTIVE until explicitly enabled.
 16. In Studio -> Widgets, place bundled "RavenOS Office". It must show the same current owner/note/accent as Home and update live on `office atom`, `office yori`, then `office auto`.
 17. Refresh SURFACE INTEGRITY after the widget visibly changes. WIDGETS must graduate from DISPATCHED/CURRENT to CONSUMED/CURRENT with detail identifying widget=ravenos_office.
 18. In Studio -> Wallpapers, select bundled "RavenOS Office". It must receive the same owner/accent/note and react to later office changes without reloading the launcher.
 19. Refresh SURFACE INTEGRITY after the wallpaper visibly changes. WALLPAPER_CHANNEL must graduate from DISPATCHED/CURRENT to CONSUMED/CURRENT with detail wallpaper_js.
 20. Change resident again (`office kyu`, `office atom`, or `office yori`) and refresh integrity. Both WIDGETS and WALLPAPER_CHANNEL must acknowledge the new exact canonical updatedAt.
 21. Raven Search: office auto -> deterministic context routing resumes across Home, Office Bar, Follow-Me, widget, and wallpaper.
 22. Raven Search: haunt calm -> Home Whisper hides, Home Aura becomes minimal, Follow-Me disappears even if overlay permission remains granted.
 23. Raven Search: haunt lived-in -> compact Home presence returns while Follow-Me remains suppressed.
 24. Raven Search: haunt haunted / feral / apocalypse -> projections intensify without granting any new Android permission.
 25. Raven Search: clear office cadence, then rapidly bounce Spotify -> browser -> Settings and trigger several notifications. `office cadence` must show accepted + suppressed counts; lower haunt levels should suppress more flapping.
 26. Repeat the same quick switching in APOCALYPSE. `office cadence` should show a much shorter hold/duplicate window and visibly faster resident changes.
 27. Confirm a higher-priority event (screen off / battery low / power transition) can interrupt ordinary app/notification dwell instead of waiting behind it.
 28. Enable Foreground Awareness; switch Spotify/browser/Settings and verify deterministic owner/note changes and human-readable app labels.
 29. Grant overlay access; run `follow me` and verify the draggable Office chip follows across apps. Refresh SURFACE INTEGRITY: FOLLOW_ME must become RENDERED/CURRENT.
 30. Tap Follow-Me -> RavenOS reopens; drag it -> position persists.
 31. Turn screen off -> Office receipt routes NIGHT/screen:off. Unlock -> USER_PRESENT/user:present signal; do not infer HOME entry from unlock alone.
 32. Plug power in/out -> POWER receipts include local battery percentage.
 33. Raven Search: office trace -> bounded local routing history contains owner/signal/haunt/context receipts.
 34. Raven Search: office integrity -> same proof ledger is available through deterministic Raven Search, including CONSUMED receipts from widget/wallpaper when those proof surfaces are active.
 35. Raven Search: clear office trace -> trace clears; new activity starts a fresh history.
 36. Raven Search: office sleep -> Office Bar and Follow-Me must report INACTIVE on the integrity ledger; ordinary signals do not revive them. `office wake` restores presence.
 37. While Office wallpaper is hidden behind another app, leave it for a minute; return Home and confirm it resumes current Office state rather than continuously burning visible animation work off-screen.
 38. Reboot once awake and once asleep: awake restores after BOOT_COMPLETED; explicit sleep survives reboot.

Whole-phone Goblin Vision checks:
 39. Native Home -> R Menu -> 👁 Whole-phone senses. Status should show RavenOS readiness plus NOTIFICATION SENSE, MEDIA SESSION, Galaxy/Android readiness, and EYE state.
 40. Notification Sense defaults to SOURCE. Post notifications from several apps; Office reactions may use package/category/importance/conversation/alerting/burst metadata but must not quote title/body. Switch to SEMANTIC LOCAL and verify a title may appear locally; switch back to SOURCE and confirm title/body disappear from new reactions.
 41. With notification access granted, play Suno/Spotify/YouTube Music. Whole-phone panel -> REFRESH MEDIA STATE should identify active playback state and track metadata when the app exposes a MediaSession. Pause/resume/change tracks and confirm MEDIA_SESSION reactions evolve without microphone capture.
 42. Tap 👁 ARM GOBLIN EYE. Android must show its own screen-capture consent UI. Before owner approval, EYE remains OFF and no visual markers may be claimed.
 43. Approve the capture. A second persistent notification should say "Goblin Eye armed" and Whole-phone Senses should show EYE=ON. The service must state raw frames are not persisted.
 44. With Goblin Eye armed, move Chrome/Suno/Home/Settings through visibly different screens. Office Feed should gain SCREEN_VISUAL reactions containing LOCAL_VISION proof and coarse motion/delta/luma evidence. They must not claim OCR text or identify pixel semantics that the deterministic analyzer did not derive.
 45. Leave one app visually stable for several seconds. Goblin Eye should become quiet rather than generating commentary every sample. Then perform a large screen transition and confirm the next earned reaction resumes.
 46. Enable Appear-on-top + Follow-Me in HAUNTED/FERAL. Goblin Vision text overlay and eligible Watchlet art should follow over ordinary apps while Android SystemUI/notification shade remains represented by the Office notification rather than a fake over-SystemUI overlay.
 47. Trigger a real notification burst from one source. Office Feed should reflect burst count / alerting / interruption-filter metadata instead of producing identical source-only rows. Remove/dismiss notifications and verify NOTIFICATION_REMOVED can produce payoff/closure rather than another POSTED line.
 48. On Galaxy devices, Whole-phone Senses -> GALAXY / BACKGROUND SURVIVAL should identify the model and whether battery optimization exemption is confirmed. Manually add RavenOS Launcher to Samsung's Never sleeping apps list when persistent haunting is desired.
 49. Tap STOP GOBLIN EYE (panel or persistent notification). EYE must return OFF, the Goblin Eye foreground notification disappears, and no new SCREEN_VISUAL markers are produced after the capture session ends.
 50. Restart Goblin Eye later. Android must ask for capture consent again; RavenOS must not silently reuse the previous MediaProjection grant.

Companion acceptance (record observed PASS/FAIL/HOLD separately; do not grant access solely for this checklist):
 51. Open Kyu local chat; verify ordinary deterministic replies and a visible transcript of at most two completed exchanges.
 52. If media sharing is already authorized, alternate current-media and synthetic-reference replies. Turn off media sharing; unrelated reference transcript entries must survive. Clear the reference pack; unrelated media entries must survive when present.
 53. In Kyu, Paimon or Nyx, preview and confirm synthetic selected text; inspect a literal query, then leave focus. On return, selected text and result must be cleared. No link execution or provider forwarding is expected.
 54. In Kyu chat, request quiet company; verify the quiet lease status, absence of optional ambient speech and availability of direct replies. Leave focus and verify lease release.
 55. When Kyu has an eligible actually posted app joke, request retirement; confirm the specific target. Unrelated silent/member posts must not destroy the eligible target within its existing window; factual reports remain. Expiry, focus-loss release and no eligible target must remain distinct.
 56. If a trusted loopback model is already configured, alternate ordinary, local-only and ordinary questions; record whether useful ordinary context survives. UI observation alone cannot prove provider-request privacy. Close chat and verify no prior transcript appears on reopen.
 57. If a trusted loopback model is already configured, leave focus during an outstanding reply and return; record whether an obsolete reply appears or the unsent draft is lost. Current focus-loss cancellation proposal is not adopted; this is an open negative-control observation, not an expected PASS.
EOF

echo
echo "DEVICE_CANARY_SOURCE_COMPLETE=true"
echo "RUNTIME_RESULT=REQUIRES_HUMAN_OBSERVATION_FOR_ERGONOMICS_QUICK_DECK_HOME_WIDGET_WALLPAPER_OVERLAY_INTEGRITY_CADENCE_SCREEN_POWER_TRACE_REBOOT_NOTIFICATION_RANKING_MEDIA_SESSION_GOBLIN_EYE_AND_GALAXY_SURVIVAL_EDGES"
