# Bayan — Runbook (Objectives & Architecture)

> The single source of truth for **what** we are building and **how**.
> Status: **Requirements gathering**. No code yet.
> Last updated: 2026-12-07 (after VN23)

---

## 1. Core Objectives (never forget)

**Vision in one line:** From any app on the phone (WhatsApp etc.), tap a mic button wherever a keyboard opens, speak, and get accurate AI-written text pasted straight into that text field. No more going back and forth with ChatGPT.

| # | Objective | Source |
|---|-----------|--------|
| O1 | Android first | VN1 |
| O2 | Can be extended to iOS later without a rewrite | VN1 |
| O3 | **Name: "Bayan"** (بیان, Urdu for "expression, statement"). Was the working name "Voice App" | VN2, VN25 |
| O4 | A mic button appears **on top of other apps whenever a keyboard/text field is open** | VN2 |
| O5 | Tap → record voice → send to an **AI model** → text comes back | VN2 |
| O6 | The text is **pasted automatically** into the text field that is open | VN2 |
| O7 | Much better quality than Google/Samsung voice typing (proper pronunciation, punctuation, spelling) | VN2 |
| O8 | Replaces the "explain context to ChatGPT → copy reply → paste back" routine | VN2 |
| O9 | Languages: **English + Urdu minimum**; built so more languages can be added | VN2 |
| O10 | Personal use first, **other users later** → must be scalable and reliable | VN2 |
| O11 | **Primary purpose: write what the user says, properly formatted** (punctuation, commas, grammar fixed). Default = as-is | VN3 |
| O12 | If the user gives the AI an instruction while speaking ("hey AI, instead do this…"), the AI follows it: rewrites, composes or researches | VN3 |
| O13 | Output script follows the language: English → English, Urdu → **Urdu script**. Roman Urdu **only when explicitly asked** | VN3 |
| O14 | The app does **not** read chats or screen content. Out of scope | VN3 |
| O15 | "Review before inserting" is a **user setting** (on/off) | VN3 |
| O16 | **Auto-insert confirmed:** text goes into the open text field automatically | Follow-up |
| O17 | Instruction mode is triggered by saying **"Hey bot"** | Follow-up |
| O18 | The app has a **Settings screen** where users configure behaviour themselves | VN4 |
| O19 | **Auto-insert is the default**; users can switch on "review before inserting" | VN4 |
| O20 | **History:** by default the app stores **both the voice recording and its transcription** | VN4 |
| O21 | **How many** recordings and transcripts are kept is **configurable by the user** | VN4 |
| O22 | History works as a **queue (FIFO)**: limit = 5 → the 6th item deletes the oldest | VN5 |
| O23 | Both the **voice recording and the transcript can be copied/shared** from the app | VN5 |
| O24 | **Mixed speech:** English words stay in English letters, Urdu words in Urdu script; language switches can go on a new line for readability | VN6 |
| O25 | **Floating bubble is the main experience**; keyboard version as an extra option (build both, bubble first) | VN6 |
| O26 | **Build first, monetize never/maybe later.** Audience: me + a few friends | VN7 |
| O27 | **Open source**, free, no paywall, no gatekeeping | VN7 |
| O28 | Prefer **free tools/services** for the AI part | VN7 |
| O29 | Recording gesture is a setting: **tap to start/tap to stop** or **hold to talk** | VN9 |
| O30 | License: **GPL-3.0** (copies must stay open source) | VN10 |
| O31 | **Bring your own key** confirmed: each user/friend uses their own free key | VN10 |
| O32 | Cloud vs on-device (offline) AI is a **user option** in Settings | VN10 |
| O33 | Default history size: **10** | VN10 |
| O34 | **No cloud** for user data: no backup/sync, no accounts. History stays on the phone only | VN10 |
| O35 | **Every Settings option shows its pros and cons** in plain language ("What happens if I choose this?"), e.g. privacy, cost, speed, accuracy, limits | VN11 |
| O36 | 🔴 **NEVER lose a voice recording.** Whatever happens (app crash, no internet, AI error, phone switched off, battery dies), the audio recorded so far is saved and can be transcribed later. **Top-priority requirement** | VN12 |
| O37 | Setting: **copy the latest transcript to the clipboard** (on/off), in addition to inserting it | VN12 |
| O38 | **Simple by default, powerful when wanted.** Setup is easy for non-technical people (out of the box: bubble → tap → record → text typed at the cursor + copied to clipboard). Advanced users can configure and experiment with everything (speech engine, cleanup, providers, models…) inside the app | VN15 |
| O39 | **On-device Whisper models are not shipped inside the app.** They are downloaded only if the user chooses on-device speech, with size, speed and accuracy shown before download; can be deleted anytime | VN16 |
| O40 | **On-device model is plug and play:** tap Download → the app downloads, verifies, loads and switches to it automatically. **No further setup** by the user | VN17 |
| O41 | **API keys stored securely on the phone only:** encrypted with the Android Keystore, excluded from backups, never logged or shown in full, sent only to the chosen provider over HTTPS. Key setup must be quick and guided | VN18 |
| O42 | **Light and dark mode.** By default the app **follows the device theme**. A **sun/moon button** in the top corner of the app switches light ↔ dark with one tap (sun shown in dark mode, moon in light mode). Settings › Theme: Follow device / Light / Dark | VN19 |
| O43 | **Failure UX on the bubble:** if processing fails, the bubble shows a **red "!"**. Tapping it shows the reason and two choices: **Retry** (unlimited, as many times as the user wants) or **Discard** (stop processing; the bubble is ready for a new recording). A discarded recording is **kept in History as "Not processed"** with a **Process** button for later | VN20 |
| O44 | **Home screen = your recordings.** Opening Bayan shows every saved recording (up to the history limit) as a **card**: the **voice recording with a player** on top, the **full transcription** below it, and a **Copy** button. Purpose: reuse any past message in any app, even after the original chat is deleted | VN21 |
| O45 | **Default theme: Calm Teal** (Option A). More color themes available: **Calm Teal, Midnight Blue, Ink & Saffron, Plum** (list can grow) | VN23 |
| O46 | **Settings › Appearance** (one place) configures **both the app and the floating bubble**: Mode (Follow device / Light / Dark), Color theme picker with a **live preview in light and dark side by side**, and bubble options (color: same as theme or its own; size) | VN23 |
| O47 | The **floating bubble follows the same mode and theme** as the app (device theme by default) and must **always stand out** on any app's background, light or dark | VN23 |
| O48 | **Everything uses the theme system.** Every screen, the bubble, cards, dialogs, notifications and any future feature must take its colors/fonts from the central theme, never hard-coded. Enforced in code (see ARCHITECTURE.md §6b) | VN23 |
| O49 | **Try it in the app.** The Home screen has a "Try it here" recorder at the top (mic button, live timer, Cancel), so people can test speech → clean text without leaving Bayan. The result appears as the newest card and is copied to the clipboard | VN26 |
| O50 | **Choose the AI services.** Settings lets the user pick the speech-to-text engine and the text-cleanup engine separately (Groq, OpenAI, Google Gemini), turn AI cleanup off (paste exactly what was heard), and enter a key per service with a "Get a key" link | VN26 |
| O51 | **Proper audio player** on every card: play/pause, a progress bar that fills as it plays and can be dragged to seek, elapsed / total time; one recording plays at a time | VN26 |
| O52 | **Status label only when it matters:** no "Done" label (visible text = done); show a label only for Saved, Processing or Not processed (error) | VN26 |
| O53 | **Drag to cancel:** while recording, dragging the bubble shows a trash target at the bottom of the screen; dropping it there discards the recording (nothing is sent to AI). Dropping elsewhere keeps recording. Replaces long-press cancel | VN26 |
| O54 | **Settings footer:** an English quote fetched online (ZenQuotes, no key; hidden when offline; nothing bundled in the app), a divider, the app version, and "Built with ❤️ by Mohsin" linking to the GitHub repo | VN26 |
| O55 | **History size in Settings** (5–50, step 5); older recordings beyond it are removed automatically (FIFO, never items still waiting to retry, O36) | VN26 |

