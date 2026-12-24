# Android 14 sign-in investigation

Use a clean arm64 AOSP emulator with microG RE 7.6.2 installed and no accounts. The tested Play installation consists of base, arm64-v8a, en, ja and xxhdpi APKs. Keep the stock app installed for comparison.

1. Open the stock app. It shows “Couldn't load Google Accounts”. SignInViewModel reports GoogleAuth.API with SERVICE_INVALID and the Play Store dependency is missing.
2. Redirecting package names alone produced the same error. The client requests the Aang events service. The test environment did not resolve the corresponding microG action. This does not establish which services are usable after sign-in.
3. Build with scripts/patch.sh. Sign the result locally, install it and open Antigravity (Morphe). Confirm the welcome screen, then tap Sign In. The observed flow opens the microG Add Account activity and then the Google sign-in form. No completed login or message exchange has been verified.
4. Before a stable release, test the account picker after returning from Google, consent, sending a harmless message and receiving a response. Check cancel, relaunch and revocation with a test account. Do not post raw logs, screenshots of credentials or tokens.

## What the patch changes

The account repository calls a suspend reader at `Ljaa;->i(Labgt;)Ljava/lang/Object;` on this version. The patch checks visible microG accounts through Android AccountManager. With no visible accounts it returns an empty list to the existing onboarding UI. The reader otherwise follows the original GoogleAuth path, which may still fail. Android account visibility can differ from the number of accounts on the device.

The extension does not create synthetic account identities or keep account details. The app expects a real opaque account identifier in addition to the email address. Verify the provider contract and user consent before supporting signed-in accounts. On version changes, locate AccountRepositoryImpl and the conversion to DeviceAccount, verify the method signature and registers, and repeat the stock comparison.

## v0.1.0-dev.1

On 2026-12-24, a fresh Android 14 AOSP emulator with microG RE 7.6.2 and no accounts reproduced the stock account error. The pre-release MPP applied its default patch to the merged Play splits. The clone opened Google sign-in through microG. Back returned to the welcome screen. After a force-stop and relaunch, Sign In opened Add Account again. No crash was recorded. Authentication and messaging remain unverified.
