#!/usr/bin/env bash
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$HERE/.." && pwd)"
UPSTREAM="$ROOT/faeryware/house/iappyxOS-Launcher"

# This is the owner delivery build, not the public artwork-free compile canary.
: "${RAVENOS_ORB_PACK:?Owner delivery requires the verified Kyu orb build input}"
test -f "$RAVENOS_ORB_PACK"
python3 "$HERE/stage-faeryware-orb.py" "$RAVENOS_ORB_PACK" --reactive --root "$UPSTREAM/src/launcher/app/src/main/assets/ravenos/faeryware" --check

ASSET_ROOT="$UPSTREAM/src/launcher/app/src/main/assets/ravenos/faeryware"
if [[ -n "${RAVENOS_CHIBI_PACK:-}" ]]; then
  python3 "$HERE/stage-faeryware-orb.py" "$RAVENOS_CHIBI_PACK" --chibi --root "$ASSET_ROOT" --check
else
  if [[ -e "$ASSET_ROOT/chibi-hover.png" || -L "$ASSET_ROOT/chibi-hover.png" ]]; then
    printf '%s\n' 'Refusing unstated private Chibi artwork in donor checkout.' >&2
    exit 1
  fi
fi

printf 'RavenOS Launcher: initialize pinned iappyx chassis\n'
git -C "$ROOT" submodule update --init --recursive faeryware/house/iappyxOS-Launcher

printf 'RavenOS Launcher: apply Faeryware HOUSE + RavenOS overlays\n'
python3 "$HERE/apply-ravenos-overlay.py"

printf 'RavenOS Launcher: apply ergonomics + haunted ecology\n'
python3 "$HERE/patch-ravenos-ergonomics.py" "$UPSTREAM"

if [[ "${RAVENOS_KYU_SIDE_BY_SIDE:-0}" == 1 ]]; then
  python3 "$HERE/kyu-test-variant.py" "$UPSTREAM"
fi

# Private inputs stay in an owner-controlled donor checkout, never in public CI.
python3 "$HERE/stage-faeryware-orb.py" "$RAVENOS_ORB_PACK" \
  --root "$UPSTREAM/src/launcher/app/src/main/assets/ravenos/faeryware"

if [[ -n "${RAVENOS_CHIBI_PACK:-}" ]]; then
  python3 "$HERE/stage-faeryware-orb.py" "$RAVENOS_CHIBI_PACK" --chibi --root "$ASSET_ROOT"
elif [[ -e "$ASSET_ROOT/chibi-hover.png" || -L "$ASSET_ROOT/chibi-hover.png" ]]; then
  printf '%s\n' 'Refusing unstated private Chibi artwork after overlay application.' >&2
  exit 1
fi

printf 'RavenOS Launcher: build Android debug APK\n'
(
  cd "$UPSTREAM/src/launcher"
  chmod +x ./gradlew
  ./gradlew :app:assembleDebug --stacktrace
)

APK="$UPSTREAM/src/launcher/app/build/outputs/apk/debug/app-debug.apk"
test -s "$APK"
python3 "$HERE/stage-faeryware-orb.py" "$RAVENOS_ORB_PACK" --reactive --verify-apk "$APK"
if [[ -n "${RAVENOS_CHIBI_PACK:-}" ]]; then
  python3 "$HERE/stage-faeryware-orb.py" "$RAVENOS_CHIBI_PACK" --chibi --verify-apk "$APK"
else
  python3 - "$APK" <<'PY'
import sys
from zipfile import ZipFile
with ZipFile(sys.argv[1]) as apk:
    if any(p.startswith("assets/ravenos/faeryware/chibi-") for p in apk.namelist()):
        raise SystemExit("Unexpected private Chibi asset in orb-only APK")
PY
fi
cp "$APK" "$ROOT/RavenOS-Launcher-debug.apk"
printf 'RavenOS Launcher APK: %s\n' "$ROOT/RavenOS-Launcher-debug.apk"