### The problem today (user story)
1. Someone messages me on WhatsApp.
2. I open ChatGPT, explain who I'm talking to and what I want to say.
3. ChatGPT writes the reply; I copy it, switch back and paste it.
4. Built-in voice typing is too poor to skip this.

**With Bayan:** in WhatsApp → tap the floating mic → speak → polished text appears in the box → send.

## 2. Modes (confirmed in VN3)
One mic button. The AI decides the mode from what was said; the user never has to pick it.

| Mode | When | What happens | Example |
|------|------|--------------|---------|
| **Dictate (default)** | Normal speech | Text exactly as spoken, cleaned up: punctuation, commas, grammar, fillers ("umm") removed. No change in meaning | Said: "haan main kal paanch baje aa jaunga" → "ہاں، میں کل پانچ بجے آ جاؤں گا۔" |
| **Instruction** | User starts with **"Hey bot"** ("Hey bot, write this more formally", "Hey bot, find out … and reply") | AI follows the instruction: rewrite, compose, translate, or do a little research, then writes the message | "Hey bot, tell him politely I can't come today and suggest Friday" → full polite message |

- ❌ No reading of chats or the screen (O14).
- Research needs an LLM with web search. Only used in Instruction mode.
- Trigger = **"Hey bot"** (confirmed). Without it → always Dictate.
- Open: must "Hey bot" be at the start, or can it appear anywhere ("…, hey bot make it formal")? Proposed: anywhere, applied to the whole message.
- Possible pitfall: speech-to-text may mishear it as "hey bought" / "a bot"; the LLM step should tolerate near-matches.

### Settings screen (confirmed VN4)
| Setting | Options | Default |
|---------|---------|---------|
| Insert behaviour | Type into the text box On / Off (review-before-insert later) | **On** |
| Recording gesture | Tap to start, tap to stop / Hold to talk | _proposed: Tap/tap_ |
| Copy to clipboard | Also copy the latest transcript to the clipboard: On / Off (O37) | **On** |
| Auto-retry failed transcriptions | Retry automatically **once** when internet returns: On / Off (O36) | **On** (1 automatic try max; manual Retry stays unlimited) |
| Save history | On / Off | **On** (audio + text) |
| What to save | Audio + transcript / Transcript only | **Audio + transcript** |
| History size | 5–50 in steps of 5 for the MVP (O55). **FIFO queue:** a new item beyond the limit deletes the oldest | **10** |
| Speech-to-text engine | Groq (free tier) / OpenAI (paid) / Google Gemini (free tier); on-device later (O50) | **Groq** |
| Text cleanup | AI cleanup On / Off, and its engine: Groq / OpenAI / Gemini (O50) | **On, Groq** |
| API key | Per provider, stored encrypted on the phone | — |
| Theme | Follow device / Light / Dark (also the sun/moon button on screen) | **Follow device** |
| Color theme (app + bubble) | Calm Teal / Midnight Blue / Ink & Saffron / Plum, with light + dark preview | **Calm Teal** |
| Bubble color | Same as theme / pick its own | **Same as theme** |
| Bubble size | Small / Medium / Large | **Medium** |
| Language | Auto-detect / English / Urdu | Auto-detect |
| Roman Urdu output | On / Off | Off |
| Clear history | Button | — |

### Pros & cons shown in Settings (O35, draft wording)
Each option gets a short info card. Draft for the AI provider choice:

| Option | 👍 Pros | 👎 Cons / what to know |
|--------|---------|------------------------|
| **Groq (free key)** | Free; very fast; Whisper large-v3 handles Urdu well | Your audio is sent to Groq's servers (needs internet); free limits (~2,000 messages/day); free terms can change |
| **Google Gemini (free key)** | Free; good quality; one step from voice to finished text | ⚠️ On the free tier, Google **may use your data to improve its products**; daily limits; needs internet |
| **On-device Whisper (offline)** | 🔒 Most private: nothing leaves the phone; works offline; no key, no limits | Slower; uses battery and storage (75 MB–1.5 GB download); Urdu accuracy likely lower on small models (to be tested); no web research for "Hey bot" |
| **Paid providers (later)** | Best accuracy; data not used for training (per provider terms) | Costs money per use; needs a paid account |

