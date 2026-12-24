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

# ローカル署名前の APK だけを対象に、直下の DEX を非圧縮にして再配置する。
if command -v zip >/dev/null; then
  apk="$PWD/build/unsigned.apk"
  stage=$(mktemp -d build/dex.XXXXXXXX)
  trap 'rm -r -- "$stage"' EXIT
  (
    cd "$stage"
    unzip -Z1 "$apk" | grep -E '^classes[0-9]*\.dex$' | while IFS= read -r name; do
      unzip -q "$apk" "$name"
    done
    zip -q -0 -X "$apk" classes*.dex --out stored.apk
  )
  "$bt/zipalign" -p 4 "$stage/stored.apk" "$stage/aligned.apk"
  "$bt/zipalign" -c -p 4 "$stage/aligned.apk"
  mv "$stage/aligned.apk" "$apk"
else
  echo 'zip がないため DEX の非圧縮化を省略しました。' >&2
fi
"$bt/aapt2" dump badging build/unsigned.apk | grep "^package: name='com.google.android.apps.antigravity.morphe' "
