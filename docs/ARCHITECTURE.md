# Bayan: Architecture & Design Patterns (learning guide + choices)

> A plain-language guide to the main ways mobile apps are structured, and which ones Bayan uses.
> Status: **proposed**, to be confirmed before coding. Last updated: 2026-12-07.

---

## 0. Diagrams

### 0.1 System overview: how a voice message travels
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

### 0.2 Code layers and modules
```mermaid
flowchart TB
    subgraph ui["UI layer (androidApp)"]
        screens["Compose screens<br/>Home, Settings, Appearance, Setup wizard"]
        overlay["Floating bubble overlay"]
        services["Android services<br/>Accessibility, Recorder"]
        vm["ViewModels (MVVM, one-way data flow)"]
    end
    subgraph domain["Domain layer (shared, Kotlin Multiplatform)"]
        usecases["Use cases<br/>ProcessRecording, DetectHeyBot, TrimHistory, RecoverRecordings"]
        sm["Recording state machine"]
    end
    subgraph data["Data layer (shared)"]
        repos["Repositories<br/>History, Settings, Keys, Theme"]
        providers["AI provider plug-ins (Strategy)<br/>Groq, OpenAI, Gemini; on-device later"]
        local[("History files (JSON + audio), DataStore,<br/>Keystore + Tink")]
    end
    screens --> vm
    overlay --> vm
    services --> vm
    vm --> usecases
    usecases --> sm
    usecases --> repos
    usecases --> providers
    repos --> local
```

### 0.3 Recording state machine (nothing is ever lost)
```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> Recording: tap bubble
    Recording --> Saved: tap again (audio already on disk)
    Saved --> Transcribing
    Transcribing --> Formatting
    Formatting --> Review: review setting on
    Formatting --> Inserting: auto-insert (default)
    Review --> Inserting: confirm
    Inserting --> Done: typed + copied to clipboard
    Done --> Idle
    Transcribing --> Failed: no internet, bad key, limit
    Formatting --> Failed
    Failed --> Transcribing: Retry (unlimited) or one auto-retry
    Failed --> NotProcessed: Discard
    NotProcessed --> Transcribing: Process (from home screen)
    NotProcessed --> Idle
    Recording --> Recovered: crash or phone off
    Recovered --> Transcribing: on next start
```

---

## 1. The big picture: three levels of "design"

| Level | Question it answers | Example choices |
|-------|---------------------|-----------------|
| **1. Platform / framework** | What language and toolkit do we build with? | Native Kotlin, Kotlin Multiplatform, Flutter, React Native |
| **2. App architecture** | How is the whole app split into layers and modules? | Layered / Clean Architecture, modular by feature |
| **3. Presentation pattern** | How does each screen manage its data and user actions? | MVC, MVP, MVVM, MVI |
| + **Design patterns** | Small reusable solutions inside the code | Repository, Strategy, Dependency Injection, State machine, Observer |

---

## 2. Level 1: Framework (already decided)

| Option | Idea | Fit for Bayan |
|--------|------|-------------------|
| Native Kotlin (Android only) | Google's own language and tools | Great for Android, but iOS would be a rewrite |
| **Kotlin Multiplatform (KMP)** ✅ | Native Android code + shared Kotlin logic reusable on iOS | **Chosen**: our core (floating tile, Accessibility, recording) must be native anyway, and the logic can be shared later |
| Flutter / React Native | One UI codebase for both platforms | Little benefit: the hard parts need native code anyway |

---

## 3. Level 2: App architecture

### 3.1 Layered ("Clean") architecture ✅
Code is split into layers. Each layer only talks to the one below it, so parts can be changed without breaking others.

```
┌──────────────────────────────┐
│ UI layer                     │ Screens (Settings, History, Onboarding), floating tile
├──────────────────────────────┤
│ Domain layer                 │ The app's rules: "process a recording", "apply FIFO history limit",
│                              │ "detect 'Hey bot'", "choose script for Urdu/English"
├──────────────────────────────┤
│ Data layer                   │ Where data comes from / goes to: AI providers, local database,
│                              │ settings storage, audio files, encrypted API keys
└──────────────────────────────┘
```

- **Why:** swapping Groq for Gemini or on-device Whisper only touches the data layer; screens and rules don't change.
- This is what Google's official "Guide to app architecture" recommends.

### 3.2 Modules (how the project is cut into pieces)
| Option | Idea | Verdict |
|--------|------|---------|
| Single module | Everything in one project folder | Simple but gets messy as it grows |
| **A few modules** ✅ | Split by responsibility | Right size for us |
| Many micro-modules | Dozens of tiny modules | Overkill for a small team |