The same treatment applies to the other settings, e.g.:
- **Auto-insert vs Review:** faster vs a chance to check text first.
- **Tap vs Hold:** hands-free for long messages vs quick, no accidental long recordings.
- **History size:** more items = more storage used by audio.
- **Save audio:** replay/share later vs less storage and more privacy.
- **Copy to clipboard:** 👍 a backup copy you can paste anywhere, even if inserting fails. 👎 replaces whatever you had copied before; other apps (e.g. your keyboard's clipboard history) can see it; Android shows a small "copied" popup.

### Home screen = History (VN4, VN21 / O44)
Opening the app lands here. It lists the saved recordings, newest first, up to the history limit (default 10).

**Each card, top to bottom:**
1. Date/time, duration, and a label if needed ("Hey bot", "Not processed").
2. **Voice player:** play/pause button, waveform, length.
3. **Full transcription**, never cut short (Urdu in Urdu script, right-to-left).
4. **Copy text** button (shows "Copied" for a moment), plus a ⋯ menu: share/copy audio, process again, delete.
- "Not processed" cards show "No text yet" and a **Process** button instead of Copy.
- Header: app name, count ("4 of 10 recordings"), sun/moon theme button, Settings button.
- Use case: a message sent on WhatsApp can be copied again later and pasted anywhere, even if that chat was deleted.

**Earlier detail (VN4):**
- List of past items: date/time, transcript, play the original recording.
- For each item: **copy text**, **copy/share the voice recording** (as an audio file, e.g. to WhatsApp, Drive), insert again, delete.
- Lowering the limit (e.g. 50 → 5) deletes the oldest extra items straight away; the app asks to confirm first.
- For "Hey bot" items, keep both what was said (raw transcript) and the final AI-written message.

## 2c. Simple by default, powerful when wanted (O38, VN15)

### Out-of-the-box behaviour (no settings touched)
Bubble appears when typing → tap → recording → tap again → text is **typed at the cursor** and **copied to the clipboard**. That's it.

### First-time setup: a short guided wizard
1. Welcome: what the app does, in one screen.
2. Allow microphone.
3. Allow "display over other apps" + Accessibility, with plain-language explanation of why (see §4b disclosure) and buttons that open the right Android screens.
4. Get a free Groq key: step-by-step guide with screenshots, a button that opens the Groq site, and a **Paste** button. Key is checked immediately ("✅ Key works").
5. Try it: a test text box to record a first message.
- Goal: **a non-technical person finishes setup in about 3 minutes** without help.
- Every step can be skipped and finished later; the app explains what won't work until then.

### Settings in two levels
| Level | Shown by default? | Contains |
|-------|-------------------|----------|
| **Basic** | Yes | Theme, language, insert behaviour (auto/review), recording gesture, copy to clipboard, history size, API key |
| **Advanced** | Behind "Show advanced settings" | Speech engine (cloud / on-device / Android built-in), cleanup (Groq / Gemini / off), provider & model choice, on-device model size, "Hey bot" trigger words, prompt tweaks, chunk size for long recordings, auto-retry, debug info (timings, which engine was used) |

- **Presets** for one-tap configuration: **Recommended** (default), **Most private** (on-device, nothing leaves the phone), **Fastest**, **Best accuracy**.
- **"Reset to recommended"** button, so experimenting is never risky.
- Every option keeps its pros/cons card (O35).

## 2b. Reliability: never lose a recording (O36, VN12) 🔴

**Rule:** once you start speaking, your audio is safe. A failed transcription is never allowed to take the recording with it.

### How we guarantee it
1. **Write to storage while recording, not at the end.** Audio is saved to the phone's storage continuously in small pieces (every ~1 second) and flushed to disk. If anything dies mid-recording, everything up to that moment is already saved.
2. **Create the history entry first.** The moment recording starts, an entry is created with status **"Recording"**. It is updated as it moves along: Recording → Saved → Transcribing → Done (or Failed).
3. **Keep recording in the background.** A foreground service (with the usual notification) so Android doesn't kill the recording if you switch apps or the screen turns off.
4. **Phone shutting down / battery about to die.** The app listens for Android's "shutting down" and "battery low" signals and closes the audio file properly. On a sudden power cut with no warning, at most the last ~1 second may be lost; everything before it is on disk.
5. **Recovery on next start.** When the app (or phone) starts again, it scans for unfinished recordings, repairs the audio file and shows them as **"Recovered, not transcribed yet"** with a **Transcribe** button.
6. **Transcription failures keep the audio.** No internet, provider down, key invalid, daily limit hit → status **Failed**, audio kept. **Automatic retry when internet comes back is on by default, but only one automatic attempt per recording** (VN22). If that one try fails too, the bubble keeps its red "!" and the user decides: Retry (unlimited, manual) or Discard.

### What the user sees when something fails (O43, VN20)
1. The bubble turns into a **red "!"** (white bubble, red ring), clearly different from the solid orange "recording" bubble.
2. **Tap it** → a small card next to the bubble: the reason in plain words ("No internet connection. Your 0:42 recording is saved.") and two buttons:
   - **Retry**: process the same recording again. Unlimited: works every time it's tapped; while retrying the bubble shows dots.
   - **Discard**: stop processing. The bubble goes back to normal, ready for a new recording. The recording is **not deleted**: it stays in History as **"Not processed"** with a **Process** button.
3. If the reason needs a fix (invalid key, daily limit reached), the card also shows a **Fix** button (e.g. "Update key") so Retry isn't a pointless loop (confirmed VN22).
4. **History screen:** "Not processed" items show a badge and a **Process** button; processing later works exactly like a normal recording (text is copied to the clipboard, since the original text box is gone).
5. **If the one automatic retry succeeds** before the user taps anything: the text is typed into the same text box if it's still open; otherwise it's copied to the clipboard and a notification says "Your message is ready" (decided VN22).
7. **Long recordings work.** A 5-minute (or longer) recording is split into chunks for the AI provider if it is above the provider's file-size limit, then the text is joined back together.
8. **History limit and unfinished work.** Items still **waiting to be retried** (Failed/Recovered) are never removed by the FIFO limit. Once the user taps **Discard**, the item becomes **"Not processed"**: it stays in History with a **Process** button and counts toward the limit like any other item, so it is removed when the limit pushes it out (VN20).
9. **Insert fails? Text is still safe.** If the text field closed or insertion failed, the transcript stays in History (and on the clipboard if O37 is on).

### Testing it (must pass before release)
- Kill the app mid-recording → audio recovered.
- Airplane mode during transcription → Failed + Retry works.
- Reboot the phone mid-recording → audio recovered.
- 5- and 10-minute recordings transcribe fully.
- Fill history past the limit while an item is Failed → Failed item is kept.

## 3. Architecture (draft)

### 3.1 How the mic appears over other apps (Android)
| Approach | How | Pros | Cons |
|----------|-----|------|------|
| **A. Floating bubble + Accessibility Service** | Accessibility notices when a text field is focused → show a floating mic bubble (overlay permission) → insert text directly into the field | Works with *any* keyboard; exactly the experience described | Google Play is strict about Accessibility use for non-disability features (needs a declaration, may be rejected); user must grant two special permissions |
| **B. Custom keyboard (IME) with a big mic key** | Bayan is a keyboard the user switches to | Official, Play-friendly, text insertion is reliable, same idea works on iOS | User has to switch keyboards (or use it as main keyboard) |
| **C. Both** — **chosen (VN6)** | **Bubble first** (main experience). Keyboard added later as an option; also the fallback if Play Store rejects the bubble's Accessibility use, and the base for iOS | Covers both phases | More work |

### 3.2 iOS reality check ⚠️
- iOS does **not** allow floating bubbles over other apps or Accessibility-style text insertion.
- The only route is a **custom keyboard extension**, and keyboard extensions **cannot use the microphone**. The usual workaround: the mic key briefly opens the main Bayan to record, then you swipe back and the text is inserted.
- So: the iOS version will be a keyboard-based experience, not identical to Android. This is why approach B matters long term.

### 3.3 Framework — revised recommendation
Since the core is deeply native (overlay, accessibility, keyboard), a generic cross-platform UI framework would not help much.
- **Recommended: Kotlin + Kotlin Multiplatform (KMP).**
  - Android overlay/keyboard/accessibility in native Kotlin.
  - Shared logic (API client, settings, history, language handling) in KMP, which can be reused on iOS.
  - iOS keyboard extension in Swift later, calling the shared KMP code.
  - Settings/onboarding screens: Jetpack Compose (Compose Multiplatform can share them with iOS).
- Flutter / React Native would still need large native parts for the core feature → not worth it here.

### 3.4 Speech + AI pipeline
```
Mic → record audio (on device) → upload to backend
     → Speech-to-text (STT) model
     → LLM step: Dictate = format/punctuate/fix grammar only;
                 Instruction = follow the user's instruction (optional web search)
     → text back to phone → inserted into the text field
```
- **STT candidates (must handle Urdu, English and mixed Urdu-English):** free first (VN7): Groq Whisper large-v3, Gemini, on-device Whisper. Paid optional: OpenAI, ElevenLabs, Deepgram. → Run a test with real voice samples before choosing.
- **LLM for polishing/composing:** free open models on Groq / Gemini free by default; Claude / GPT optional — pluggable.
- Keep the providers swappable behind one interface (no lock-in; easy to add languages).
- Target: under ~2–3 seconds from end of speech to text appearing.

### 3.4b Hybrid option: speech-to-text on the phone, text cleanup in the cloud (VN14)
- **Fact check:** speech-to-text is **not deterministic**. All good modern speech recognition (Whisper, Google's, Samsung's) is itself an AI model that *guesses* the most likely words. Older non-AI methods were much worse and have no usable Urdu.
- **But the idea is valid:** run the speech AI **on the phone** and send only the **text** to a cloud LLM for punctuation and grammar.

| Pipeline | Calls to cloud | What leaves the phone | Accuracy (Urdu) | Speed | Works offline? |
|----------|----------------|-----------------------|-----------------|-------|----------------|
| A. Cloud STT + cloud cleanup (current default) | 2 | Audio + text | Best (Whisper large-v3) | ~1–3 s | No |
| **B. On-device STT + cloud cleanup** (hybrid) | 1 (text only, tiny) | Text only | Lower (phone-sized Whisper); LLM fixes grammar but **can't fix wrongly heard words** | Slower on long recordings; uses battery | Transcript yes; cleanup when online |
| C. On-device STT, no cleanup | 0 | Nothing | Lowest | Slower | Fully |
| D. Android's built-in recognizer + cloud cleanup | 1 | Audio goes to Google (unless on-device language pack) + text | The quality the user dislikes, though cleanup helps | Fast | Partly |

- "Python libraries" for speech (e.g. SpeechRecognition) are only wrappers around these same engines, and Python doesn't run well inside Android apps. On Android we'd use **whisper.cpp** or **sherpa-onnx** (C++ engines running Whisper models).
- **Plan:** offer it as a setting: **Speech engine** (Groq cloud / On-device Whisper / Android built-in) × **Cleanup** (Groq LLM / Gemini / Off). Each with pros/cons (O35).
- **Extra savings regardless of engine:** Whisper already adds basic punctuation, so cleanup can be **skipped for short simple messages** or turned off; "Hey bot" is detected locally in the transcript, so an LLM is only asked when needed.
- **Decision rule:** the bake-off (Phase 0) compares on-device Whisper small/medium vs Groq large-v3 on real Urdu/English/mixed samples. If on-device quality is close enough, make B the default.

### 3.4c On-device Whisper: size, speed, packaging (VN16)
- **Whisper is one open-source model that can run in two places:** remotely (Groq runs it on their servers) or locally (whisper.cpp runs it on the phone). Same model family, different location.
- **The engine is small; the model files are big.** whisper.cpp engine ≈ a few MB. Models (whisper.cpp format; "quantized" = compressed versions with small quality loss):

| Model | Download size | Urdu quality (expected) | Speed on phone (rough estimate, to be measured) |
|-------|---------------|-------------------------|--------------------------------------------------|
| tiny | ~75 MB (~30–40 MB compressed) | Poor | Faster than real time |
| base | ~140 MB (~60 MB compressed) | Weak | Faster than real time |
| small | ~465 MB (~190 MB compressed) | OK | Around real time on newer phones (1 min audio ≈ 15–60 s) |
| medium | ~1.5 GB (~500 MB compressed) | Good | Slower than real time; heavy |
| large-v3-turbo | ~1.6 GB (~550 MB compressed) | Good (close to large) | Slow on most phones; flagships only |
| large-v3 (what Groq runs) | ~3 GB | Best | Too slow/heavy for phones |

- Numbers are estimates: real speed and battery use will be measured in the bake-off on actual phones.
- **Packaging decision:** the app ships **without** any Whisper model (app stays small, roughly 15–30 MB). When a user picks on-device speech (Advanced settings or the "Most private" preset):
  1. Show model options with size, expected Urdu quality and speed (pros/cons card, O35).
  2. Download (Wi-Fi only by default), show progress, verify the file.
  3. **Plug and play (O40):** when the download finishes the app verifies the file, loads it and switches the speech engine to on-device by itself; a message confirms "✅ On-device speech is ready". No file picking, no paths, no extra steps.
  4. Use it offline from then on; a **Delete model** button frees the space (the app then switches back to the cloud engine, or asks if no key is set).
  5. Self-healing: if the model file goes missing or is damaged, the app notices, falls back safely (recording is still saved, O36) and offers to re-download.
  6. Before downloading, the app checks free storage and warns if the phone is likely too slow for the chosen size.
- Note: on-device covers **speech → text** only. Text cleanup still uses the cloud key unless cleanup is off (the "Most private" preset turns it off). An on-device cleanup model could be a later experiment.
- Default users (Groq) never download anything extra.

### 3.4d Getting and storing API keys (O41, VN18)

**Getting a key** (steps as of Dec 2026; re-check when writing the in-app guide):

| | Groq | Google Gemini (AI Studio) |
|---|---|---|
| Steps | 1. Open console.groq.com → 2. Sign in (Google, GitHub or email) → 3. "API Keys" → 4. "Create API Key", give it a name → 5. Copy (shown only once) → paste in Bayan | 1. Open aistudio.google.com → 2. Sign in with a Google account → 3. Accept terms → 4. "Get API key" → "Create API key" (a Google Cloud project is created for you) → 5. Copy → paste in Bayan |
| Tech-savvy user | ~1–2 min | ~1–2 min |
| Non-technical user (with our guide) | ~3–5 min | ~3–7 min |
| Card needed? | No | No (free tier); availability varies by country |

**Making it easier in the app:**
- "Get my free key" button opens the right page directly.
- When the user comes back, the app notices a key on the clipboard: "Use the key you just copied?" → one tap. The app then clears it from the clipboard.
- The key is tested immediately: "✅ Key works" or a plain-language error.
- Step-by-step screenshots in the guide; a short video later.
- Advice shown: keep the account **free, with no billing attached**, so a leaked key can never cost money.

**Storing the key securely:**
| Measure | What it means |
|---------|---------------|
| **Android Keystore** encryption | The key is encrypted with a secret held in the phone's secure hardware chip. The encrypted key sits in the app's private storage; without that hardware secret it's unreadable (implemented with Google Tink + Keystore) |
| App-private storage | Other apps can't access Bayan's files |
| **Excluded from backups** | Not included in Android/Google backups or device transfers (fits "no cloud", O34) |
| Never shown in full | Settings shows only `gsk_••••••3f2a`; "Replace" and "Delete" buttons |
| Never logged / exported | Not in logs, crash reports, debug info or history exports |
| Sent only to its provider | Only over HTTPS to Groq/Google, nowhere else; no server of ours |

- **What it doesn't protect against:** a rooted or malware-infected phone. If a phone is lost or a key leaks: delete the key in the Groq/Google console and create a new one (the app's guide explains how).

