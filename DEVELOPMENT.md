# Development

This project started in [Gemini microG patches #18](https://github.com/ryuya0124/gemini-microg-patches/issues/18).

## Local build

Use a disposable Android test environment. Install JDK 21, Bash, jq, curl, unzip, shasum and Android SDK platform 36 with build-tools 36.0.0. Set ANDROID_HOME to the SDK path. Run from the project root.

- Build the experimental bundle with `scripts/build.sh`. The output is `build/antigravity.mpp`.
- To reproduce the local test, put the unmodified APKs from your installation in `local/apk/`. Include base.apk, split_config.arm64_v8a.apk and the matching language and density splits. Run `scripts/patch.sh` to check the signer and version, merge the split set, build and patch it. The output is `build/unsigned.apk`.
- Align and sign locally with your own test key. The clone uses `com.google.android.apps.antigravity.morphe`. Do not upload the APKs, account information or keys.

Run `scripts/package.sh` after validating the exact MPP. The versioned bundle, Morphe JSON and checksums go into `build/release/<version>/`. Publish only these files and mark the release as a pre-release while live sign-in and message exchange remain under verification.

## Host-side hook discovery (DexKit 2.3.1)

To speed up hook discovery when targeting new Antigravity releases, this repository includes an optional host-side DexKit 2.3.1 scanner (not bundled in the MPP or Android APK):

- `scripts/setup-dexkit.sh` prepares pinned DexKit 2.3.1 under `tools/dexkit-src-2.3.1` (JDK 17, CMake, Ninja).
- `scripts/discover-hooks.sh <path-to-apk>` scans the rules in `config/hook-discovery.tsv` and caches JSON reports in `build/discovery/`.
- See [analysis/dexkit/README.md](analysis/dexkit/README.md) for details.

See [test notes and open work](TESTING.md). This independent project is not affiliated with Google. The MIT license covers the patch sources. The manifest utilities and patch index builder come from [Gemini microG patches](https://github.com/ryuya0124/gemini-microg-patches). Third-party tools and Android apps retain their own licenses.
