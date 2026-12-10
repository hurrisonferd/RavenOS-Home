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