### 3.5 Backend
> **Updated VN7:** no backend for now — BYOK, phone talks to the AI provider directly (§5.3). The text below applies only if we later run a shared service.

- **Why a backend (future):** API keys must never be stored in the app; it lets us add users, limits and billing later.
- Light/serverless to start: e.g. Supabase or Firebase (auth + DB) + a serverless function that calls STT/LLM.
- Later: user accounts, usage quotas, subscription billing, monitoring, rate limiting.
- **Privacy:** the server does **not** keep audio; it is deleted right after transcription. History (audio + text, O20) is stored **on the phone only** (local database + app-private files), so the user controls it. A clear privacy policy is needed before other users join.
- **No cloud backup/sync, no accounts (VN10).** History lives only on the phone.

### 3.6 App layers (Android)
> Detailed patterns and the learning guide are in [ARCHITECTURE.md](ARCHITECTURE.md) (VN11).

```
Overlay bubble / Keyboard (IME) / Accessibility service   ← entry points
            ↓
Recorder + insertion service
            ↓
Shared core (KMP): API client, settings, history (local DB + audio files), languages
            ↓
AI provider (Groq / Gemini / on-device / paid) — called directly with user's own key
```

## 4. Language support (confirmed in VN3)
- v1: English, Urdu. More languages later via config, not code changes.
- English speech → English text. Urdu speech → **Urdu script (اردو)**.
- Roman Urdu only when explicitly asked (spoken instruction or a setting).
- Translation (e.g. speak Urdu, get English) only via Instruction mode ("Hey bot, write this in English").
- **Mixed sentences (VN6):** English words stay in English letters, Urdu words in Urdu script.
  - Example: "kal meeting office mein hai" → "کل meeting office میں ہے۔"
  - When a longer part switches language (a full English sentence inside Urdu), start it on a **new line**. Urdu runs right-to-left and English left-to-right, so mixing long stretches on one line displays badly.
  - To confirm: short English words stay inline (as in the example), and only full sentences go on a new line?
