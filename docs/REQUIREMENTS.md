# Bayan: Plain Requirements (what must keep working)

This is the short, plain list of what the app must do. Read it **before every change, every merge and every new feature**, and check that the change keeps every item working. The full objective list with history is in [RUNBOOK.md](RUNBOOK.md) (O1–O55). The IDs below point to it.

Priority words:
- **MUST**: the main behaviour. Breaking it is not acceptable, whatever else a change adds.
- **SHOULD**: expected behaviour. Can change only with the maintainer's approval.
- **LATER**: planned, not built yet.

## 1. Core use: the main flow (MUST)

| # | Requirement | Where in code | Source |
|---|-------------|---------------|--------|
| R1 | A mic bubble appears over other apps when a text field is focused | `overlay/BubbleController.kt`, `accessibility/BayanAccessibilityService.kt` | O4 |
| R2 | Tap the bubble, speak, tap again: the speech is turned into clean text | `recording/RecorderService.kt`, `recording/AudioRecorder.kt`, `domain/usecase/ProcessRecordingUseCase.kt` | O5, O11 |
| R3 | The text is typed into the focused field (no placeholder text such as "Message" added in front) | `accessibility/TextInserter.kt` | O6 |
| R4 | The text is also copied to the clipboard (when the setting is on, default on) | `accessibility/TextInserter.kt` | O37 |
| R5 | Output language follows the speech: English stays English, Urdu is in Urdu script | `data/prompts/Prompts.kt` | O9, O13, O24 |
| R6 | The app never reads chats or screen content, and never sends data anywhere except the chosen AI provider | whole app | O14, O34, O41 |
| R7 | Every AI provider is a plug-in behind an interface. UI and domain code never call a provider directly | `domain/Ports.kt`, `data/*` | CLAUDE.md rule 4 |

## 2. Never lose a recording (MUST, top priority)

| # | Requirement | Where in code | Source |
|---|-------------|---------------|--------|
| R8 | Audio is written to disk while recording, not only at the end | `recording/AudioRecorder.kt`, `data/FileRecordingRepository.kt` | O36 |
| R9 | A history entry exists before any network call | `domain/usecase/ProcessRecordingUseCase.kt` | O36 |
| R10 | If transcription fails (no internet, key wrong, provider down), the audio is kept and marked Failed or Not processed | `recording/ProcessRecordingWorker.kt`, `domain/usecase/ProcessRecordingUseCase.kt` | O36, O43 |
| R11 | After a crash or reboot, unfinished recordings are recovered and shown with a Transcribe button | `recording/RecoveryManager.kt` | O36, §2b |
| R12 | The history limit never deletes an item that is still waiting to be retried | `domain/usecase/HistoryLimit.kt` | O55, O36 |
| R13 | Failure on the bubble: red "!", tap for Retry (unlimited) or Discard. Discarded items stay in History as "Not processed" with a Process button | `overlay/BubbleView.kt`, `overlay/BubbleController.kt` | O43 |

## 3. Drag and drop controls on the bubble (MUST)

| # | Requirement | Where in code | Source |
|---|-------------|---------------|--------|
| R14 | Tap starts and stops recording (or hold to talk, as set in Settings) | `overlay/BubbleController.kt` | O29 |
| R15 | While recording, dragging the bubble onto the trash target discards the recording. Nothing is sent to AI | `overlay/TrashTargetView.kt` | O53 |
| R16 | The bubble stays visible and readable on light and dark backgrounds | `overlay/BubbleView.kt`, `theme/ThemeTokens.kt` | O47 |

## 4. Home screen and History (MUST)

| # | Requirement | Where in code | Source |
|---|-------------|---------------|--------|
| R17 | The Home screen is the first screen. It lists saved recordings newest first, each as a card with player, full transcript and Copy button | `ui/home/HomeScreen.kt`, `ui/home/HomeViewModel.kt` | O44 |
| R18 | Each card has a working audio player (play/pause, seek, time) and only one plays at a time | `ui/home/HomeScreen.kt` | O51 |
| R19 | The transcript and the audio can be copied or shared from the card | `ui/home/HomeScreen.kt` | O23 |
| R20 | "Try it here" recorder on Home works and shows the result as the newest card | `ui/home/HomeViewModel.kt` | O49 |
| R21 | History is a FIFO queue; the size limit is 5–50 (default 10), set in Settings | `domain/usecase/HistoryLimit.kt`, `ui/settings/SettingsScreen.kt` | O21, O22, O33, O55 |

## 5. Settings (MUST)

| # | Requirement | Where in code | Source |
|---|-------------|---------------|--------|
| R22 | Settings screen exists and every option has a short pros/cons text | `ui/settings/SettingsScreen.kt` | O18, O35 |
| R23 | Speech engine and cleanup engine can be chosen separately (Groq, OpenAI, Gemini, AssemblyAI); cleanup can be turned off | `ui/settings/SettingsViewModel.kt`, `data/ProviderRegistry.kt` | O50 |
| R24 | API keys are stored encrypted, never shown in full, never logged, excluded from backups | `security/TinkApiKeyStore.kt`, `security/KeyMask.kt` | O41 |
| R25 | Theme: Follow device / Light / Dark, and the sun/moon button on the top bar switches them | `theme/ThemeRepository.kt`, `ui/theme/BayanTheme.kt` | O42 |
| R26 | Color themes (Calm Teal default, Midnight Blue, Ink & Saffron, Plum) apply to the app and the bubble | `theme/ThemeTokens.kt` | O45, O46 |
| R27 | Settings footer shows the version and the GitHub link; the quote is hidden when offline | `ui/settings/SettingsScreen.kt`, `data/QuoteService.kt` | O54 |

## 6. Setup (SHOULD)

| # | Requirement | Where in code | Source |
|---|-------------|---------------|--------|
| R28 | First-run wizard: microphone, display over apps, Accessibility, Groq key with a check. Each step can be skipped | `ui/setup/SetupScreen.kt` | O38, §2c |
| R29 | A non-technical user can finish setup in about 3 minutes | `ui/setup/SetupScreen.kt` | O38 |

## 7. Rules that apply to all work (MUST)

- **Privacy:** no backend, no analytics, no cloud backup, no accounts (O14, O34).
- **Theme tokens only:** no hard-coded colors or fonts outside `theme/` (O48).
- **Keys:** never logged, never committed (O41).
- **License:** GPL-3.0; only compatible dependencies (O30).
- **Options:** new options go under Advanced unless the maintainer says otherwise, and show pros and cons (O35, O38).

## 8. Later (LATER, not required now)

- On-device Whisper speech (O39, O40): planned, not finished.
- iOS version (O2).
- Review before inserting (O15).
- Paid tiers (O26): deferred.

## How to check a change against this file

1. Name the R-numbers the change touches.
2. Check each one still works by reading the code path, and by the tests in RUNBOOK §2b and the unit tests.
3. For any change to R1–R13 (the main flow and recording safety), test on a real phone before merging: type into WhatsApp and into a plain text field in another app.
4. If a change would alter a MUST item, stop and ask the maintainer first.
