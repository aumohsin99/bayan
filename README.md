<p align="center"><img src="docs/assets/logo.svg" width="120" alt="Bayan logo"></p>

# Bayan

**Speak in any app. Get clean, ready-to-send text, in English or Urdu.**

Bayan puts a small floating mic on your Android screen whenever you're typing: in WhatsApp, Gmail, Slack, anywhere. Tap it, talk naturally, tap again, and well-punctuated, grammatically clean text is typed straight into the box and copied to your clipboard. Say *"Hey bot, make this polite"* and AI rewrites the message for you.

Free, open source (GPL-3.0), and private by design: no accounts, no ads, no tracking, and your recordings never leave your phone except to the speech service *you* choose.

> **Status: design phase.** Requirements, architecture and UI design are complete and documented below. App development starts next. See [progress](docs/PROGRESS.md).

---

## Why this exists

Built-in voice typing (Google, Samsung) struggles with punctuation, grammar and especially **Urdu** and mixed Urdu-English speech. The usual workaround is painful: open ChatGPT, explain the context, copy its answer, switch back, paste. Bayan removes every one of those steps.

## Features

| | |
|---|---|
| **Works in every app** | A floating bubble appears when a text box is focused; your normal keyboard stays as it is. |
| **Clean text, not raw transcripts** | Punctuation, grammar and filler words ("um", "like") fixed; self-corrections handled ("at 5, no wait, 6" becomes "at 6"). |
| **"Hey bot" instructions** | Ask for a rewrite, a polite version, a translation, or a reply composed for you. |
| **English + Urdu** | Urdu in proper Urdu script (Nastaliq), English in English, mixed sentences kept natural. Roman Urdu on request. More languages later. |
| **Never loses a recording** | Audio is saved to the phone *while* you speak. Crashes, no internet, phone dying: the recording survives and can be processed later. Failed messages show a red "!" with **Retry** or **Discard**. |
| **Your recordings, reusable** | The home screen shows past messages as cards: play the audio, read the full text, copy it into any app again. |
| **Free to run** | Bring your own free API key (Groq or Google Gemini), or run speech recognition **fully offline** on the phone. |
| **Simple by default, powerful when wanted** | 3-minute guided setup for anyone; advanced settings and presets for tinkerers, with plain-language pros and cons for every option. |
| **Themes** | Light and dark (follows your phone), a one-tap sun/moon switch, and four color themes with live previews. |

## How it works

```mermaid
flowchart LR
    user(("You")) -->|"tap bubble, speak"| bubble

    subgraph phone["Android phone (all your data stays here)"]
        bubble["Floating bubble<br/>(overlay window)"]
        a11y["Accessibility service<br/>finds the text box, types the text"]
        rec["Recorder<br/>(foreground service)"]
        store[("Local storage<br/>audio files + history DB")]
        pipe["Processing pipeline<br/>(state machine)"]
        whisper["On-device Whisper<br/>(optional download)"]
        keys[("API keys<br/>encrypted with Android Keystore")]
        theme["Theme system<br/>(app + bubble)"]
        app["Bayan screens<br/>home cards, settings"]

        bubble --> rec
        rec -->|"audio saved every ~1 s"| store
        rec --> pipe
        pipe -->|"speech engine: on-device"| whisper
        pipe -->|"text + status"| store
        pipe -->|"insert text"| a11y
        pipe -->|"copy"| clip["Clipboard"]
        keys -.-> pipe
        theme -.-> bubble
        theme -.-> app
        store --> app
    end

    pipe -->|"audio, user's own free key"| stt["Groq Whisper / Gemini<br/>(cloud speech-to-text)"]
    pipe -->|"text only"| llm["Groq / Gemini LLM<br/>(cleanup, Hey bot)"]
    a11y --> target["Text box in any app<br/>(WhatsApp, Gmail...)"]
```

More diagrams (code layers, recording state machine) are in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Engineering highlights

For reviewers and anyone curious about the design decisions:

- **Reliability as the top requirement.** A write-ahead approach: the history entry is created and audio is streamed to disk in ~1 s chunks *before* any network call. Crash recovery, one automatic retry, unlimited manual retry, and tests that kill the app, cut the network and reboot mid-recording.
- **Pluggable AI providers (Strategy pattern).** Groq, Gemini, on-device Whisper (whisper.cpp) and future paid providers sit behind one interface. Speech-to-text and text cleanup are configured separately, including a hybrid mode where only text leaves the phone.
- **Privacy by architecture.** No backend at all: the phone talks directly to the provider the user picked, with keys encrypted by the Android Keystore and excluded from backups. History is stored only on the device.
- **Clean architecture, MVVM with one-way data flow,** Kotlin Multiplatform shared core so an iOS version can reuse the logic.
- **One theming system for everything.** Design tokens drive the app and the floating overlay; lint rules and screenshot tests block hard-coded colors.
- **Documented decisions.** Every requirement has an ID (O1–O48) and every decision is logged with its reason in the runbook.

## Tech stack (planned)

Kotlin · Kotlin Multiplatform · Jetpack Compose · Coroutines/Flow · Ktor · Room · DataStore · Koin · Android Keystore + Tink · WorkManager · whisper.cpp · GitHub Actions

## Roadmap

1. **Speech-to-text bake-off:** test Groq Whisper, Gemini and on-device Whisper on real English, Urdu and mixed recordings.
2. **Personal MVP:** floating bubble, crash-safe recording, text typed into WhatsApp.
3. **Friends release:** APK on GitHub Releases, setup wizard, settings, home screen.
4. **Later:** keyboard version, on-device mode polish, more languages, iOS.

## Documentation

| Document | What's inside |
|---|---|
| [docs/RUNBOOK.md](docs/RUNBOOK.md) | All objectives (O1–O48), features, settings, reliability rules, decisions log, open questions |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Diagrams, architecture and design patterns explained, tech stack, theming |
| [docs/PROGRESS.md](docs/PROGRESS.md) | What's done and what's next |
| [CLAUDE.md](CLAUDE.md) | Guide for AI coding agents working in this repository |
| [CONTRIBUTING.md](CONTRIBUTING.md) | How to contribute |

## Contributing

Contributions are welcome once development starts. Read [CONTRIBUTING.md](CONTRIBUTING.md) first. AI coding agents should start with [CLAUDE.md](CLAUDE.md).

## License

[GPL-3.0](LICENSE): free to use, study, change and share; changed versions must stay open source too.

---

Designed and built by [@aumohsin99](https://github.com/aumohsin99).