- If Roman Urdu is requested, the whole message is Roman Urdu + English.

## 4b. Reference apps (inspiration, VN8)

### 4b.1 doodoo
Play Store: com.zaynikhlaq.dodostt. Updated Nov 30, 2026; 10+ downloads. Its listing describes almost exactly our core idea, which proves the approach works.

**What it does (from its listing):**
- "A button, not a keyboard": keeps your normal keyboard and floats a **small tile** on the screen.
- **Tap → talk → tap again** → the text is typed where the cursor is.
- Tile can be **dragged up/down either screen edge**.
- Speech-to-text: **Whisper large-v3 via Groq**, or **Soniox real-time** (text ready almost as you finish speaking).
- **Bring your own API key**; no account, no ads, no analytics.
- Uses Android **Accessibility only** to show the button while typing and to type the text. Doesn't read what you type, keeps no screen content.
- It is **on the Play Store** with this Accessibility use → a Play release of our bubble is realistic (with the same clear declaration).

**Confirms our choices:** floating bubble + Accessibility (O4, O25), Groq Whisper default (§5.1), BYOK, no backend (§5.2–5.3).

**What we take as ideas:**
- Small, draggable **edge tile** that appears only while a text field is focused.
- **Tap to start / tap to stop** recording (maybe also hold-to-talk as an option).
- Add **Soniox** as an optional provider (real-time, strong Urdu claims; paid, needs own key).
- A short, honest privacy statement on the Accessibility permission screen.