Proposed modules:
```
bayan/
├── androidApp/          Android entry: Accessibility service, floating tile, recorder, screens
├── shared/              Kotlin Multiplatform (reusable on iOS later)
│   ├── domain/          rules & use cases
│   ├── data/            history DB, settings, key storage interface
│   └── providers/       AI providers: Groq, OpenAI, Gemini (on-device later)
└── iosApp/              (later) iOS keyboard extension + app
```

---

## 4. Level 3: Presentation patterns (how a screen works)

| Pattern | How it works | Pros | Cons |
|---------|--------------|------|------|
| **MVC** (Model-View-Controller) | Controller sits between data and screen | Simple, old classic | On Android, the "controller" becomes a huge file |
| **MVP** (Model-View-Presenter) | Presenter tells the View exactly what to show | Testable | Lots of boilerplate; out of fashion |
| **MVVM** (Model-View-ViewModel) ✅ | ViewModel holds the screen's **state**; the screen just displays it and sends user actions back | Google's recommendation; survives screen rotation; works perfectly with Jetpack Compose | Needs discipline to keep state in one place |
| **MVI** (Model-View-Intent) | Like MVVM but every action is an explicit "intent" and the state is one single object | Very predictable, easy to debug | More code/ceremony |

**Choice: MVVM with unidirectional data flow (UDF)**, the MVI-flavoured MVVM Google recommends:
```
   user taps / speaks
          │  (event)
          ▼
     ViewModel ──► updates one State object ──► Screen redraws from State
          ▲                                         │
          └──────────────── next event ─────────────┘
```
Data flows one way only, so the screen can never get "out of sync".

---

## 5. Design patterns we'll use inside the code

| Pattern | Plain meaning | Where in Bayan |
|---------|---------------|--------------------|
| **Strategy / Adapter** ⭐ | Several interchangeable implementations behind one interface | `SpeechProvider` + `TextAiProvider` interfaces; Groq, Gemini, On-device, paid ones are plug-ins. Adding a provider = adding one class |
| **Repository** | One place that hides where data lives | `HistoryRepository` (DB + audio files, FIFO limit), `SettingsRepository`, `KeyRepository` |
| **State machine** | The app can only be in defined states, with allowed moves between them | Recording flow: `Idle → Recording → Saved → Transcribing → Formatting → (Review) → Inserting → Done`; any failure → `Failed (audio kept, retry)`; after a crash → `Recovered` |
| **Write-ahead / save-first** 🔴 | Save data to storage *before* doing anything risky with it | Audio streamed to disk in ~1 s chunks while recording; history entry created when recording starts (O36) |
| **Background job queue** | Work that must finish eventually, even after restarts | Android WorkManager retries failed transcriptions when internet returns |
| **Dependency Injection (DI)** | Parts receive what they need instead of creating it, so they're easy to swap and test | **Koin** (works with Kotlin Multiplatform) |
| **Observer (reactive streams)** | Parts "subscribe" to data and update automatically | Kotlin **Flow**: settings changes, history list, recording state |
| **Use case** | One class = one app action | `ProcessRecordingUseCase`, `DetectHeyBotUseCase`, `TrimHistoryUseCase` |
| **Service** | Long-running background part of Android | Accessibility service (detect text field, insert text) + foreground service (microphone) |

### Example: how one voice message flows through the design
```
Floating tile (UI) ─tap→ RecordingViewModel ─→ ProcessRecordingUseCase (domain)
   → SpeechProvider [Groq | Gemini | On-device]  (data, Strategy)
   → "Hey bot"? → TextAiProvider: format / follow instruction
   (audio already saved to disk + history entry created when recording started)
   → HistoryRepository.update(text, status=Done) → FIFO trim (completed items only, default 10)
   → Review screen (if enabled) → AccessibilityService inserts text → copy to clipboard (if enabled)
```

---

## 6. Proposed tech stack

| Need | Choice | Notes |
|------|--------|-------|
| Language | Kotlin | |
| Shared code | Kotlin Multiplatform | iOS later |
| UI | Jetpack Compose (Compose Multiplatform later) | Modern declarative UI |
| Async | Coroutines + Flow | |
| Networking | Ktor client | Works on Android + iOS |
| Local database | MVP: one JSON file + one audio file per recording, atomic writes (`FileRecordingRepository`); Room/SQLDelight later behind the same interface | History items |
| Settings | DataStore | |
| Background retries | WorkManager | Retry failed transcriptions (O36) |
| API keys | Android Keystore + Google Tink (encrypted), excluded from backups | Only sent to its own provider over HTTPS (O41) |
| DI | Koin | |
| On-device speech | whisper.cpp (via JNI) or sherpa-onnx | Optional provider |
| Tests | JUnit, Turbine (Flow), Compose UI tests | |
| CI | GitHub Actions | Build APK on every push; release APKs |

