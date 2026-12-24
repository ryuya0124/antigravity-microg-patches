# Development

This project started in [Gemini microG patches #18](https://github.com/ryuya0124/gemini-microg-patches/issues/18).

## Local build

Use a disposable Android test environment. Install JDK 21, Bash, jq, curl, unzip, shasum and Android SDK platform 36 with build-tools 36.0.0. Set ANDROID_HOME to the SDK path. Run from the project root.

- Run `scripts/build.sh` to build `build/antigravity.mpp`. Check `build/list.txt` for the default **Antigravity microG support** patch and the supported Antigravity version.
- To reproduce the local test, put the unmodified APKs from your installation in `local/apk/`. Include base.apk, split_config.arm64_v8a.apk and the matching language and density splits. Run `scripts/patch.sh` to check the signer and version, merge the split set, build and patch it. The output is `build/unsigned.apk`.
- With Info-ZIP `zip` installed, `scripts/patch.sh` stores the DEX files uncompressed and runs `zipalign -p 4` on the local unsigned APK. This step leaves the MPP unchanged. If `zip` is unavailable, align the APK manually before signing. Sign locally with your own test key. The clone uses `com.google.android.apps.antigravity.morphe`. Do not upload the APKs, account information or keys.

## Packaging a stable release

After validating `build/antigravity.mpp`, run `scripts/package.sh` without rebuilding. The script reads `Version` from the MPP manifest, copies the tested bundle unchanged, generates the Morphe JSON, and writes and verifies the checksums.

For v0.1.0 the output directory is `build/release/0.1.0/`. Attach only these three files to the stable [v0.1.0 release](https://github.com/ryuya0124/antigravity-microg-patches/releases/tag/v0.1.0).

- `antigravity-microg-patches-0.1.0.mpp`
- `patches-bundle.json`
- `SHA256SUMS`

Use [docs/releases/v0.1.0.md](docs/releases/v0.1.0.md) for the release notes.

## Host-side hook discovery (DexKit 2.3.1)

To speed up hook discovery when targeting new Antigravity releases, this repository includes an optional host-side DexKit 2.3.1 scanner (not bundled in the MPP or Android APK):

- `scripts/setup-dexkit.sh` prepares pinned DexKit 2.3.1 under `tools/dexkit-src-2.3.1` (JDK 17, CMake, Ninja).
- `scripts/discover-hooks.sh <path-to-apk>` scans the rules in `config/hook-discovery.tsv` and caches JSON reports in `build/discovery/`.
- See [analysis/dexkit/README.md](analysis/dexkit/README.md) for details.

See [test results and startup benchmarks](TESTING.md). This independent project is not affiliated with Google. The MIT license covers the patch sources. The manifest utilities and patch index builder come from [Gemini microG patches](https://github.com/ryuya0124/gemini-microg-patches). Third-party tools and Android apps retain their own licenses.