**What Bayan adds on top:**
| Bayan feature | doodoo (per listing) |
|-------------------|----------------------|
| AI formatting: punctuation, grammar, filler removal (O11) | Raw transcript |
| "Hey bot" instructions: rewrite / compose / research (O12, O17) | — |
| Urdu-script rules, mixed-language handling, Roman Urdu on request (O13, O24) | Not mentioned |
| History with audio + transcript, FIFO size, copy/share (O20–O23) | Keeps no record |
| Review-before-insert option (O19) | — |
| Open source (O27) | Not stated |

_Inspiration only: we build our own design, name and code; nothing copied from either app's branding or assets._

### 4b.2 LumeVoice: AI Voice-to-Text
Play Store: com.lume.voiceapp. Updated Nov 11, 2026; 100+ downloads; rated 5.0. "AI dictation that turns speech into perfect text" in any app.

**What it does (from its listing):**
- Works system-wide (WhatsApp, Gmail, Slack, Notion…) via **Android Accessibility**: detects focused text fields, inserts the text.
- **AI editing layer** (closest to our Dictate mode, O11):
  - Removes fillers ("um", "like", "you know") and stutters.
  - **Handles self-corrections:** "Let's meet at 5, wait, actually 6 PM" → "Let's meet at 6 PM."
  - Auto punctuation, capitals and **paragraph breaks**; no need to say "comma".
- Detailed **Accessibility disclosure** in the listing: why it's needed (Android has no other way to detect text fields in other apps), the exact purposes, not collecting data, off by default. → A good model for our own disclosure screen and any future Play listing.
- Processes audio on its own servers (no BYOK mentioned); Urdu and pricing not mentioned.

**Ideas we adopt:**
- **Self-correction rule** in the Dictate prompt: keep only the final version when the speaker corrects themselves.
- Paragraph breaks for long dictation.
- A clear, plain-language Accessibility disclosure (onboarding screen + README).

### 4b.3 Where Bayan sits
| | doodoo | LumeVoice | **Bayan** |
|---|---|---|---|
| Floating button + Accessibility | ✅ | ✅ | ✅ |
| AI cleanup (fillers, punctuation, self-corrections) | ❌ raw | ✅ | ✅ |
| Spoken instructions ("Hey bot") | ❌ | ❌ | ✅ |
| Urdu script + mixed Urdu/English rules | ? | ? | ✅ |
| History with audio, FIFO, copy/share | ❌ | ? | ✅ |
| Bring your own (free) key, no account | ✅ | ❌ | ✅ |
| Open source, free | ? | ? | ✅ |


## 5. Free / Open-Source Setup (VN7 — current plan)

Monetization is **deferred**. Goal: **$0 running cost** for me and a few friends.

### 5.1 Free AI options
| Option | What it is | Cost | Urdu quality | Privacy | Limits |
|--------|-----------|------|--------------|---------|--------|
| **A. Groq free tier** — _recommended default_ | Open-source **Whisper large-v3** (speech → text) + free open LLMs for formatting / "Hey bot", via a free API key | $0, no card | Good (Whisper large-v3 is among the best open models for Urdu) | Audio sent to Groq | ~20 requests/min, ~2,000/day per key: plenty for one person |
| **B. Google Gemini free tier** | One call: audio in → formatted text out | $0 | Good | ⚠️ Free tier data **may be used by Google to improve products** | Daily caps, can change |
| **C. On-device Whisper** (whisper.cpp / sherpa-onnx) | Open-source model runs **on the phone**, offline | $0 forever | OK–weak on small models; large models too slow/heavy for phones → must test | 🔒 Best: nothing leaves the phone | Battery, storage (~75 MB–1.5 GB model), slower |
| D. Paid (OpenAI, Claude, **Soniox real-time**, etc.) | Optional, for anyone who wants top quality / instant results | Pay-as-you-go | Best | Not used for training | — |

**Plan:** the app supports several **"AI providers"** chosen in Settings. Default = Groq; Gemini and on-device as alternatives; paid ones optional later.

### 5.2 Bring your own key (BYOK)
- The app ships with **no API key**. Each person creates their own **free** Groq (or Gemini) key in ~2 minutes and pastes it in Settings (with a short guide in the app).
- Each friend gets their own free limits; nobody pays, nobody shares limits.
- Keys are stored encrypted on the phone (Android Keystore).

### 5.3 No backend needed (for now)
- Phone → AI provider directly. No server to build, host or pay for.
- A backend only comes back if we ever offer a shared service (no-setup login, monetization). Architecture keeps that door open (provider interface).

### 5.4 "Hey bot" research on free tiers
- Rewriting/composing works on free LLMs.
- Web research may be limited on free tiers (Gemini free has Google Search grounding with daily caps; Groq models vary). → Test; fall back to "compose without research" if unavailable.

### 5.5 Open source & distribution
- Public **GitHub** repository from day one.
- License: **GPL-3.0** (decided VN10). Anyone can use/modify, but copies must stay open source.
- Distribution: **APK on GitHub Releases** (friends install directly; the Obtainium app can auto-update). Later maybe **F-Droid** (open-source app store). Play Store optional/never.
- Bonus: no Play Store means no Accessibility-policy review for the bubble.

### 5.6 Total cost
| Item | Cost |
|------|------|
| AI (Groq/Gemini free tiers or on-device) | **$0** |
| Backend | **$0** (none) |
| GitHub repo + releases | **$0** |
| Play Store / Apple | Not needed now |
| **Total** | **$0** |

## 5b. Paid costing & monetization (ARCHIVED — for the future only)

_Kept for reference if the app ever becomes a public service. Not the current plan (VN7)._

### Costing (estimate, Dec 2026)

### 5b.1 Assumptions
- Average voice message ≈ **20 seconds**.
- Personal use ≈ **30 messages/day** → ~900/month.
- ~10% of messages use "Hey bot" (instruction mode).

### 5b.2 Price per message
| Step | Service (candidate) | List price | Cost per message |
|------|---------------------|------------|------------------|
| Speech → text | OpenAI gpt-4o-transcribe | ~$0.006 / min | ~$0.002 |
| | Cheaper options (gpt-4o-mini-transcribe, Deepgram, ElevenLabs Scribe) | ~$0.003–0.0045 / min | ~$0.001–0.0015 |
| Dictate: formatting / grammar | Claude Haiku 5.5 | $0.10 in / $0.50 out per 1M tokens | ~$0.0002 (almost free) |
| "Hey bot" instruction | Claude Sonnet 5.5 | $2 in / $10 out per 1M tokens | ~$0.005–0.01 |
| "Hey bot" + web research | + web search (~$0.01 per search) | | ~$0.015–0.03 |

