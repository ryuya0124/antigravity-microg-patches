# Antigravity microG patch testing

[v0.1.0](#v010) passed sign-in and chat tests on a physical Android arm64 device with stock microG RE. The earlier emulator results below document the development builds.

For regression tests, keep the original app installed for comparison. Check adding an account to microG RE and authorizing Antigravity separately. Verify account selection, consent, session persistence after relaunch, and a chat round trip. Test cancellation and revocation separately. Report only anonymized outcomes and timings.

## What the patch changes

- **Manifest & spoofing metadata**: Renames the package and raw resource table to `com.google.android.apps.antigravity.morphe`, removes split-APK restrictions, declares `GET_ACCOUNTS` and `app.revanced.gms.EXTENDED_ACCESS`, adds `<queries>` for `app.revanced.android.gms`, and adds microG RE's `SPOOFED_PACKAGE_NAME` (`com.google.android.apps.antigravity`) and `SPOOFED_PACKAGE_SIGNATURE` (official SHA-1 `23508e20330e66922857b7be3ad8a227a147ff11`).
- **GMS signature & availability bypass**: Short-circuits `Lqfs;->b(Landroid/content/Context;I)I` to `0` (`SUCCESS`), `Lqft;->b(Ljava/lang/String;)Z` and `Lqft;->c(Landroid/content/pm/PackageInfo;Z)Z` to `true`, and `Lqft;->d(Ljava/lang/String;)Lqfp;` to `Lqfp;->a`. Also redirects GMS package, authority, permission, and namespaced service strings to `app.revanced.*` while preserving `com.google.android.gms.auth.GetToken` and `com.google.android.gms.auth.service.START`.
- **GoogleAuth Aang bridge (`extension/AangBridge.java`)**: Hooks all five methods of `Lqcf;` (`clearToken`, `fetchAppRestriction`, `getAccounts`, `getToken`, `hasCapabilities`) and bridges them asynchronously to stock microG RE's `AccountContentProvider` (`app.revanced.android.gms.auth.accounts`) and `IAuthManagerService` (`app.revanced.android.gms` / `com.google.android.gms.auth.GetToken`). No microG fork is required.
- **Permissions & account picker (`extension/MicrogPermissions.java`, `extension/Accounts.java`, `extension/Picker.java`)**: Prompts once for `GET_ACCOUNTS` and `app.revanced.gms.EXTENDED_ACCESS` on first launch when microG RE is enabled. The OneGoogle click handler at `Lfx;->onClick(Landroid/view/View;)V` routes its `AccountManager.addAccount` branch through the private `Picker` activity and forwards the selected account back to OneGoogle's original `AccountManagerCallback`. Recheck all descriptors and register counts with `scripts/discover-hooks.sh` when targeting new app versions.
- **Fast startup (`extension/RuntimeBoot.java` & `extension/AangBridge.java`)**. The patch replaces the runtime startup call in `Lpld;->p(Labgt;)Ljava/lang/Object;` with `RuntimeBoot.startAsync`. It immediately queues QuickJS bytecode initialization (`Lmdb;->t(Llzv;)V`) as the first startup task on the existing single-threaded `agy-engine` FIFO queue, then returns control to the UI. Subsequent engine requests run in order after initialization. `AangBridge` persists account IDs in `SharedPreferences` and batches lookups for missing IDs over a shared connection. When Info-ZIP is available, the local `scripts/patch.sh` stores `classes*.dex` uncompressed (`STORED`) and runs `zipalign -p 4` on the unsigned APK.

## v0.1.0

On 2026-12-24, testing on a physical Android arm64 device with stock microG RE and Antigravity `2026.12.18.1048586977` (`1000000144`) confirmed Google account selection, OAuth2 authorization, and persistent sign-in. Sending a chat message and receiving a reply both succeeded.

### Startup times

Both columns measure elapsed time from process start. Android reports `Displayed` when the first frame appears. The main screen time measures when the main screen mounts and the startup logo disappears.

| Build and condition | Android `Displayed` | Main screen visible |
| --- | ---: | ---: |
| Official app (`com.google.android.apps.antigravity`) | 0.33 s | 6.39 s |
| Morphe `v0.1.0-dev.3` | 0.85 s | 6.88 s |
| Morphe `v0.1.0` immediately after installation, before dexopt | 0.60 s | 0.75–0.80 s |
| Morphe `v0.1.0` after `cmd package compile -m speed-profile -f` | 0.26 s | 0.38 s |

Background initialization on `agy-engine` finished in about 5.1 s. Pending requests resumed automatically in FIFO order. The test recorded 0 crashes and 0 patch errors.

DexKit 2.3.1 (`scripts/discover-hooks.sh local/input.apk`) returned `unique_candidate` for all 10 rules.

## v0.1.0-dev.3

Android 14 arm64 AOSP emulator, 2026-12-24. Google Play services and the Play Store were disabled so only stock microG RE 7.6.3-dev.6 was active. No accounts were added on the emulator.

| Condition | Observation |
| --- | --- |
| Cold launch before granting permissions | First-launch `Account access for Antigravity` permission dialog appeared. `SpoofUtils` logged package spoofing to `com.google.android.apps.antigravity` and SHA-1 `23508e20330e66922857b7be3ad8a227a147ff11`. No crash and no `SERVICE_INVALID`. |
| Relaunch after granting `GET_ACCOUNTS` and `EXTENDED_ACCESS` | `GmsAuthProvider` access succeeded with no `Not granting extended access` warning, no `GoogleAuthUtil` error, and no `SERVICE_INVALID`. Welcome screen (`Tell Antigravity what to build.` / `Sign In`) rendered cleanly. |
| Tap `Sign In` | Transitioned cleanly to `app.revanced.android.gms/org.microg.gms.auth.login.LoginActivity` (`Add Account`). Crash buffer remained empty. |
| DexKit 2.3.1 hook discovery (`scripts/discover-hooks.sh local/input.apk`) | All 9 rules matched `unique_candidate` with exact descriptors (1.985s cold, 0.117s cached). |

This account-free test ended at the microG RE sign-in screen. The [v0.1.0 device test](#v010) covered authorization, session persistence, and chat.

## v0.1.0-dev.1

On 2026-12-24, a fresh Android 14 AOSP emulator with microG RE 7.6.2 and no accounts reproduced the stock account error. The pre-release MPP applied its default patch to the merged Play splits. The clone opened Google sign-in through microG. Back returned to the welcome screen. After a force-stop and relaunch, Sign In opened Add Account again. No crash was recorded. A later test completed Google sign-in through microG. Android had one account, but Sign In opened Add Account again. Antigravity did not establish a session.

## v0.1.0-dev.2

Android 14 arm64 AOSP, 2026-12-24. The default Morphe Desktop patch applied to the same merged 1000000144 input. The stock app remained installed.

| Condition | Observation |
| --- | --- |
| microG RE 7.6.2, no accounts | Sign In opened the Android chooser, which opened Add Account. Back returned to the welcome screen without restarting the flow. |
| microG disabled or absent | A prompt asked to install and enable microG RE. |
| Two local test accounts | Android offered both accounts and Add account. Selecting either displayed the signed-out status. Rotation, cancellation and relaunch did not restart the chooser. |
| Same test accounts visible to the clone | dev.1 showed the account loading error with SERVICE_INVALID. Installing dev.2 over it restored the welcome screen and account selection. |
| External activity launch | Android rejected an external launch of the private picker. The emulator crash buffer was empty. |

For the two-account tests only, a disposable offline test fixture supplied the account type and two local names on the emulator after microG was removed. It had no network permission or token implementation. These tests cover Android account visibility and UI only. The fixture is not in the release.

## Historical note: authorization blockers prior to v0.1.0-dev.3

On an Android 14 arm64 AOSP emulator with microG RE 7.6.2 and no accounts, the original app showed “Couldn't load Google Accounts”. The Play Store dependency was missing. Redirecting package names alone reproduced `SERVICE_INVALID`, and the emulator could not resolve the microG action for Aang events.

On a separate diagnostic build, choosing a real account made it visible. The original reader then failed with GoogleAuth.API `SERVICE_INVALID`. A local diagnostic reached account selection, but the app could not open a session. An Android AccountManager request for the app's original six scopes returned `UNREGISTERED_ON_API_CONSOLE`. These probes did not isolate OAuth client registration, package and signing identity, or scope eligibility. They are excluded from the release.

Gemini Neon reviewed the redacted findings and source. Its recommendations were to keep account selection user-initiated, handle cancellation without retries, and investigate service availability separately from OAuth registration. The dev.3 emulator test subsequently reached microG RE sign-in without `SERVICE_INVALID`. The [v0.1.0 device test](#v010) confirmed successful sign-in and chat with stock microG RE.

## Native app comparison

See the [signed-out emulator matrix and reproduction steps](docs/testing/native-signin.md) for the original app on microG, microG RE and two Google Play services versions.
