# Releasing Bayan

## Make a release (GitHub)
1. GitHub → **Actions** → **Release APK** → **Run workflow**.
2. Enter the version (e.g. `0.2.0`), choose whether to publish a GitHub Release and whether it's a pre-release.
3. When the run finishes:
   - the APK is in the run's **Artifacts** (`bayan-v<version>-apk`, with a SHA-256 file), and
   - if "publish" was ticked, a Release `v<version>` with the APK attached appears under **Releases**.

The workflow runs all tests first, sets `versionName` to your input and `versionCode` to the run number, signs with the release key, and checks the signature.

## Signing key
- The key lives **outside the repo** on the maintainer's laptop: `C:\Users\aumoh\.bayan-signing\bayan-release.jks`. Its passwords are in `C:\Users\aumoh\.gradle\gradle.properties` (`BAYAN_*`).
- **Back it up.** If it's lost, new versions can't install over old ones (users must uninstall, losing history and keys).
- CI reads it from repository secrets: `BAYAN_KEYSTORE_BASE64`, `BAYAN_KEYSTORE_PASSWORD`, `BAYAN_KEY_ALIAS`, `BAYAN_KEY_PASSWORD`.
- One-time setup of those secrets (run in PowerShell on the maintainer's laptop): `.\scripts\set-signing-secrets.ps1`.

## Local release build
`.\gradlew.bat :androidApp:assembleRelease` → `androidApp\build\outputs\apk\release\androidApp-release.apk` (signed if the `BAYAN_*` properties exist).

## Notes
- R8 shrinking is off for now (needs keep rules for Koin, Tink, kotlinx.serialization).
- Debug and release builds are signed with different keys: installing a release over a debug build requires uninstalling first.