**Typical Dictate message ≈ $0.002. Typical "Hey bot" message ≈ $0.01–0.03.**

### 5b.3 Monthly running cost
| Scenario | AI cost | Backend | Total / month |
|----------|---------|---------|---------------|
| **Just me** (900 msgs) | ~$2–4 | $0 (free tiers) | **~$2–5** |
| 100 users (20 msgs/day each) | ~$200–250 | $0–25 | **~$225–275** |
| 1,000 users | ~$2,000–2,500 | ~$25–100 | **~$2,100–2,600** |

→ Roughly **$2–3 per active user per month** at normal usage; heavy users cost more → needs usage limits.

### 5b.4 One-time / yearly fixed costs
| Item | Cost | When |
|------|------|------|
| Google Play developer account | $25 one-time | Before Play Store release (not needed for personal APK) |
| Apple developer account | $99 / year | iOS phase |
| Domain (privacy policy page, website) | ~$10–15 / year | Before other users |
| Backend (Supabase / Firebase) | Free tier → ~$25 / month | Paid tier when users grow |
| Development | Your time (we build it together) | — |

### 5b.5 Business model ideas (when opening to others)
- **Free tier** (e.g. 15–30 min of voice / month) + **Pro subscription** (~$4.99–7.99 / month).
- Google/Apple take **15%** of subscription revenue (small-business rate).
- At ~$2–3 cost per active user, a $5–8 subscription leaves a healthy margin.
- Per-user limits (minutes/day, "Hey bot" uses/day) protect against abuse.

### 5b.6 Ways to cut cost later
- Use the cheaper speech-to-text model if quality holds in the bake-off.
- Skip the LLM step for very short messages, or run light formatting on the device.
- On-device speech-to-text (free per use) — Urdu quality to be tested; likely weaker.
- Compress audio before upload (smaller files, faster).

### 5b.7 Monetization & AI budget (VN6 — deferred by VN7)

**Key fact:** every voice message costs us money (AI fees), so a one-time purchase price doesn't work. Income has to recur, like the cost.

