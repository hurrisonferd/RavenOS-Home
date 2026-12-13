#!/usr/bin/env bash
# Run only on an owner-controlled device, never in CI or a disposable cloud sandbox.
set -euo pipefail
umask 077
[[ $# == 3 || $# == 4 ]] || { echo 'Usage: enroll-signing-key.sh create|existing KEYSTORE PUBLIC_PIN_FILE [ALIAS]' >&2; exit 2; }
mode=$1; key=$2; pin=$3; alias_name=${4:-ravenos-launcher}
[[ "$alias_name" =~ ^[A-Za-z0-9_.-]{1,64}$ ]] || exit 2
[[ "$mode" == create || "$mode" == existing ]] || exit 2
[[ ! -e "$pin" && ! -L "$pin" && ! -L "$key" ]] || { echo 'HOLD: pin exists or symlink'; exit 2; }
for tool in keytool sha256sum; do command -v "$tool" >/dev/null || { echo "HOLD: missing $tool"; exit 2; }; done
if [[ "$mode" == create ]]; then
  [[ ! -e "$key" ]] || { echo 'HOLD: keystore already exists; never replace it'; exit 2; }
  [[ -t 0 && -t 1 ]] || { echo 'HOLD: interactive owner terminal required'; exit 2; }
  read -r -p 'New key cannot update old installations without the old signing key. Type NEW KEY to continue: ' approval
  [[ "$approval" == 'NEW KEY' ]] || exit 2
  # keytool prompts for password locally. No password arguments or logs.
  keytool -genkeypair -storetype PKCS12 -keystore "$key" -alias "$alias_name" -keyalg RSA -keysize 3072 -sigalg SHA256withRSA -validity 10000 -dname 'CN=RavenOS Launcher'
else
  [[ -f "$key" ]] || { echo 'HOLD: existing key missing'; exit 2; }
fi
chmod 600 "$key"
# A trusted local password is required to inspect the private-key entry and export its public certificate.
report=$(LC_ALL=C keytool -list -v -keystore "$key" -alias "$alias_name")
grep -Fq 'Entry type: PrivateKeyEntry' <<< "$report" || { echo 'HOLD: private key entry missing'; exit 2; }
tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT
keytool -exportcert -keystore "$key" -alias "$alias_name" -file "$tmp/cert.der"
fingerprint=$(sha256sum "$tmp/cert.der" | cut -d' ' -f1)
[[ "$fingerprint" =~ ^[0-9a-f]{64}$ ]] || exit 2
(set -o noclobber; printf '%s\n' "$fingerprint" > "$pin")
printf 'Public certificate SHA-256: %s\n' "$fingerprint"
echo 'Keep the encrypted keystore and password under owner custody. Verify two offline backups before release.'
echo 'PIN_CREATED_ONLY: not evidence of old-key compatibility, backup restoration, or device acceptance.'
