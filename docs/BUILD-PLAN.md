# Bayan: MVP build plan

The step-by-step plan for the Personal MVP (PROGRESS.md Phase 2). Each step lists the objectives it serves and the files it touches. Started 2026-12-08 (VN25).

**Decisions behind this plan**
- Name: **Bayan** (بیان, "expression"). Package `io.github.aumohsin99.bayan`. Repo: github.com/aumohsin99/bayan.
- Speech engine: **Groq** `whisper-large-v3`, text cleanup: Groq `llama-3.3-70b-versatile`. The STT bake-off is deferred until after the MVP; the maintainer tests Urdu quality directly in the app.
- The API key is entered **in the app** (Settings / setup wizard), stored with Keystore + Tink (O41). No keys in the repo, ever.
- The bubble is drawn by the Accessibility service (`TYPE_ACCESSIBILITY_OVERLAY`), so no "draw over other apps" permission is needed.
- History is stored as files (`filesDir/recordings/<id>.m4a` + `<id>.json`, atomic writes). Room/SQLDelight can replace it later behind `RecordingRepository`.

## Toolchain
| Item | Version |
|---|---|
| Gradle | 9.6.0 (wrapper) |
| Android Gradle Plugin | 9.5.3 (built-in Kotlin) |
| Kotlin | 2.2.10 (KMP `shared` via `com.android.kotlin.multiplatform.library`) |
| compileSdk / targetSdk / minSdk | 37 / 37 / 26 |
| JDK | 17 |

Build: `.\gradlew.bat assembleDebug` · Tests: `.\gradlew.bat :shared:allTests :androidApp:testDebugUnitTest`.
`local.properties` (not committed) must contain `sdk.dir=C\:/Users/<you>/AppData/Local/Android/Sdk`.

## Steps

| # | Step | Objectives | Files | Status |
|---|---|---|---|---|
| 1 | Scaffold: Gradle, modules, manifest, backup exclusion, theme tokens + ThemeRepository, domain models and ports | O45–O48, O34, O41 | `settings.gradle.kts`, `gradle/libs.versions.toml`, `shared/.../theme/`, `shared/.../domain/` | ✅ done |
| 2 | Groq providers (STT + cleanup), prompts (Dictate / "Hey bot" Instruction, Urdu script, mixed language), key validator, `ProcessRecordingUseCase`, history limit | O2, O5–O9, O36 | `shared/.../data/groq/`, `shared/.../data/prompts/`, `shared/.../domain/usecase/` | ✅ done |
| 3 | Crash-safe recording: foreground service, audio streamed to disk, entry created before mic starts, file repository with atomic writes, WorkManager processing with one automatic retry, recovery on restart | O36 | `androidApp/.../recording/`, `androidApp/.../data/` | ✅ done |
| 4 | Accessibility service: detect focused text field, bubble overlay (idle / recording / processing / failed "!" with Retry-Discard / done), insert at cursor + clipboard | O1, O4, O14, O37, O43 | `androidApp/.../accessibility/`, `androidApp/.../overlay/` | ✅ done |
| 5 | Secure key store (Tink), Settings (key entry + guide + check, appearance, permissions), setup wizard, Home cards with player / Copy / Retry | O35, O38, O41, O42, O44 | `androidApp/.../security/`, `androidApp/.../ui/` | ✅ done |
| 6 | Integration: Koin wiring, MainActivity → setup or home, bubble Retry/Discard wired, history limit applied after each save | all | `di/AppModule.kt`, `MainActivity.kt`, `BayanApp.kt` | ✅ done |
| 7 | Install on the maintainer's phone; enter Groq key in the app; test English, Urdu, mixed, "Hey bot" | — | — | ✅ English works on device; Urdu, mixed and "Hey bot" still to try |
| 8 | Reliability tests (RUNBOOK §2b): kill app mid-recording, airplane mode, reboot, 10-min recording; chunking for long audio (Groq 25 MB limit) | O36 | `androidApp/src/test`, `androidApp/src/androidTest` | ⏳ |
| 9 | Manual "Release APK" workflow ✅ (only on demand, no automatic CI to save Actions minutes; see RELEASING.md); still to do: lint rule against hard-coded colors, screenshot tests per theme × light/dark | O48 | `.github/workflows/`, lint module | ⏳ |
| 10 | Settings: engines (Groq / OpenAI / Gemini), cleanup on/off, language + Roman Urdu, insert/clipboard, history size, quote + version + credits ✅ (VN26). Still to do: Basic/Advanced levels, presets, bubble color/size, hold-to-talk | O9, O38, O42, O50, O54, O55 | `ui/settings/` | 🔄 |
| 11 | Home "Try it here" recorder, audio player with seek bar, status labels, drag-to-trash cancel on the bubble | O49, O51–O53 | `ui/home/`, `overlay/` | ✅ (VN26) |

## How the work is split (for agents)
Shared contracts live in `shared/.../domain/Ports.kt`; each area owns its own package so several people or agents can work in parallel without touching the same files. Only the integrator edits `di/AppModule.kt`, the manifest and the build files.
