# Antigravity microG patches

[日本語](#日本語) · [English](#english)

## 日本語

> **実験的なプレリリースです。** microG 本体をフォークせず未改変の microG RE で動かすための署名偽装・GMS 署名検証バイパス・GoogleAuth Aang ブリッジを v0.1.0-dev.3 で追加しました。アカウントなしのエミュレーターではエラー解消と microG ログイン遷移まで確認していますが、**実アカウントでのサインイン完了・メッセージ送受信は未確認**です。

Android 版 Antigravity を **未改変の microG RE**（フォーク不要）環境で動かすための実験的な Morphe パッチです。

対象は Android 14 以降の arm64 端末と Antigravity **2026.12.18.1048586977**（1000000144）です。検証には未改変の microG RE 7.6.2 / 7.6.3-dev.6 を使用しました。

### v0.1.0-dev.3 の変更点（microG フォーク不要化）

v0.1.0-dev.2 までは、microG RE 側の `GoogleAuthAangService` 不在・Antigravity 側の GMS 署名検証（`SERVICE_INVALID`）・署名偽装メタデータ未設定（`UNREGISTERED_ON_API_CONSOLE`）の 3 点により、アカウント選択より先へ進めませんでした。

v0.1.0-dev.3 では microG 本体を改変・フォークせず、Antigravity パッチ側だけで以下を実装しています。

- **署名・パッケージ偽装メタデータの追加**: [Gemini 用パッチ](https://github.com/ryuya0124/gemini-microg-patches) と同様に `SPOOFED_PACKAGE_NAME` / `SPOOFED_PACKAGE_SIGNATURE`（公式 APK の SHA-1）および `GET_ACCOUNTS` / `EXTENDED_ACCESS` 権限・Split 制約解除を追加。
- **GMS 署名・可用性検証のバイパス**: `GooglePlayServicesUtil` / `GoogleSignatureVerifier` のバイパスと GMS 文字列リダイレクトを拡充し、未改変 microG RE 環境での `SERVICE_INVALID` を解消。
- **GoogleAuth Aang ブリッジ**: アプリ内の Aang クライアント（`Lqcf;`）を、未改変 microG RE が標準で持つ `AccountContentProvider` と `IAuthManagerService`（`GetToken`）へ直接接続。
- **初回権限ガイドとアカウント選択連携**: 初回起動時に必要な権限の説明ダイアログを表示し、アカウント選択後は OneGoogle 本来のコールバックへ結果を引き渡します。

アカウントなしの Android 14 エミュレーター＋未改変 microG RE 7.6.3-dev.6 では、クラッシュなし・`SERVICE_INVALID` なし、`SpoofUtils` による公式署名偽装、初回権限ダイアログ、エラーなしの Welcome 画面表示、`Sign In` からの microG RE ログイン画面遷移まで確認済みです。実アカウントでの OAuth2 認可・ログイン完了・チャット応答は今後の検証対象です。

### ダウンロードと Morphe での導入手順

[MPP をダウンロード](https://github.com/ryuya0124/antigravity-microg-patches/releases/download/v0.1.0-dev.3/antigravity-microg-patches-0.1.0-dev.3.mpp) · [プレリリース](https://github.com/ryuya0124/antigravity-microg-patches/releases/tag/v0.1.0-dev.3) · [Morphe 用 JSON](https://github.com/ryuya0124/antigravity-microg-patches/releases/download/v0.1.0-dev.3/patches-bundle.json)

アプリ本体は配布していません。対象バージョンの元の APK をご用意ください。Android 版 Morphe Manager での適用は未確認です。

1. Android 14 以降の arm64 端末に通常配布版の microG RE をインストールします（microG のフォーク版は不要です）。
2. ダウンロードした MPP ファイルを Morphe に読み込みます。
3. 対象バージョンの Antigravity を選び、標準で選択されている **Antigravity microG support** を確認します。
4. パッチを適用して端末へインストールします。元の Antigravity アプリを削除する必要はありません。
5. **Antigravity (Morphe)** を開き、初回に表示されるアカウントアクセス権限の案内に従って権限を許可します。
6. アカウントが表示されない場合は **Sign In** をタップして microG RE でアカウントを選択・追加します。

### 関連情報

検証結果や未解決の課題は [TESTING.md](TESTING.md)、ビルド・DexKit 解析などの技術的な詳細は [DEVELOPMENT.md](DEVELOPMENT.md) をご覧ください。本プロジェクトは非公式の独立した取り組みであり、Google とは関係ありません。

---

## English

> **Experimental pre-release.** v0.1.0-dev.3 adds microG RE signature spoofing metadata, GMS signature/availability bypasses, and a GoogleAuth Aang bridge that works without forking microG. Account-free emulator testing verified error-free launch and transition to microG RE sign-in, while **completed sign-in and message exchange with a real account remain unverified**.

This experimental Morphe patch explores running Antigravity on Android with **stock microG RE** (no microG fork required).

The preview targets Android 14+ arm64 devices and Antigravity **2026.12.18.1048586977** (1000000144). We tested with stock microG RE 7.6.2 and 7.6.3-dev.6.

### What changed in v0.1.0-dev.3 (no microG fork required)

Through v0.1.0-dev.2, sign-in stopped after account selection due to three blockers: missing `GoogleAuthAangService` in stock microG RE, GMS signature validation inside Antigravity (`SERVICE_INVALID`), and missing microG RE spoofing metadata (`UNREGISTERED_ON_API_CONSOLE`).

v0.1.0-dev.3 addresses all three inside the Antigravity patch itself without modifying or forking microG:

- **Spoofing metadata & permissions**: Adds `SPOOFED_PACKAGE_NAME` / `SPOOFED_PACKAGE_SIGNATURE` (official APK SHA-1), `GET_ACCOUNTS` / `EXTENDED_ACCESS`, and split-APK restriction cleanup, matching the approach used in the [Gemini patches](https://github.com/ryuya0124/gemini-microg-patches).
- **GMS signature & availability bypass**: Bypasses `GooglePlayServicesUtil` / `GoogleSignatureVerifier` and expands GMS string redirects so stock microG RE no longer triggers `SERVICE_INVALID`.
- **GoogleAuth Aang bridge**: Hooks Antigravity's Aang client (`Lqcf;`) and bridges account listing, OAuth2 token requests (including consent `PendingIntent` recovery), and token clearing directly to stock microG RE's `AccountContentProvider` and `IAuthManagerService` (`GetToken`).
- **First-launch permission guide & picker wiring**: Explains and requests required microG account permissions on first launch, and forwards account picker results back to OneGoogle's original `AccountManagerCallback`.

On an account-free Android 14 emulator with stock microG RE 7.6.3-dev.6, cold launch, official signature spoofing in `SpoofUtils`, the first-launch permission prompt, an error-free welcome screen, and opening microG RE sign-in from **Sign In** all passed with zero crashes and zero `SERVICE_INVALID` errors. Live OAuth2 consent, completed app sign-in, and chat responses with a real account remain to be verified.

### Downloads and Morphe setup

[Download MPP](https://github.com/ryuya0124/antigravity-microg-patches/releases/download/v0.1.0-dev.3/antigravity-microg-patches-0.1.0-dev.3.mpp) · [Pre-release](https://github.com/ryuya0124/antigravity-microg-patches/releases/tag/v0.1.0-dev.3) · [Morphe JSON](https://github.com/ryuya0124/antigravity-microg-patches/releases/download/v0.1.0-dev.3/patches-bundle.json)

Supply your own original Antigravity APK. We do not distribute the app. Patching with Morphe Manager on Android is unverified.

1. Install stock microG RE on an Android 14+ arm64 device (no microG fork needed).
2. Open Morphe and load the downloaded MPP file.
3. Choose your own unmodified Antigravity input file for the target version above and select the default **Antigravity microG support** patch.
4. Apply the patch and install the output app without removing the original Antigravity app.
5. Open **Antigravity (Morphe)** and follow the first-launch prompt to grant account access permissions.
6. Tap **Sign In** to choose an existing microG RE account or add one.

### Technical details

Read [TESTING.md](TESTING.md) for current test notes and open issues, and [DEVELOPMENT.md](DEVELOPMENT.md) for build and DexKit hook discovery details. This independent project is not affiliated with Google.