---

## 6b. Theming: one system for everything (O45–O48)

**Rule:** nothing in the app picks its own colors. Every screen, the floating bubble, cards, dialogs, notifications, widgets and any future feature reads colors and fonts from **one central theme**. Adding a new theme = adding one palette file; every part of the app follows automatically.

**How it's built:**
- `shared/theme/` holds **design tokens**: named roles, not raw colors: `background`, `surface`, `text`, `textMuted`, `primary`, `onPrimary`, `recording`, `onRecording`, `error`, `border`, `subtle`, plus bubble tokens (`bubbleFill`, `bubbleRing`, `bubbleShadow`).
- Each theme (Calm Teal, Midnight Blue, Ink & Saffron, Plum) supplies a **light and a dark** palette for the same roles.
- A `ThemeRepository` holds the user's choice (mode + theme) and exposes the active palette as a Flow. The app UI (Jetpack Compose `MaterialTheme` + our extended tokens) **and** the floating bubble (a separate overlay window) both observe it, so a change in Settings updates both instantly.
- Mode "Follow device" listens to Android's dark-mode setting.

**Bubble visibility:** solid `primary` fill + a contrasting ring (`bubbleRing`) + shadow, so it stands out on white chats, dark chats and photos alike. Every theme is checked for this.

**How the rule is enforced:**
- A lint check fails the build if a color/hex value is written anywhere outside `shared/theme/`.
- Screenshot tests render each screen and the bubble in **every theme × light/dark**; a new screen without them fails review.
- Pull-request checklist item: "Uses theme tokens only".

## 7. Summary of choices
- **Framework:** Kotlin Multiplatform (Android first).
- **Architecture:** Layered / Clean (UI → Domain → Data), a few modules.
- **Screens:** MVVM with unidirectional data flow.
- **Key patterns:** Strategy for AI providers, Repository, State machine for recording, Koin DI, Flow.
- **Theming:** central design tokens; every theme has light + dark; lint + screenshot tests ensure nothing bypasses it.

## 8. As built (MVP, December 2026)
How the code is laid out today. The plan above still applies; this section names the real pieces.

| Piece | Where | What it does |
|---|---|---|
| Domain models and ports | `shared/.../domain/Models.kt`, `Ports.kt` | `Recording`, `AppSettings`, `ProviderId`, `LanguageHint`; interfaces `SpeechToTextProvider`, `TextCleanupProvider`, `ApiKeyStore`, `KeyValidator`, `SettingsRepository`, `RecordingRepository`, `TextSink` |
| Processing | `shared/.../domain/usecase/ProcessRecordingUseCase.kt` | Reads settings → speech-to-text with the chosen engine → (optional) cleanup → saves → delivers (insert / clipboard per settings). Saves state before and after every network step (O36) |
| History limit | `shared/.../domain/usecase/HistoryLimit.kt` | FIFO pruning that never removes recordings still in progress or waiting to retry |
| Providers (Strategy) | `shared/.../data/openai/` (OpenAI-compatible base, used by Groq and OpenAI), `data/groq/`, `data/gemini/` | One class per engine and step; `ProviderRegistry` picks by `ProviderId`; `MultiKeyValidator` checks keys for all three |
| Prompts | `shared/.../data/prompts/Prompts.kt` | Dictate and "Hey bot" Instruction prompts; `systemPrompt(mode, options)` adds language / Roman Urdu |
| Theme | `shared/.../theme/` | Tokens for 4 themes × light/dark; `ThemeRepository` |
| Recording | `androidApp/.../recording/` | Foreground `RecorderService` (audio straight to disk), `ProcessRecordingWorker` (WorkManager, one automatic retry), `RecoveryManager` (after a crash) |
| Storage | `androidApp/.../data/` | `FileRecordingRepository` (atomic JSON + .m4a), `DataStoreSettingsRepository`, `QuoteService` (ZenQuotes, Settings footer only) |
| Keys | `androidApp/.../security/` | `TinkApiKeyStore`: AES-256-GCM, master key in Android Keystore, excluded from backup |
| Bubble and insertion | `androidApp/.../accessibility/`, `overlay/` | Accessibility service shows the bubble on text-field focus, drag-to-trash cancel, inserts at the cursor / copies (`TextInserter`) |
| Screens | `androidApp/.../ui/` | Home (Try-it recorder, cards with player), Settings, Setup wizard; Koin modules in `di/AppModule.kt`, `ui/UiModule.kt`, `security/SecurityModule.kt` |
| Build and release | `.github/workflows/release.yml`, `docs/RELEASING.md` | One manual "Release APK" workflow; nothing runs automatically |
