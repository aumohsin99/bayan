# Bayan — Progress Tracker (Done / To Do)

## ✅ Done
- [x] 2026-12-07 — Project kicked off; created RUNBOOK.md and PROGRESS.md
- [x] 2026-12-07 — Core objective captured (VN2): floating mic → AI transcription → auto-paste; English + Urdu; scalable for other users
- [x] 2026-12-07 — VN3: modes (Dictate default + Instruction), Urdu script rule, no chat reading, review as a setting
- [x] 2026-12-07 — First architecture draft: overlay vs keyboard approaches, iOS limitations, KMP proposal, STT/LLM pipeline, backend

## 🔄 In progress
- [ ] MVP build in progress: see [BUILD-PLAN.md](BUILD-PLAN.md) (started 2026-12-08, VN25)

## 📋 To do
### Phase 0 — Requirements & architecture (current)
- [x] Confirm modes → Dictate + Instruction
- [x] Confirm Urdu output format → Urdu script
- [x] Confirm auto-insert → yes
- [x] Instruction trigger → "Hey bot"
- [x] Settings + history requirements (VN4)
- [x] History as FIFO queue; audio + transcript copyable (VN5)
- [x] First cost estimate (RUNBOOK §5)
- [x] Mixed-language rule + bubble-first decision (VN6)
- [x] Monetization options drafted → **deferred** (VN7)
- [x] Free/open-source plan drafted (RUNBOOK §5)
- [x] Reference apps reviewed: doodoo, LumeVoice (RUNBOOK §4b)
- [x] License → GPL-3.0 (VN10)
- [x] Recording gesture → both, as a setting (VN9)
- [x] BYOK confirmed; Groq default; on-device as option (VN10)
- [x] History default 10; no cloud backup/accounts (VN10)
- [x] Requirement: pros/cons for every Settings option (VN11)
- [x] Architecture & patterns guide drafted (docs/ARCHITECTURE.md)
- [ ] Confirm architecture choices (MVVM + Clean, modules, tech stack)
- [x] Requirements: never lose a recording (O36), copy-to-clipboard option (O37) (VN12)
- [x] Requirement: simple by default, advanced settings for experimenting (O38) (VN15)
- [x] Decision: Whisper models downloaded on demand, not bundled (O39) (VN16)
- [x] Requirement: model download is plug and play, no extra setup (O40) (VN17)
- [x] Requirement: secure key storage + quick guided key setup (O41) (VN18)
- [x] Requirement: light + dark mode, follow device, sun/moon toggle (O42) (VN19)
- [x] Requirement: failure UX on bubble: red !, Retry/Discard, "Not processed" in History (O43) (VN20)
- [x] Requirement: home screen = recording cards with player, full transcript, Copy (O44) (VN21)
- [x] Repo docs: polished README, CLAUDE.md (agent guide) + AGENTS.md, CONTRIBUTING.md, Mermaid architecture diagrams (VN24)
- [x] Theme: Calm Teal default; Appearance settings + 4 themes with previews; theming rule (O45–O48) (VN23)
- [ ] Write the LLM prompt for Dictate/Instruction (incl. self-corrections, fillers, paragraphs) and test it on samples
- [x] Accessibility disclosure + PRIVACY.md (VN27)
- [x] Overlay vs keyboard → bubble first, keyboard later
- [ ] Confirm framework (Kotlin + KMP proposed) — see ARCHITECTURE.md
- [x] Backend → none for now (BYOK, VN7)
- [ ] ⏸️ Deferred by maintainer until after the MVP (VN25); Groq is the default and Urdu is tested in the app. STT bake-off (free first): Groq Whisper large-v3, Gemini, on-device Whisper (small/medium), Android built-in, on real Urdu/English/mixed samples; also measure on-phone speed and battery for 1- and 5-min recordings
- [ ] Sketch screens: onboarding & permissions, settings, bubble, recording state
- [ ] Final architecture sign-off

