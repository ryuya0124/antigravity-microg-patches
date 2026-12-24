# Antigravity microG patches

[日本語](#日本語) · [English](#english)

[![Morphe Managerに追加 / Add to Morphe Manager](docs/assets/add-to-morphe-manager.svg)](https://morphe.software/add-source?github=ryuya0124/antigravity-microg-patches)

## 日本語

Android 版 Antigravity を **通常配布版の microG RE** で使うための Morphe パッチです。安定版 **v0.2.1** は端末ごとに異なる APK に対応し、Android 端末だけでパッチを適用できます。

### 主な特徴

- microG RE の専用フォークは不要です。Android の arm64 実機で、Google アカウントでのログインとチャットの送受信を確認しました。アプリを開き直してもログイン状態は維持されます。
- 起動からメイン画面の表示までの時間は、実測で約 6〜7 秒から **1 秒未満** に短縮されました。Android のアプリ最適化後は約 0.4 秒です。
- **Antigravity (Morphe)** は別アプリとしてインストールされるため、元の Antigravity と共存できます。

### 対応環境

- Android 14 以降、通常配布版の microG RE（7.6.2 / 7.6.3-dev.6 など）
- Morphe Manager で選べるのは Antigravity **`2026.12.18.1048586977`** のみです。
- このバージョンなら、`arm64-v8a`（`1000000144`）や `x86_64`（`1000000145`）など、すべての ABI・バージョンコードで単体 APK と分割 APK の両方に対応します。
- Android 版 Morphe Manager 2.12.0 以降、または Morphe Desktop。Android 版 2.12.0 で端末上のパッチ適用と生成したアプリの起動を確認しました。

### Android での導入手順

アプリ本体は配布していません。対象バージョンの APK を未改変の状態でご用意ください。分割 APK の場合は、同じインストールで使われたファイル一式が必要です。

1. Android 端末に Morphe Manager と通常配布版の microG RE をインストールし、microG RE を有効にします。
2. 端末でこのページ上部の **Add to Morphe Manager** をタップして、パッチの配布元を登録します。
3. Morphe Manager で Antigravity `2026.12.18.1048586977` を選び、用意した APK を開きます。
4. **Antigravity microG support** が選択されていることを確認し、パッチを適用して、生成されたアプリをインストールします。
5. **Antigravity (Morphe)** を開き、初回の案内に従ってアカウントへのアクセスを許可します。
6. **Sign In** をタップし、microG RE で Google アカウントを選択または追加して、画面の案内に従います。

起動後の約 5 秒間はバックグラウンドで初期化が続きます。その間に最初の通信を行うと数秒待つことがありますが、初期化が終わると通信は自動で始まります。

### ダウンロード（v0.2.1）

[MPP をダウンロード](https://github.com/ryuya0124/antigravity-microg-patches/releases/download/v0.2.1/antigravity-microg-patches-0.2.1.mpp) · [リリースページ](https://github.com/ryuya0124/antigravity-microg-patches/releases/tag/v0.2.1) · [Morphe 用 JSON](https://github.com/ryuya0124/antigravity-microg-patches/releases/download/v0.2.1/patches-bundle.json)

手動で登録する場合は、MPP ファイルを読み込むか、**Morphe 用 JSON** のリンクをコピーして配布元に追加します。Morphe Desktop でも MPP を読み込んでパッチを適用できます。

[検証結果と起動時間](TESTING.md) · [ビルドと開発手順](DEVELOPMENT.md)

本プロジェクトは非公式で、Google とは関係ありません。

---

## English

This Morphe patch lets you run Antigravity on Android with **stock microG RE**. The **v0.2.1** stable release supports APK variants for different devices. You can apply the patch entirely on Android.

### Features

- No microG fork is required. On a physical arm64 Android device, we signed in with a Google account and sent and received chat messages. We stayed signed in after relaunching the app.
- The main screen appeared in **under a second**, down from about 6–7 seconds. After Android app optimization, it appeared in about 0.4 seconds.
- **Antigravity (Morphe)** installs alongside the original Antigravity app.

### Requirements

- Android 14 or later and stock microG RE (for example, 7.6.2 or 7.6.3-dev.6)
- Morphe Manager only lets you select Antigravity **`2026.12.18.1048586977`**.
- This version supports standalone and split APKs for any ABI and version code, including `arm64-v8a` (`1000000144`) and `x86_64` (`1000000145`).
- Morphe Manager 2.12.0 or later for Android, or Morphe Desktop. We applied the patch directly on Android with Morphe Manager 2.12.0 and successfully launched the resulting app.

### Setup on Android

We do not distribute the app. Supply your own unmodified standalone APK or a complete set of split APKs from a single installation of the supported version.

1. Install Morphe Manager and stock microG RE on your Android device, then enable microG RE.
2. On your device, tap **Add to Morphe Manager** at the top of this page to register the patch source.
3. In Morphe Manager, select Antigravity `2026.12.18.1048586977` and open your APK.
4. Make sure **Antigravity microG support** is selected, apply the patch, and install the resulting app.
5. Open **Antigravity (Morphe)** and follow the first-launch prompts to grant account access.
6. Tap **Sign In**, select or add a Google account in microG RE, and follow the prompts.

Initialization continues in the background for about 5 seconds after launch. The first network request during that time may wait a few seconds and then proceed automatically.

### Downloads (v0.2.1)

[Download MPP](https://github.com/ryuya0124/antigravity-microg-patches/releases/download/v0.2.1/antigravity-microg-patches-0.2.1.mpp) · [Release page](https://github.com/ryuya0124/antigravity-microg-patches/releases/tag/v0.2.1) · [Morphe JSON](https://github.com/ryuya0124/antigravity-microg-patches/releases/download/v0.2.1/patches-bundle.json)

For manual setup, import the MPP file or copy the **Morphe JSON** link and add it as a patch source. You can also import the MPP file in Morphe Desktop and apply the patch there.

[Test results and startup times](TESTING.md) · [Build and development guide](DEVELOPMENT.md)

This is an unofficial project with no affiliation to Google.
