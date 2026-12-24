#!/usr/bin/env bash
# Test the locally built debug provider on a disposable emulator, never a phone.
set -euo pipefail
serial=${1:-}
apk=${2:-}
[[ "$serial" =~ ^emulator-[0-9]+$ && -f "$apk" ]] || {
    echo 'Usage: scripts/test-native-binding.sh emulator-PORT path/to/local-debug-core.apk' >&2
    exit 2
}
device() { adb -s "$serial" "$@" </dev/null; }
[[ $(device shell getprop ro.kernel.qemu) == 1 && $(device shell getprop sys.boot_completed) == 1 ]] || exit 2
[[ $(device shell dumpsys account | awk '/^ *Accounts: [0-9]+/{print $2}') == 0 ]] || exit 2
device shell dumpsys package com.google.android.gms | grep 'flags=\[.*DEBUGGABLE' >/dev/null || exit 2
installed=$(device shell pm path com.google.android.gms | sed 's/^package://' | tr -d '\r')
[[ "$installed" =~ ^/data/app/[^[:space:]]+/base\.apk$ ]] || exit 2
[[ $(device shell sha256sum "$installed" | awk '{print $1}') == "$(shasum -a 256 "$apk" | awk '{print $1}')" ]] || exit 2
id=net.ryuya_dev.agbindcheck
[[ -z $(device shell pm list packages "$id") ]] || exit 2
src="$(cd "$(dirname "$0")/../tests/native-binding" && pwd)"
sdk=${ANDROID_HOME:?Set ANDROID_HOME}
bt="$sdk/build-tools/${BUILD_TOOLS_VERSION:-37.0.0}"
jar="$sdk/platforms/android-34/android.jar"
out=$(mktemp -d)
added=0
cleanup() {
    if [[ "$added" = 1 ]]; then device uninstall "$id" >/dev/null || echo 'Test package cleanup failed' >&2; fi
    [[ -n "$out" && "$out" != / ]] && rm -rf -- "$out"
}
trap cleanup EXIT
mkdir "$out/classes"
javac --release 11 -cp "$jar" -d "$out/classes" "$src/BindingTest.java"
"$bt/d8" --min-api 34 --lib "$jar" --output "$out" "$out"/classes/net/ryuya_dev/agbindcheck/*.class
"$bt/aapt2" link -I "$jar" --manifest "$src/AndroidManifest.xml" -o "$out/check.apk"
(cd "$out" && zip -q check.apk classes.dex)
"$bt/zipalign" -f 4 "$out/check.apk" "$out/aligned.apk"
# Disposable test-app key, deliberately separate from the fork signing key.
keytool -genkeypair -keyalg RSA -keysize 2048 -validity 1 -alias test -keystore "$out/check.p12" \
    -storepass disposable -dname "CN=Local Instrumentation" >/dev/null 2>&1
"$bt/apksigner" sign --ks "$out/check.p12" --ks-pass pass:disposable --out "$out/test.apk" "$out/aligned.apk"
device install -t --no-streaming "$out/test.apk" >/dev/null
added=1
result=$(device shell am instrument -w "$id/.BindingTest" | tr -d '\r')
printf '%s\n' "$result"
grep -qx 'INSTRUMENTATION_CODE: -1' <<< "$result"
grep -qx 'INSTRUMENTATION_RESULT: unbound=true' <<< "$result"
