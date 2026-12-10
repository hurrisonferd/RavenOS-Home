#!/usr/bin/env bash
# Local owner-controlled signing; never upload keystore or passwords.
set -euo pipefail
umask 077
if [[ $# != 6 ]]; then
  echo 'Usage: sign-pinned-apk.sh INPUT.apk INPUT_SHA256 KEYSTORE ALIAS EXPECTED_CERT_SHA256 OUTPUT.apk' >&2
  exit 2
fi
input=$1; expected_input=$2; key=$3; alias=$4; expected_cert=$5; output=$6
[[ -f "$input" && -f "$key" && ! -e "$output" && ! -L "$output" ]] || { echo 'HOLD: missing input/key or existing output' >&2; exit 2; }
[[ "$expected_input" =~ ^[0-9a-f]{64}$ && "$expected_cert" =~ ^[0-9a-f]{64}$ ]] || exit 2
[[ "$(sha256sum "$input" | cut -d' ' -f1)" == "$expected_input" ]] || { echo 'HOLD: input digest mismatch' >&2; exit 2; }
for tool in apksigner zipalign aapt; do command -v "$tool" >/dev/null || { echo "HOLD: missing $tool" >&2; exit 2; }; done
[[ "$(aapt dump badging "$input" | sed -n "s/^package: name='\([^']*\)'.*/\1/p")" == 'com.ravenos.launcher' ]] || { echo 'HOLD: wrong package' >&2; exit 2; }
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
zipalign -P 16 -f 4 "$input" "$tmp/aligned.apk"
# apksigner prompts on the local console. Passwords are not arguments or stored here.
apksigner sign --ks "$key" --ks-key-alias "$alias" --out "$tmp/signed.apk" "$tmp/aligned.apk"
report=$(apksigner verify --verbose --print-certs "$tmp/signed.apk")
actual=$(printf '%s\n' "$report" | sed -nE 's/^(V[0-9.]+ )?Signer( #[0-9]+)?:? certificate SHA-256 digest: ([0-9a-fA-F]{64})[[:space:]]*$/\3/p' | tr '[:upper:]' '[:lower:]' | sort -u)
[[ "$actual" == "$expected_cert" ]] || { echo 'HOLD: signer mismatch or missing evidence' >&2; exit 2; }
zipalign -c -P 16 4 "$tmp/signed.apk"
# Refuse races/overwrites; copy into new owner-controlled path.
(set -o noclobber; cat "$tmp/signed.apk" > "$output")
sha256sum "$output"
printf 'Certificate SHA-256: %s\nSIGNATURE_PASS_ONLY: device upgrade remains separate\n' "$actual"
