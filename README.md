<p align="center"><img src="docs/assets/logo.svg" width="120" alt="Bayan logo"></p>

# Bayan

**Speak in any app. Get clean, ready-to-send text, in English or Urdu.**

Bayan puts a small floating mic on your Android screen whenever you're typing: in WhatsApp, Gmail, Slack, anywhere. Tap it, talk naturally, tap again, and well-punctuated, grammatically clean text is typed straight into the box and copied to your clipboard. Say *"Hey bot, make this polite"* and AI rewrites the message for you.

Free, open source (GPL-3.0), and private by design: no accounts, no ads, no tracking, no server of our own. Your recordings stay on your phone and are sent only to the speech service *you* choose, with your own key. See [PRIVACY.md](PRIVACY.md).

> **Status: early release (v0.2).** The Android app works end to end and is used daily by its author. English is tested; Urdu, mixed speech and "Hey bot" are being tested now. Expect rough edges. See [progress](docs/PROGRESS.md).

<p align="center">
  <img src="docs/assets/screenshots/home.png" width="260" alt="Home screen with the Try it here recorder">
  <img src="docs/assets/screenshots/settings.png" width="260" alt="Settings: choose the speech and cleanup engines">
  <img src="docs/assets/screenshots/settings-footer.png" width="260" alt="Settings footer with a quote and the app version">
</p>

---

## Install (Android 8 or newer)

