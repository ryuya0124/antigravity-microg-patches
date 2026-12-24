# Antigravity microG patches

[Gemini microG patches #18](https://github.com/ryuya0124/gemini-microg-patches/issues/18) から分けた Android 向けの実験です。

**確認できたのは Google のログイン画面までです。** Android 14 の検証環境で、アカウントが未登録のときに出る「Couldn't load Google Accounts」を解消しました。アカウントを追加した後の選択、ログイン完了、メッセージ送信は未確認です。安定版はまだありません。

This experimental Morphe patch lets the Android app open the microG RE sign-in flow when no microG account is visible. The original app can stay installed. Account selection after sign-in, completed authentication and sending a message are still unverified. There is no stable release yet.

## プレリリース / Pre-release

[MPP をダウンロード / Download MPP](https://github.com/ryuya0124/antigravity-microg-patches/releases/download/v0.1.0-dev.1/antigravity-microg-patches-0.1.0-dev.1.mpp) · [Morphe JSON](https://github.com/ryuya0124/antigravity-microg-patches/releases/download/v0.1.0-dev.1/patches-bundle.json)

Android 14 以降の arm64 端末で、microG RE をインストールしてから、Morphe に MPP を読み込んでください。下記のバージョンを選び、標準の **Antigravity microG support** を適用します。分割 APK を使う場合は、下記の手順で手元のファイルを結合してパッチを適用できます。

On Android 14+ arm64, install microG RE, import the MPP into Morphe and apply **Antigravity microG support** to the version below. The local build instructions also cover merging and patching a split APK set.

| Tested input | Version |
| --- | --- |
| Antigravity for Android | 2026.12.18.1048586977 (1000000144), arm64-v8a |
| Emulator | Android 14 (API 34), AOSP |
| microG RE | 7.6.2 |
| Morphe Desktop | 2.8.0 |

## Local build

Use a disposable Android test environment. Install JDK 21, Bash, jq, curl, unzip, shasum and Android SDK platform 36 with build-tools 36.0.0. Set ANDROID_HOME to the SDK path. Run from the project root.

- Build the experimental bundle with `scripts/build.sh`. The output is `build/antigravity.mpp`.
- To reproduce the local test, put the unmodified APKs from your installation in `local/apk/`. Include base.apk, split_config.arm64_v8a.apk and the matching language and density splits. Run `scripts/patch.sh` to check the signer and version, merge the split set, build and patch it. The output is `build/unsigned.apk`.
- Align and sign locally with your own test key. The clone uses `com.google.android.apps.antigravity.morphe`. Do not upload the APKs, account information or keys.

See [test notes and open work](TESTING.md). This independent project is not affiliated with Google. The MIT license covers the patch sources. The manifest utilities and patch index builder come from [Gemini microG patches](https://github.com/ryuya0124/gemini-microg-patches). Third-party tools and Android apps retain their own licenses.
