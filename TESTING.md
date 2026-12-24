# Android 14 sign-in investigation

Use a clean arm64 AOSP emulator with microG RE 7.6.2 installed and no accounts. The tested Play installation consists of base, arm64-v8a, en, ja and xxhdpi APKs. Keep the stock app installed for comparison.

1. Open the stock app. It shows “Couldn't load Google Accounts”. SignInViewModel reports GoogleAuth.API with SERVICE_INVALID and the Play Store dependency is missing.
2. Redirecting package names alone produced the same error. The client requests the Aang events service. The test environment did not resolve the corresponding microG action. This does not establish which services are usable after sign-in.
3. Build with scripts/patch.sh. Sign the result locally, install it and open Antigravity (Morphe). Confirm the welcome screen, then tap Sign In. The observed flow opens the microG Add Account activity and then the Google sign-in form. Google sign-in to microG and authorization for the Antigravity app are separate steps.
4. Before a stable release, test the account picker after returning from Google, consent, sending a harmless message and receiving a response. Check cancel, relaunch and revocation with a test account. Do not post raw logs, screenshots of credentials or tokens.

## What the patch changes

The reader at `Ljaa;->i(Labgt;)Ljava/lang/Object;` calls GoogleAuth. The clone stays on the welcome screen if it cannot see a microG account or resolve an Aang account service in microG RE. If both checks pass it leaves the original reader in control. Resolving a service does not prove authorization will succeed.

The OneGoogle click handler at `Lfx;->onClick(Landroid/view/View;)V` has a single AccountManager.addAccount call immediately before a return. The patch routes that branch through a private activity and Android's account chooser. Recheck both descriptors, the Activity argument, and the return when targeting new versions. The chooser is started only by a tap. Returning a selected account grants visibility only. The extension does not store names, request OAuth scopes or create a session.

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