### Phase 1 — Setup
- [x] Theme tokens (4 themes × light/dark) + ThemeRepository (VN25)
- [ ] Lint rule against hard-coded colors, screenshot-test setup
- [x] GitHub repo created; renamed to **bayan** (VN25); made **public** with protected `main` (PR only, no force-push/deletion) (VN27)
- [x] Scaffold Android project (Gradle 9.6, AGP 9.5.3, Kotlin 2.2.10, androidApp + shared KMP); no backend (VN25)
- [x] One manual "Release APK" workflow (on demand only, any branch); first release v0.1.0 (VN25)

### Phase 2 — Personal MVP (Android, sideloaded)
- [ ] Floating draggable edge tile on text-field focus (tap/tap or hold-to-talk, per setting)
- [ ] 🔴 Crash-safe recording: stream audio to disk, history entry on start, foreground service, shutdown handling
- [ ] 🔴 Recovery on restart + Failed/Retry + one automatic retry when online (then manual)
- [ ] Bubble error state (red !) with Retry/Discard card + Fix button; History "Not processed" + Process button
- [ ] Long recordings: chunk for provider limits
- [x] Record → AI provider (user's own key) → text (VN25, tested on device)
- [x] Copy-to-clipboard option (default On) + "Type into the text box" switch (VN26)
- [ ] Reliability tests (kill app, airplane mode, reboot, 10-min recording)
- [x] Settings: speech + cleanup engine choice (Groq / OpenAI / Gemini), key per provider with guide link, cleanup on/off (VN26)
- [x] Insert text into the focused field (VN25)
- [ ] English + Urdu
- [ ] Dictate + Instruction modes
- [x] Setup wizard (mic, Accessibility, Groq key with guide + paste + check) (VN25)
- [x] Secure key storage: Keystore + Tink, backup exclusion, masking, no logging (VN25)
- [ ] Settings: Basic + Advanced levels, presets, reset to recommended
- [ ] Settings › Appearance: mode, theme picker with light/dark preview, bubble color + size
- [ ] Settings screen with pros/cons info for each option: insert behaviour, history on/off + size, language, Roman Urdu
- [x] Home: "Try it here" recorder at the top (O49) (VN26)
- [x] Proper audio player on cards: play/pause, seek bar, times (O51); status label only for Saved/Processing/Not processed (O52) (VN26)
- [x] Bubble: drag to trash while recording to discard (O53) (VN26)
- [x] Settings footer: online English quote (ZenQuotes), version, "Built with ❤️ by Mohsin" → GitHub (O54); history size 5–50 (O55) (VN26)
- [ ] Home/History screen (first screen): cards with audio player, full transcript, Copy text, ⋯ menu (share audio, process again, delete); FIFO queue removes oldest beyond limit

### Phase 3 — Friends release (open source)
- [ ] APK on GitHub Releases; install + key-setup guide
- [ ] Keyboard (IME) version as an option
- [ ] On-device (offline) provider: model picker, Wi-Fi download, verify, auto-switch (plug and play), delete, self-healing
- [ ] _Maybe later:_ F-Droid / Play Store; monetization only if ever wanted

### Phase 4 — iOS
- [ ] Keyboard extension + main-app recording flow

## 🗒️ Session log
| Date | What happened |
|------|---------------|
| 2026-12-08 | VN27: Going public: README rewritten (status, install steps, screenshots, build), PRIVACY.md, CONTRIBUTING and RELEASING updated; merged branches deleted; repo made public; ruleset on main (PR only, no force-push/deletion); a v* tag rule was skipped because GitHub can't exempt the release workflow on personal accounts (only the maintainer can create tags anyway); v0.2.0 released. |
| 2026-12-08 | VN26: Home "Try it here" recorder, proper audio player, labels only for unfinished/failed items, drag-to-trash cancel on the bubble, Settings with Groq/OpenAI/Gemini for speech and cleanup, language + Roman Urdu, insert/clipboard switches, history size, online quote + version + credits. Arabic left as is for a native speaker to test. Single manual Release APK workflow; v0.1.0 released. |
| 2026-12-08 | VN25: Named the app **Bayan** (بیان); repo renamed to aumohsin99/bayan. STT bake-off deferred; Groq default, key entered in the app. Project scaffolded and building; MVP build plan written (BUILD-PLAN.md); MVP features under way. |
| 2026-12-07 | VN1: Android app, iOS later; requirements-only phase. Docs created. |
| 2026-12-08 | VN24: Added CLAUDE.md/AGENTS.md agent guide, CONTRIBUTING.md, architecture diagrams, and a portfolio-quality README. |
| 2026-12-08 | VN23: Calm Teal chosen as default. Appearance settings configure app + bubble (mode, 4 color themes with light/dark preview, bubble color/size). Rule: everything uses the central theme. |
| 2026-12-08 | VN22: Suggestions accepted (Fix button, history rule, process-later → clipboard). Auto-retry on but one automatic try max; background success → insert or clipboard + notification. |
| 2026-12-08 | VN21: Home screen shows recordings as cards (player on top, full transcript below, Copy button) for reusing messages in any app. |
| 2026-12-08 | VN20: Failure UX: red ! bubble, tap → Retry (unlimited) or Discard; discarded recordings kept as "Not processed" until pushed out by history limit. |
| 2026-12-08 | VN19: Light + dark mode; follows device by default; sun/moon toggle at top. Three theme directions mocked up (each light + dark). |
| 2026-12-08 | VN18: Key setup effort documented (Groq/Gemini ~1–2 min techie, ~3–7 min non-tech); secure storage design (Keystore, no backups, masked). |
| 2026-12-08 | VN17: On-device model must be plug and play: download → verify → auto-switch, no setup. |
| 2026-12-08 | VN16: Whisper size/speed explained; models downloaded on demand only for users who pick on-device speech. |
| 2026-12-08 | VN15: Simple by default (bubble → text at cursor + clipboard, setup wizard), advanced settings and presets for experimenting. |
| 2026-12-08 | VN14: Asked if STT can be local/deterministic. Answer: STT is AI too, but hybrid (on-device STT + cloud text cleanup) is feasible; added as an option to test. New rule: confirm before every push. |
| 2026-12-07 | VN13: Clipboard copy and auto-retry both On by default. |
| 2026-12-07 | VN12: Top-priority requirement — never lose a recording (save while recording, recover, retry). Copy-to-clipboard setting. |
| 2026-12-07 | VN11: Requirement added: Settings explain pros/cons of every option. Architecture & design-patterns guide written (ARCHITECTURE.md). |
| 2026-12-07 | VN10: GPL-3.0; own keys; cloud/on-device as a Settings option; history default 10; no cloud. Requirements essentially complete. |
| 2026-12-07 | VN9: Recording gesture — tap/tap and hold-to-talk both available in Settings. |
| 2026-12-07 | VN8: Shared doodoo and LumeVoice (Play Store) as inspiration: same core idea (floating tile, Accessibility, Groq Whisper/Soniox, BYOK). Ideas adopted; our extras listed. |
| 2026-12-07 | VN7: Monetization deferred; open source, free, no paywall; me + friends first. Free AI options researched (Groq, Gemini, on-device); BYOK, no backend → $0. |
| 2026-12-07 | VN6: Mixed speech keeps English words in English and Urdu in Urdu (new line on language switch); bubble first, keyboard as option; monetization & AI budget discussion started. |
| 2026-12-07 | VN5: History = FIFO queue (e.g. keep 5, 6th removes oldest); audio + transcript copyable. Costing drafted. |
| 2026-12-07 | VN4: Settings screen (auto-insert default, review optional); history stores audio + transcript, size set by user. |
| 2026-12-07 | Follow-up: auto-insert confirmed; "Hey bot" is the instruction trigger. |
| 2026-12-07 | VN3: Both modes confirmed (as-is default, AI follows spoken instructions incl. research); Urdu script default, Roman only on request; no chat reading; review = setting. |
| 2026-12-07 | VN2: Named "Voice App"; core objective (floating mic, AI transcription, auto-paste); EN + UR; scalable. Architecture drafted. |
