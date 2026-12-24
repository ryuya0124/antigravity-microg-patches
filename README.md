# Antigravity microG patches

[日本語](#日本語) · [English](#english)

## 日本語

> **解析中のため、まだ通常利用できません。** 検証環境では microG への Google ログインに成功しましたが、Antigravity へのログインは完了せず、メッセージも送信できません。

Android 版 Antigravity を microG 環境で動かすための実験的な Morphe パッチです。v0.1.0-dev.2 では、Android 標準の画面で登録済みの microG アカウントを選択できます。

対象は Android 14 以降の arm64 端末と Antigravity **2026.12.18.1048586977**（1000000144）です。検証には microG RE 7.6.2 を使用しました。

### Gemini で使えて、Antigravity でログインできないのはなぜ？

[Gemini 用パッチ](https://github.com/ryuya0124/gemini-microg-patches)では、Gemini ランチャーからパッチ済みの Google アプリを開き、microG に登録したアカウントでチャットできることを確認しています。Gemini が Antigravity と同じ署名チェックを通過したかは未確認です。

Antigravity の現行プレビューが変更するのはアカウント選択画面への導線です。Gemini 用の Google アプリで行っている GMS 接続先の書き換えは、このプレビューには入っていません。確認できたのは **アカウントの選択まで** です。別途、公式の Antigravity と検証用の microG を Android 14 エミュレーターで試しました。microG 側に公式アプリの署名情報を追加しても、Antigravity 側が Google Play 開発者サービスの署名を受け入れず、アカウントの読み込みで止まりました（`SERVICE_INVALID`）。

この検証用 microG は配布中の MPP に含まれていません。現時点では、microG でログインを完了できる別の手順も確認できていません。

### ダウンロードと Morphe での導入手順

[MPP をダウンロード](https://github.com/ryuya0124/antigravity-microg-patches/releases/download/v0.1.0-dev.2/antigravity-microg-patches-0.1.0-dev.2.mpp) · [プレリリース](https://github.com/ryuya0124/antigravity-microg-patches/releases/tag/v0.1.0-dev.2) · [Morphe 用 JSON](https://github.com/ryuya0124/antigravity-microg-patches/releases/download/v0.1.0-dev.2/patches-bundle.json)

アプリ本体は配布していません。対象バージョンの元の APK をご用意ください。Android 版 Morphe Manager での適用は未確認です。

1. Android 14 以降の arm64 端末に microG RE をインストールします。
2. ダウンロードした MPP ファイルを Morphe に読み込みます。
3. 対象バージョンの Antigravity を選び、標準で選択されている **Antigravity microG support** を確認します。
4. パッチを適用して端末へインストールします。元の Antigravity アプリを削除する必要はありません。
5. **Antigravity (Morphe)** を開いて **Sign In** をタップします。アカウントがない場合は microG の追加画面が開きます。

### 関連情報

検証結果や未解決の課題は [TESTING.md](TESTING.md)、技術的な詳細は [DEVELOPMENT.md](DEVELOPMENT.md) をご覧ください。本プロジェクトは非公式の独立した取り組みであり、Google とは関係ありません。

---

## English

> **Still under investigation. This preview is not ready for everyday use.** We signed in to Google through microG, but could not complete Antigravity sign-in or send messages.

This experimental Morphe patch explores running Antigravity on Android with microG. In v0.1.0-dev.2 you can choose an existing microG account through Android’s system account picker.

The preview targets Android 14+ arm64 devices and Antigravity **2026.12.18.1048586977** (1000000144). We used microG RE 7.6.2 for testing.

### Why does sign-in work with Gemini but fail with Antigravity?

With the [Gemini patches](https://github.com/ryuya0124/gemini-microg-patches), the Gemini launcher opens the patched Google app. We verified that we could chat using a Google account registered with microG. We haven’t established whether Gemini performs the same signature check as Antigravity.

The current Antigravity preview changes the path to the account picker. It does not include the GMS destination changes made to the Google app for Gemini. We have verified **account selection** only. In a separate Android 14 emulator test, we used the official Antigravity app and a local build of microG. Even with Antigravity’s signing certificate listed in microG, Antigravity rejected the signature of the Google Play services package and stopped while loading accounts (`SERVICE_INVALID`).

The MPP does not include this local microG build. We haven’t verified another way to complete native sign-in with microG.

### Downloads and Morphe setup

[Download MPP](https://github.com/ryuya0124/antigravity-microg-patches/releases/download/v0.1.0-dev.2/antigravity-microg-patches-0.1.0-dev.2.mpp) · [Pre-release](https://github.com/ryuya0124/antigravity-microg-patches/releases/tag/v0.1.0-dev.2) · [Morphe JSON](https://github.com/ryuya0124/antigravity-microg-patches/releases/download/v0.1.0-dev.2/patches-bundle.json)

Supply your own original Antigravity APK. We do not distribute the app. Patching with Morphe Manager on Android is unverified.

1. Install microG RE on an Android 14+ arm64 device.
2. Open Morphe and load the downloaded MPP file.
3. Choose your own unmodified Antigravity input file for the target version above and select the default **Antigravity microG support** patch.
4. Apply the patch and install the output app without removing the original Antigravity app.
5. Open **Antigravity (Morphe)** and tap **Sign In**. If no account exists, microG opens its Add Account screen.

### Technical details

Read [TESTING.md](TESTING.md) for current test notes and open issues, and [DEVELOPMENT.md](DEVELOPMENT.md) for technical details. This independent project is not affiliated with Google.
