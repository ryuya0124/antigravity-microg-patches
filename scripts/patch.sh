#!/usr/bin/env bash
# Validate a local Play installation extracted as one directory of APKs.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Set ANDROID_HOME}"
bt="$ANDROID_HOME/build-tools/36.0.0"
expected=618fbe3ba053b7bc58d8b0e9899af7074af6f8a4005b4980d91d8ea842813215
test -f local/apk/base.apk
test -f local/apk/split_config.arm64_v8a.apk
for part in local/apk/*.apk; do
  cert=$("$bt/apksigner" verify --print-certs "$part" | awk '/^Signer #.*certificate SHA-256 digest:/ {print $NF}')
  [[ "$cert" == "$expected" ]] || { echo "Unexpected signer for $part" >&2; exit 1; }
  info=$("$bt/aapt2" dump badging "$part" | sed -n '1p')
  if [[ "$part" == local/apk/base.apk ]]; then
    [[ "$info" == *"versionName='2026.12.18.1048586977'"* ]] || exit 1
  fi
  [[ "$info" == "package: name='com.google.android.apps.antigravity' versionCode='1000000144'"* ]] ||
    { echo "Wrong package or version for $part" >&2; exit 1; }
done
bash scripts/build.sh
cli=tools/morphe-desktop.jar
java -cp "$cli" scripts/Merge.java local/apk build/merged.apk
java -jar "$cli" patch build/merged.apk -p build/antigravity.mpp --unsigned \
  -o build/unsigned.apk -r build/result.json
jq -e '(.failedPatches | length) == 0 and (.appliedPatches | length) == 1' build/result.json >/dev/null
"$bt/aapt2" dump badging build/unsigned.apk | grep "^package: name='com.google.android.apps.antigravity.morphe' "
