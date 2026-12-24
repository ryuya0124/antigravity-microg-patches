#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Set ANDROID_HOME to an Android SDK with platform 36}"
mkdir -p tools build
while IFS=$'\t' read -r file url sha; do
  if [[ ! -f tools/$file ]]; then
    curl -fsSL --retry 2 "$url" -o "tools/$file"
  fi
  echo "$sha  tools/$file" | shasum -a 256 -c -
done < <(jq -r '.[] | [.file,.url,.sha256] | @tsv' tools.lock.json)
[[ -x tools/kotlinc/bin/kotlinc ]] || unzip -qo tools/kotlin-compiler.zip -d tools
stage=$(mktemp -d build/tmp.XXXXXXXX)
trap 'rm -rf "$stage"' EXIT
api=tools/morphe-desktop-api.jar
sdk="$ANDROID_HOME/platforms/android-36/android.jar"
mkdir -p "$stage/runtime" "$stage/dex" "$stage/tree/extensions"
javac --release 8 -Xlint:-options -cp "$sdk" -d "$stage/runtime" extension/*.java
java -cp tools/r8.jar com.android.tools.r8.D8 --min-api 34 --lib "$sdk" \
  --output "$stage/dex" "$stage/runtime/app/antigravitypatch/"*.class
cp "$stage/dex/classes.dex" "$stage/tree/extensions/accounts.bin"
cp config/hook-discovery.tsv "$stage/tree/extensions/"
tools/kotlinc/bin/kotlinc src -cp "$api" -d "$stage/classes.jar"
mkdir -p "$stage/tree/META-INF/morphe"
unzip -q "$stage/classes.jar" -d "$stage/tree"
java -cp "$api" scripts/BuildPatchIndex.java "$stage/classes.jar" "$stage/tree/META-INF/morphe/patch-classes"
java -cp tools/r8.jar com.android.tools.r8.D8 --release --min-api 26 \
  --lib "$ANDROID_HOME/platforms/android-36/android.jar" --classpath "$api" --output "$stage/tree" "$stage/classes.jar"
cat > "$stage/manifest" <<'MANIFEST'
Manifest-Version: 1.0
Name: Antigravity microG patches
Version: 0.2.0
Author: ryuya0124
Source: https://github.com/ryuya0124/antigravity-microg-patches
Patcher-Version: 2.5.0

MANIFEST
cp LICENSE "$stage/tree/META-INF/"
jar cfm build/antigravity.mpp "$stage/manifest" -C "$stage/tree" .
java -jar tools/morphe-desktop.jar list-patches -pvx --patches build/antigravity.mpp --out build/list.txt
