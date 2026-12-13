#!/usr/bin/env bash
set -euo pipefail
# Extract only the pure preflight helper, never run adb or install.
source <(sed -n '/^require_upgrade_identity() {$/,/^}$/p' "$(dirname "$0")/../device-canary.sh")
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT
AAPT="$WORK/aapt"
cat > "$AAPT" <<'SH'
#!/usr/bin/env bash
[[ "$1 $2" == 'dump badging' ]] || exit 1
cat "$3"
SH
chmod +x "$AAPT"
report() { printf "package: name='%s' versionCode='%s' versionName='test'\n" "$1" "$2"; }
report com.ravenos.launcher 10 > "$WORK/installed"
N=0
trial() {
  local expected=$1 pkg=$2 version=$3
  report "$pkg" "$version" > "$WORK/candidate"
  local actual=fail
  if require_upgrade_identity "$WORK/candidate" "$WORK/installed" >/dev/null 2>&1; then actual=pass; fi
  [[ "$expected" == "$actual" ]] || { echo "FAIL $pkg $version expected=$expected actual=$actual"; exit 1; }
  N=$((N+1))
}
trial pass com.ravenos.launcher 11
trial fail com.ravenos.launcher 10
trial fail com.ravenos.launcher 9
trial fail com.other.app 11
trial fail com.ravenos.launcher ''
trial fail com.ravenos.launcher 11x
trial pass com.ravenos.launcher 00011
trial fail com.ravenos.launcher 00010
trial fail com.ravenos.launcher 12345678901
printf 'UPGRADE_IDENTITY: %s/%s PASS\n' "$N" "$N"

# Full installed-only entrypoint: all device and signing commands are synthetic.
CANARY="$(dirname "$0")/../device-canary.sh"
mkdir "$WORK/bin"
export MOCK_LOG="$WORK/adb.log" MOCK_INSTALLED="$WORK/installed" MOCK_MODE=ok
export APKSIGNER="$WORK/bin/apksigner" AAPT
cat > "$WORK/bin/adb" <<'SH'
#!/usr/bin/env bash
set -eu
printf '%s\n' "$*" >> "$MOCK_LOG"
case "$*" in
  get-state) if [[ "$MOCK_MODE" == disconnected ]]; then exit 1; fi; echo device ;;
  get-serialno) echo synthetic-device ;;
  'shell pm path com.ravenos.launcher')
    echo package:/synthetic/base.apk
    if [[ "$MOCK_MODE" == split ]]; then echo package:/synthetic/split.apk; fi ;;
  'pull /synthetic/base.apk '*) cp "$MOCK_INSTALLED" "$3" ;;
  *) echo 'Unexpected adb action' >&2; exit 97 ;;
esac
SH
cat > "$APKSIGNER" <<'SH'
#!/usr/bin/env bash
set -eu
[[ "$1 $2 $3" == 'verify --verbose --print-certs' && -s "$4" ]] || exit 1
if [[ "$MOCK_MODE" != nocert ]]; then
  printf 'V2 Signer: certificate SHA-256 digest: %064d\n' 1
fi
SH
chmod +x "$WORK/bin/adb" "$APKSIGNER"
export PATH="$WORK/bin:$PATH"
N=0
installed_trial() {
  local expected=$1 mode=$2
  shift 2
  export MOCK_MODE="$mode"
  : > "$MOCK_LOG"
  local rc=0
  bash "$CANARY" "$@" >"$WORK/result" 2>&1 || rc=$?
  [[ "$rc" == "$expected" ]] || { cat "$WORK/result"; exit 1; }
  if grep -E '(^| )(install|uninstall|clear|push)( |$)' "$MOCK_LOG"; then echo 'FAIL: unexpected mock operation or receipt' >&2; exit 1; fi
  if [[ "$expected" == 0 ]]; then
    grep -Fq 'INSTALLED_ONLY: no install, signing, or launcher data mutation performed' "$WORK/result"
    grep -Fq 'installed APK SHA-256:' "$WORK/result"
    if grep -Fq 'candidate certificate' "$WORK/result"; then echo 'FAIL: unexpected mock operation or receipt' >&2; exit 1; fi
  else
    if grep -Fq 'INSTALLED_ONLY:' "$WORK/result"; then echo 'FAIL: unexpected mock operation or receipt' >&2; exit 1; fi
  fi
  N=$((N+1))
}
installed_trial 0 ok --installed-only
installed_trial 2 disconnected --installed-only
installed_trial 2 split --installed-only
installed_trial 2 nocert --installed-only
installed_trial 2 ok --installed-only --install
report com.other.app 10 > "$WORK/installed"
installed_trial 2 ok --installed-only
report com.ravenos.launcher 10 > "$WORK/installed"
printf 'INSTALLED_ONLY_FIXTURE: %s/%s PASS\n' "$N" "$N"
