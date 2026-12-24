# Android 14 sign-in investigation

Use a clean arm64 AOSP emulator with microG RE 7.6.2 installed and no accounts. The tested Play installation consists of base, arm64-v8a, en, ja and xxhdpi APKs. Keep the stock app installed for comparison.

1. Open the stock app. It shows “Couldn't load Google Accounts”. SignInViewModel reports GoogleAuth.API with SERVICE_INVALID and the Play Store dependency is missing.
2. Redirecting package names alone produced the same error. The client requests the Aang events service. The test environment did not resolve the corresponding microG action. This does not establish which services are usable after sign-in.
3. Build with scripts/patch.sh. Sign the result locally, install it and open Antigravity (Morphe). Confirm the welcome screen, then tap Sign In. The observed flow opens the microG Add Account activity and then the Google sign-in form. Google sign-in to microG and authorization for the Antigravity app are separate steps.
4. Before a stable release, test the account picker after returning from Google, consent, sending a harmless message and receiving a response. Check cancel, relaunch and revocation with a test account. Do not post raw logs, screenshots of credentials or tokens.

## What the patch changes

- **Manifest & spoofing metadata**: Renames the package and raw resource table to `com.google.android.apps.antigravity.morphe`, removes split-APK restrictions, declares `GET_ACCOUNTS` and `app.revanced.gms.EXTENDED_ACCESS`, adds `<queries>` for `app.revanced.android.gms`, and adds microG RE's `SPOOFED_PACKAGE_NAME` (`com.google.android.apps.antigravity`) and `SPOOFED_PACKAGE_SIGNATURE` (official SHA-1 `23508e20330e66922857b7be3ad8a227a147ff11`).
- **GMS signature & availability bypass**: Short-circuits `Lqfs;->b(Landroid/content/Context;I)I` to `0` (`SUCCESS`), `Lqft;->b(Ljava/lang/String;)Z` and `Lqft;->c(Landroid/content/pm/PackageInfo;Z)Z` to `true`, and `Lqft;->d(Ljava/lang/String;)Lqfp;` to `Lqfp;->a`. Also redirects GMS package, authority, permission, and namespaced service strings to `app.revanced.*` while preserving `com.google.android.gms.auth.GetToken` and `com.google.android.gms.auth.service.START`.
- **GoogleAuth Aang bridge (`extension/AangBridge.java`)**: Hooks all five methods of `Lqcf;` (`clearToken`, `fetchAppRestriction`, `getAccounts`, `getToken`, `hasCapabilities`) and bridges them asynchronously to stock microG RE's `AccountContentProvider` (`app.revanced.android.gms.auth.accounts`) and `IAuthManagerService` (`app.revanced.android.gms` / `com.google.android.gms.auth.GetToken`). No microG fork is required.
- **Permissions & account picker (`extension/MicrogPermissions.java`, `extension/Accounts.java`, `extension/Picker.java`)**: Prompts once for `GET_ACCOUNTS` and `app.revanced.gms.EXTENDED_ACCESS` on first launch when microG RE is enabled. The OneGoogle click handler at `Lfx;->onClick(Landroid/view/View;)V` routes its `AccountManager.addAccount` branch through the private `Picker` activity and forwards the selected account back to OneGoogle's original `AccountManagerCallback`. Recheck all descriptors and register counts with `scripts/discover-hooks.sh` when targeting new app versions.

## v0.1.0-dev.3

Android 14 arm64 AOSP (existing `AGFork34` AVD with stock `com.google.android.gms` / `com.android.vending` disabled so only stock microG RE 7.6.3-dev.6 was active), 2026-12-24. No accounts were added on the emulator.

| Condition | Observation |
| --- | --- |
| Cold launch before granting permissions | First-launch `Account access for Antigravity` permission dialog appeared. `SpoofUtils` logged package spoofing to `com.google.android.apps.antigravity` and SHA-1 `23508e20330e66922857b7be3ad8a227a147ff11`. No crash and no `SERVICE_INVALID`. |
| Relaunch after granting `GET_ACCOUNTS` and `EXTENDED_ACCESS` | `GmsAuthProvider` access succeeded with no `Not granting extended access` warning, no `GoogleAuthUtil` error, and no `SERVICE_INVALID`. Welcome screen (`Tell Antigravity what to build.` / `Sign In`) rendered cleanly. |
| Tap `Sign In` | Transitioned cleanly to `app.revanced.android.gms/org.microg.gms.auth.login.LoginActivity` (`Add Account`). Crash buffer remained empty. |
| DexKit 2.3.1 hook discovery (`scripts/discover-hooks.sh local/input.apk`) | All 9 rules matched `unique_candidate` with exact descriptors (1.985s cold, 0.117s cached). |

Live end-to-end verification with a real Google account (OAuth2 consent, token issuance, session establishment, sending a prompt, and cold-relaunch persistence) remains open and is the next test milestone on physical devices.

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

For the two-account tests only, a disposable offline test fixture supplied the account type and two local names on the emulator after microG was removed. It had no network permission or token implementation. These tests cover Android account visibility and UI only. The fixture is not in the release. Repeat with real accounts and the Android Manager before claiming broader compatibility.

## Authorization remains unresolved

On a separate diagnostic build, choosing a real account made it visible. The original reader then failed with GoogleAuth.API SERVICE_INVALID. A local diagnostic reached account selection with the real provider identifier, but the app could not open a session. An Android AccountManager request for the app's original six scopes returned UNREGISTERED_ON_API_CONSOLE. The evidence does not isolate OAuth client registration, package and signing identity, or scope eligibility. None of these probes ships in the preview.

Gemini Neon reviewed the redacted findings and source. Its recommendations were to keep account selection user-initiated, handle cancellation without retries, and investigate service availability separately from OAuth registration. Confirm whether the service supports a registered third-party client and the required scopes before pursuing that integration. App sign-in and message exchange remain blocked.

## Native app comparison

See the [signed-out emulator matrix and reproduction steps](docs/testing/native-signin.md) for the original app on microG, microG RE and two Google Play services versions.
