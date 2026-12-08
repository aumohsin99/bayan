# Releasing Bayan

There is **one** GitHub workflow, **Release APK**, and it only runs when started by hand. Only people with write access to this repo (the maintainer) can start it; forks run it in their own account without the signing secrets. Public repos get free Actions minutes on standard runners. One run takes about 4–5 minutes.

## Build or release an APK
1. GitHub → **Actions** → **Release APK** → **Run workflow**.
2. **Use workflow from:** pick the branch to build (e.g. `main` or a feature branch).
3. Fill the options:

| Option | What it means | Default |
|---|---|---|
| **Version** | The version number shown in the app, e.g. `0.2.0`. Use a new number each time you publish. | (required) |
| **Run tests** | Run the automated tests first. Untick to save about a minute. | On |
| **Publish release** | Off: just build. The APK is only in the run's **Artifacts** (kept 90 days). On: also create a page on **Releases** with tag `v<version>` and the APK attached. | Off |
| **Pre-release** | Only when publishing: label it "Pre-release" (a test version) instead of the latest stable version. | On |

4. When the run finishes, download the APK from the run page (**Artifacts → bayan-v<version>-apk**) or from **Releases**.

The APK is signed with the release key, and the run prints the certificate so you can check it.

## Signing key
- The key lives **outside the repo**, on the maintainer's computer: `%USERPROFILE%\.bayan-signing\bayan-release.jks`, with a backup copy and its passwords in the gitignored `.secrets/` folder of the local checkout. Local builds read the passwords from `%USERPROFILE%\.gradle\gradle.properties` (`BAYAN_*` entries).
- **Back it up.** If it's lost, new versions can't install over old ones (users would have to uninstall, losing history and keys).
- The workflow reads it from repository secrets `BAYAN_KEYSTORE_BASE64`, `BAYAN_KEYSTORE_PASSWORD`, `BAYAN_KEY_PASSWORD`. To set them again: `powershell -ExecutionPolicy Bypass -File D:/voice-app/scripts/set-signing-secrets.ps1`.

## Local build (free, no GitHub minutes)
- Test build: `.\gradlew.bat assembleDebug` → `androidApp\build\outputs\apk\debug\androidApp-debug.apk`
- Release build: `.\gradlew.bat assembleRelease` → `androidApp\build\outputs\apk\release\androidApp-release.apk`
- Tests: `.\gradlew.bat :shared:allTests :androidApp:testDebugUnitTest`

## Notes
- R8 shrinking is off for now (it needs keep rules for Koin, Tink and kotlinx.serialization).
- Debug and release builds use different keys. To install a release build over a debug build, uninstall the debug build first.
