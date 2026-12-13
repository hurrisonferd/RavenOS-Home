#!/usr/bin/env bash
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$HERE/.." && pwd)"
UPSTREAM="$ROOT/faeryware/house/iappyxOS-Launcher"

printf 'RavenOS Launcher: initialize pinned iappyx chassis\n'
git -C "$ROOT" submodule update --init --recursive faeryware/house/iappyxOS-Launcher

printf 'RavenOS Launcher: apply Faeryware HOUSE + RavenOS overlays\n'
python3 "$HERE/apply-ravenos-overlay.py"

printf 'RavenOS Launcher: apply ergonomics + haunted ecology\n'
python3 "$HERE/patch-ravenos-ergonomics.py" "$UPSTREAM"

# Private inputs stay in an owner-controlled donor checkout, never in public CI.
if [[ -n "${RAVENOS_ORB_PACK:-}" ]]; then
  python3 "$HERE/stage-faeryware-orb.py" "$RAVENOS_ORB_PACK" \
    --root "$UPSTREAM/src/launcher/app/src/main/assets/ravenos/faeryware"
fi

printf 'RavenOS Launcher: build Android debug APK\n'
(
  cd "$UPSTREAM/src/launcher"
  chmod +x ./gradlew
  ./gradlew :app:assembleDebug --stacktrace
)

APK="$UPSTREAM/src/launcher/app/build/outputs/apk/debug/app-debug.apk"
test -s "$APK"
cp "$APK" "$ROOT/RavenOS-Launcher-debug.apk"
printf 'RavenOS Launcher APK: %s\n' "$ROOT/RavenOS-Launcher-debug.apk"