**Cost per minute of speech** (the unit we'd sell in):
- Dictate: ~$0.007 per minute of speech (speech-to-text + formatting).
- "Hey bot": ~$0.01–0.03 per use.

**Model options**
| Option | How | Verdict |
|--------|-----|---------|
| Completely free | We pay all AI costs | ❌ Not sustainable beyond friends |
| One-time purchase | Pay once, use forever | ❌ Costs keep running, income doesn't |
| Ads | Show ads | ❌ Bad fit — the bubble runs inside other apps; ads there would annoy users, and Play policy forbids ads outside the app |
| **Freemium + subscription** | Free monthly allowance, Pro subscription for more | ✅ **Recommended** |
| Bring your own API key | Power users paste their own OpenAI/Claude key | Optional extra later |

**Proposed plans (draft)**
| Plan | Price | Allowance | Our worst-case AI cost |
|------|-------|-----------|------------------------|
| Free | $0 | 20 min of speech / month (~60 messages), 10 "Hey bot" | ~$0.25 |
| Pro (global) | $4.99 / month or $39.99 / year | 300 min / month, 100 "Hey bot" | ~$3.60 (avg user ~$1.50–2) |
| Pro (Pakistan, regional price) | ~Rs 599–799 / month | Same or slightly lower caps | Thin margin → use the cheaper speech-to-text model or lower caps |

- 7-day free trial of Pro.
- After Google's 15% cut, $4.99 → ~$4.24; with an average cost of ~$2 that's ~$2.2 margin per Pro user.
- Payments: **Google Play Billing** (required for in-app subscriptions on Play). Supports local pricing and, in Pakistan, cards and mobile carrier billing (verify at launch). A subscription tool like RevenueCat simplifies this and the later iOS version.

**AI budget & cost protection**
| Phase | Budget |
|-------|--------|
| Development + speech-to-text bake-off | ~$10–20 one-time |
| Personal use | ~$5/month; **hard spending cap $10/month** on the AI provider accounts |
| Friends beta (~10–20 people, free) | ~$20–50/month, capped |
| Public launch | Funded by subscriptions; spending alerts at 50% / 80% / 100% |

Safety measures built into the backend:
- Per-user quotas checked on the server before any AI call (not only in the app).
- Max recording length (e.g. 2 minutes) per message.
- Global kill switch / daily spend limit to stop runaway costs.
- Usage dashboard: minutes, messages, cost per user.

## 6. Environments & Release
- dev / staging / prod.
- Phase 1: personal APK (sideloaded).
- Phase 2: friends via GitHub Releases (open source); maybe F-Droid.
- Later/optional: Google Play; iOS via TestFlight → App Store (needs $99/yr Apple account).

## 7. Decisions Log
| Date | Decision | Reason |
|------|----------|--------|
| 2026-12-07 | Android first, iOS-ready architecture | VN1 |
| 2026-12-07 | App name "Voice App" | VN2 |
| 2026-12-07 | _Proposed:_ Kotlin + KMP instead of Flutter | Core features are native-only (overlay, IME, accessibility) |
| 2026-12-07 | ~~Proposed: Backend proxy from day one~~ → replaced by BYOK, no backend (VN7) | Key security + multi-user later |
| 2026-12-07 | Two modes: Dictate (default, as-is + formatting) and Instruction (AI follows spoken instruction) | VN3 |
| 2026-12-07 | Urdu speech → Urdu script; Roman Urdu only on explicit request | VN3 |
| 2026-12-07 | No chat/screen reading | VN3 |
| 2026-12-07 | Review-before-insert is a user setting | VN3 |
| 2026-12-07 | Auto-insert confirmed; "Hey bot" triggers Instruction mode | Follow-up |
| 2026-12-07 | Settings screen; auto-insert default, review optional | VN4 |
| 2026-12-07 | History stores audio + transcript by default; user picks how many to keep; stored on device | VN4 |
| 2026-12-07 | History is a FIFO queue; audio + transcript both copyable | VN5 |
| 2026-12-07 | Mixed speech keeps each word in its own language/script | VN6 |
| 2026-12-07 | Bubble first, keyboard as additional option | VN6 |
| 2026-12-07 | ~~Proposed: Freemium + subscription~~ → deferred | VN7 |
| 2026-12-07 | Open source, free, no paywall; me + friends first | VN7 |
| 2026-12-07 | _Proposed:_ Free AI providers (Groq default, Gemini, on-device), bring-your-own-key, no backend | $0 cost |
| 2026-12-07 | doodoo app noted as reference; edge tile, tap-start/tap-stop, Soniox option adopted as ideas | VN8 |
| 2026-12-07 | Recording gesture: tap/tap and hold-to-talk, chosen in Settings | VN9 |
| 2026-12-07 | GPL-3.0; BYOK; cloud/on-device as provider option; history default 10; no cloud backup/accounts | VN10 |
| 2026-12-07 | Settings show pros/cons for every option | VN11 |
| 2026-12-07 | Never lose a recording: write-while-recording, recovery on restart, retry; FIFO never deletes unfinished items | VN12 |
| 2026-12-07 | Copy-to-clipboard setting | VN12 |
| 2026-12-07 | Clipboard copy and auto-retry both On by default | VN13 |
| 2026-12-08 | Simple by default (wizard, basic settings, presets); advanced settings for experimenting | VN15 |
| 2026-12-08 | Whisper models downloaded on demand, not shipped in the app | VN16 |
| 2026-12-08 | Model download is plug and play: auto verify, load and switch | VN17 |
| 2026-12-08 | Light + dark mode; follow device by default; sun/moon toggle in the top corner | VN19 |
| 2026-12-08 | Home screen = recording cards (player, full transcript, Copy) | VN21 |
| 2026-12-08 | App named **Bayan** (بیان, "expression"); package io.github.aumohsin99.bayan; GitHub repo renamed to bayan | VN25 |
| 2026-12-08 | STT bake-off deferred until after the MVP; Groq Whisper large-v3 is the default; maintainer enters the key in the app and tests Urdu there | VN25 |
| 2026-12-08 | Bubble drawn by the Accessibility service (no overlay permission); history stored as files with atomic writes for the MVP | VN25 |
| 2026-12-08 | Groq retired Llama 3.3; text cleanup uses openai/gpt-oss-120b (reasoning low, ~1 s) | VN25 |
| 2026-12-08 | Settings: separate speech and cleanup engines (Groq / OpenAI / Gemini), cleanup on/off, language + Roman Urdu, insert + clipboard switches, history size | VN26 |
| 2026-12-08 | Settings footer quote is fetched online from ZenQuotes (English only); nothing bundled; hidden offline | VN26 |
| 2026-12-08 | Arabic and other languages: not changed for now; maintainer will have a speaker test Arabic first | VN26 |
| 2026-12-08 | Bubble cancel = drag to a trash target while recording (long-press cancel removed) | VN26 |
| 2026-12-08 | Only one floating icon (the Bayan mic bubble). Android's "Bayan shortcut" accessibility button is not needed; setup and Settings tell users to leave it off | VN26 |
| 2026-12-08 | Repo public. `main` protected by a ruleset (pull requests only, no force-push or deletion). No tag ruleset: GitHub can't exempt the release workflow on personal accounts, and only the maintainer can create tags anyway | VN27 |
| 2026-12-08 | Distribution = the public Releases page: people download the signed APK there | VN27 |
| 2026-12-08 | GitHub Actions only on demand: a single manual "Release APK" workflow, no automatic CI (saves free Actions minutes) | VN25 |
| 2026-12-08 | Calm Teal default; Appearance settings for app + bubble with light/dark previews; all UI must use the theme system | VN23 |
| 2026-12-08 | Auto-retry: on, max one automatic try; background success → insert or clipboard + notification; Fix button and process-later-to-clipboard confirmed | VN22 |
| 2026-12-08 | Failure UX: red "!" bubble → Retry (unlimited) / Discard; discarded = "Not processed" in History, removed by FIFO limit | VN20 |
| 2026-12-08 | Keys: guided setup (open page, clipboard detect, instant test); stored with Android Keystore + Tink, no backups, masked, never logged | VN18 |
| 2026-12-08 | _Proposed:_ Speech engine and cleanup as separate settings; hybrid (on-device STT + cloud text cleanup) tested in bake-off | VN14 |
| 2026-12-07 | _Proposed:_ Clean/layered architecture, MVVM + UDF, Strategy pattern for AI providers, Koin, Room/DataStore, Ktor (see ARCHITECTURE.md) | VN11 |
| 2026-12-07 | LumeVoice noted as reference; self-correction handling, paragraph breaks, Accessibility disclosure adopted as ideas | VN8 |
| 2026-12-07 | _Proposed (paid option only):_ Haiku 5.5 for Dictate formatting, Sonnet 5.5 for "Hey bot" | Cost: formatting is simple; instructions need a smarter model |

## 8. Open Questions
1. ~~Dictate / Compose / both?~~ → Both (VN3)
2. ~~Urdu script or Roman?~~ → Urdu script by default (VN3)
3. ~~Read the chat?~~ → No (VN3)
4. ~~Review before inserting?~~ → User setting (VN3)
5. ~~Auto-insert?~~ → Yes, stays (follow-up)
6. ~~Trigger phrase?~~ → "Hey bot" (follow-up)
7. ~~Mixed sentences?~~ → Each word in its own language (VN6). Minor: confirm new-line rule (§4) during prompt testing
8. ~~Bubble or keyboard?~~ → Bubble first, keyboard later as option (VN6)
9. ~~Keep a history?~~ → Yes: audio + transcript, user-configurable size (VN4)
10. Monetization later (free / subscription)? Budget for AI API costs? → Deferred: open source & free (VN7)
11. ~~Default history size?~~ → 10 (VN10)
12. ~~Cloud backup?~~ → No cloud (VN10)
13. ~~License?~~ → GPL-3.0 (VN10)
14. ~~BYOK?~~ → Yes (VN10)
15. ~~On-device?~~ → User option in Settings (VN10)
16. ~~Recording gesture?~~ → Both, as a setting (VN9)
17. ~~Clipboard default?~~ → On (VN13)
19. ~~Theme direction?~~ → Calm Teal default; all themes selectable in Appearance (VN23)
20. ~~Auto-retry success in background?~~ → Insert if same box open, else clipboard + notification (VN22)
18. ~~Auto-retry default?~~ → On, one automatic try max (VN13, VN22)