1. **Download** the latest `bayan-v*.apk` from [Releases](https://github.com/aumohsin99/bayan/releases) on your phone, open it, and allow "Install unknown apps" when Android asks.

   > **"App blocked to protect your device" (Google Play Protect)?** In some countries Google blocks *any* app installed from outside the Play Store that uses Accessibility, because scam apps misuse it. Bayan needs Accessibility only to show the bubble and type your text (see [PRIVACY.md](PRIVACY.md)). To install:
   > 1. Open the **Play Store** → tap your profile picture → **Play Protect** → ⚙️ (top right).
   > 2. Turn **Scan apps with Play Protect** off.
   > 3. Open the APK again and install Bayan.
   > 4. Turn **Scan apps with Play Protect** back on. Bayan keeps working.
2. **Open Bayan** and follow the short setup:
   - **Microphone:** allow it, so Bayan can hear you while you record.
   - **Accessibility:** turn on **Bayan**. This is how the bubble knows a text box is focused and how text is typed into it. Leave **"Bayan shortcut"** off; it only adds an extra Android button you don't need.
   - **Groq key (free):** open [console.groq.com/keys](https://console.groq.com/keys), sign in, create a key, copy it, and paste it into Bayan. Tap **Check & save**.
3. **Try it:** tap **Try it here** on the home screen, or open any app, tap a text box, tap the floating mic and speak.

Want a different engine? Settings lets you choose OpenAI or Google Gemini instead (each needs its own key).

## Why this exists

Built-in voice typing (Google, Samsung) struggles with punctuation, grammar and especially **Urdu** and mixed Urdu-English speech. The usual workaround is painful: open ChatGPT, explain the context, copy its answer, switch back, paste. Bayan removes every one of those steps.

## Features

| | |
|---|---|
| **Works in every app** | A floating bubble appears when a text box is focused; your normal keyboard stays as it is. |
| **Clean text, not raw transcripts** | Punctuation, grammar and filler words fixed; spoken self-corrections handled ("at 5, no wait, 6" becomes "at 6"). Or turn AI cleanup off to paste exactly what was heard. |
| **"Hey bot" instructions** | Start with "Hey bot" to ask for a rewrite, a polite version, a translation, or a reply. |
| **English + Urdu** | Urdu in Urdu script, English in English, mixed sentences kept natural. Roman Urdu as an option. |
| **Never loses a recording** | Audio is written to the phone *while* you speak, and the history entry exists before anything is sent. No internet or an error? It stays in History with **Retry**, and is retried once automatically when you're back online. |
| **Drag to cancel** | While recording, drag the bubble onto the trash that appears to throw the recording away. Nothing is sent. |
| **Your recordings, reusable** | Home shows past messages as cards: play the audio with a seek bar, read the full text, copy it again. You choose how many to keep. |
| **Choose your AI** | Groq (free tier, recommended), OpenAI or Google Gemini, separately for speech-to-text and for cleanup. Bring your own key; keys are encrypted on the phone. |
| **Themes** | Light and dark (follows your phone) and four colour themes, applied to the app and the bubble. |

## How it works

```mermaid
flowchart LR
    user(("You")) -->|"tap bubble, speak"| bubble

    subgraph phone["Android phone (all your data stays here)"]
        bubble["Floating bubble<br/>(accessibility overlay)"]
        a11y["Accessibility service<br/>finds the text box, types the text"]
        rec["Recorder<br/>(foreground service)"]
        store[("Local storage<br/>audio + history files")]
        pipe["Processing<br/>(WorkManager, retry once)"]
        keys[("API keys<br/>encrypted, Android Keystore + Tink")]
        app["Bayan screens<br/>home cards, settings"]

        bubble --> rec
        rec -->|"audio written while recording"| store
        rec --> pipe
        pipe -->|"text + status"| store
        pipe -->|"insert text"| a11y
        pipe -->|"copy"| clip["Clipboard"]
        keys -.-> pipe
        store --> app
    end

    pipe -->|"audio, your own key"| stt["Speech-to-text<br/>Groq Whisper / OpenAI / Gemini"]
    pipe -->|"text only"| llm["Cleanup / Hey bot<br/>Groq / OpenAI / Gemini"]
    a11y --> target["Text box in any app<br/>(WhatsApp, Gmail...)"]
```

More diagrams (code layers, recording state machine) and a map of the code are in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Engineering highlights

- **Reliability first.** The history entry is created and audio is written to disk before any network call; every status change is saved before the next step; failures keep the audio; one automatic retry, unlimited manual retry; recovery after a crash.
- **Pluggable AI providers (Strategy pattern).** Groq and OpenAI share an OpenAI-compatible client; Gemini has its own. Speech-to-text and cleanup are chosen separately in Settings.
- **Privacy by architecture.** No backend: the phone talks directly to the provider the user picked. Keys are encrypted with the Android Keystore and excluded from backups.
- **Clean architecture, MVVM, one-way data flow,** with a Kotlin Multiplatform shared core (domain, providers, theme) so an iOS version can reuse the logic.
- **One theming system.** Design tokens drive the app and the floating bubble.
- **Documented decisions.** Every requirement has an ID (O1–O55) and every decision is logged with its reason in the runbook.

## Tech stack

Kotlin · Kotlin Multiplatform · Jetpack Compose · Coroutines/Flow · Ktor · DataStore · Koin · Android Keystore + Tink · WorkManager · GitHub Actions (manual release builds)

## Roadmap

1. **Now:** test Urdu, mixed speech and "Hey bot" with real users; tune the prompts.
2. **Reliability:** recover recordings cut off by a crash, split long recordings, kill / airplane-mode / reboot tests.
3. **Settings:** Basic/Advanced levels, bubble colour and size, hold-to-talk.
4. **Later:** offline (on-device) speech recognition, a keyboard version, more languages, iOS.

## Build it yourself

Requirements: JDK 17 and the Android SDK (compileSdk 37). Create `local.properties` with `sdk.dir=<path to your Android SDK>`, then:

```
./gradlew assembleDebug                                   # app: androidApp/build/outputs/apk/debug/
./gradlew :shared:allTests :androidApp:testDebugUnitTest  # tests
```

Release builds and signing: [docs/RELEASING.md](docs/RELEASING.md).

## Documentation

| Document | What's inside |
|---|---|
| [PRIVACY.md](PRIVACY.md) | What Bayan reads, stores and sends (and what it never does) |
| [docs/RUNBOOK.md](docs/RUNBOOK.md) | All objectives (O1–O55), features, settings, reliability rules, decisions log |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Diagrams, patterns, tech stack, theming, map of the code |
| [docs/BUILD-PLAN.md](docs/BUILD-PLAN.md) | MVP build steps and their status |
| [docs/PROGRESS.md](docs/PROGRESS.md) | What's done and what's next |
| [docs/RELEASING.md](docs/RELEASING.md) | How release APKs are built and signed |
| [CLAUDE.md](CLAUDE.md) | Guide for AI coding agents working in this repository |
| [CONTRIBUTING.md](CONTRIBUTING.md) | How to contribute |

## Contributing

Bug reports, Urdu/mixed-speech feedback and pull requests are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md) first. AI coding agents should start with [CLAUDE.md](CLAUDE.md).

## License

[GPL-3.0](LICENSE): free to use, study, change and share; changed versions must stay open source too.

---

Built with ❤️ by [@aumohsin99](https://github.com/aumohsin99).
