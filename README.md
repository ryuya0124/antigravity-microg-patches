# Antigravity microG patches

[日本語](#日本語) · [English](#english)

## 日本語

Android 版 Antigravity を **通常配布版の microG RE** で使うための Morphe パッチです。安定版 **v0.1.0** では起動時にロゴが消えるまでの待ち時間を短縮しました。元のアプリも引き続き使えます。

### 主な特徴

- 通常配布版の microG RE をそのまま使えます。専用のフォークは不要です。
- Android arm64 実機で、Google アカウントの選択、OAuth2 認可、ログイン状態の維持、チャットの送信と応答の受信を確認しました。
- 起動からメイン画面が表示されるまでの時間は、実測で約 6〜7 秒から **1 秒未満** に短縮されました。Android のアプリ最適化後は約 0.4 秒です。
- **Antigravity (Morphe)** は別パッケージ（`com.google.android.apps.antigravity.morphe`）としてインストールされ、元のアプリと共存できます。

### 対応環境

- Android 14 以降の arm64 端末
- Antigravity `2026.12.18.1048586977`（バージョンコード `1000000144`）
- 通常配布版の microG RE（7.6.2 / 7.6.3-dev.6 など）

### ダウンロード（v0.1.0）

[MPP をダウンロード](https://github.com/ryuya0124/antigravity-microg-patches/releases/download/v0.1.0/antigravity-microg-patches-0.1.0.mpp) · [リリースページ](https://github.com/ryuya0124/antigravity-microg-patches/releases/tag/v0.1.0) · [Morphe 用 JSON](https://github.com/ryuya0124/antigravity-microg-patches/releases/download/v0.1.0/patches-bundle.json)

アプリ本体は配布していません。上記バージョンの Antigravity APK を未改変の状態でご用意ください。

### Morphe での導入手順

1. 端末に通常配布版の microG RE をインストールし、有効にします。
2. ダウンロードした MPP ファイルを Morphe に読み込みます。JSON を使う場合は、上の **Morphe 用 JSON** のリンクをコピーし、パッチの配布元として登録します。
3. Morphe で対象の Antigravity APK を開き、**Antigravity microG support** が選択されていることを確認します。
4. パッチを適用し、作成されたアプリを端末にインストールします。元のアプリは削除する必要がありません。
5. **Antigravity (Morphe)** を起動し、初回の案内に従ってアカウントへのアクセスを許可します。
6. **Sign In** をタップします。microG RE で Google アカウントを選択または追加し、画面の案内に従ってアクセスを許可します。

### 利用時の補足

- メイン画面はすぐに表示されますが、起動から約 5 秒間はバックグラウンドで初期化が続きます。その間に最初の通信を行うと、数秒待つことがあります。初期化が終わると通信は自動で始まります。
- Android 版 Morphe Manager での直接パッチ適用は未確認です。うまくいかない場合は Morphe Desktop をお使いください。

[実機での検証結果と起動時間](TESTING.md) · [ビルドと開発手順](DEVELOPMENT.md)

本プロジェクトは非公式で、Google とは関係ありません。

---

## English

This Morphe patch lets you run Antigravity on Android with **stock microG RE**. The **v0.1.0** stable release shortens the wait at the startup logo. You can keep using the original app alongside the patched version.

### Features

- Works with stock microG RE. No microG fork is required.
- Testing on a physical Android arm64 device confirmed Google account selection, OAuth2 authorization, persistent sign-in, and sending and receiving chat messages.
- The main screen appeared in **under a second**, down from about 6–7 seconds. After Android app optimization, it appeared in about 0.4 seconds.
- **Antigravity (Morphe)** installs as a separate package (`com.google.android.apps.antigravity.morphe`) alongside the original app.

### Requirements

- An arm64 device running Android 14 or later
- Antigravity `2026.12.18.1048586977` (version code `1000000144`)
- Stock microG RE (for example, 7.6.2 or 7.6.3-dev.6)

### Downloads (v0.1.0)

[Download MPP](https://github.com/ryuya0124/antigravity-microg-patches/releases/download/v0.1.0/antigravity-microg-patches-0.1.0.mpp) · [Release page](https://github.com/ryuya0124/antigravity-microg-patches/releases/tag/v0.1.0) · [Morphe JSON](https://github.com/ryuya0124/antigravity-microg-patches/releases/download/v0.1.0/patches-bundle.json)

We do not distribute the app. Supply your own unmodified Antigravity APK for the version listed above.

### Setup with Morphe

1. Install and enable stock microG RE on your device.
2. Load the downloaded MPP file in Morphe. Alternatively, copy the **Morphe JSON** link above and add it as a patch source.
3. Open the Antigravity APK in Morphe and make sure **Antigravity microG support** is selected.
4. Apply the patch and install the resulting app on your device. You can leave the original app installed.
5. Open **Antigravity (Morphe)** and follow the first-launch prompts to grant account access.
6. Tap **Sign In**. Select or add a Google account in microG RE and follow the prompts to authorize access.

### Usage notes

- The main screen opens while initialization continues in the background for about 5 seconds from launch. The first network request during that time may wait a few seconds and then proceed automatically.
- Direct patching with Morphe Manager on Android is unverified. If you have trouble applying the patch, use Morphe Desktop.

[Device tests and startup times](TESTING.md) · [Build and development guide](DEVELOPMENT.md)

This is an unofficial project with no affiliation to Google.
