# Bayan privacy note

Short version: **Bayan has no server, no account, no ads and no analytics.** Your recordings and text stay on your phone. Audio and text leave the phone only to the AI service you chose in Settings, using your own key.

## What Bayan sends, and to whom

| What | Sent to | When |
|---|---|---|
| Your recording (audio) | The **speech-to-text** service you picked: Groq, OpenAI or Google Gemini | Each time a recording is processed (or you tap Retry / Process again) |
| The transcript (text) | The **text cleanup** service you picked (same choices) | Only if "Clean up with AI" is on |
| Your API key for that service | That service only, over HTTPS | With each request to it, and when you tap "Check & save" |
| A request for a quote (no personal data) | zenquotes.io | When you open Settings, to show the quote at the bottom |

Nothing else is sent anywhere. Bayan has no server of its own and does not use analytics, crash reporting or advertising SDKs. What each AI service does with your audio and text is covered by that service's own privacy policy and terms.

## What Bayan stores on your phone

- **Recordings and their text** (the History on the home screen), in the app's private storage. You choose how many to keep (5–50); older ones are deleted automatically. You can delete any card yourself.
- **Settings** (engines, language, theme, and so on).
- **API keys**, encrypted with a key held in the Android Keystore. Keys are never shown in full and never written to logs.
- Everything is **excluded from Android cloud backup and device transfer**.

Uninstalling Bayan deletes all of it.

## Permissions and why

| Permission | Why |
|---|---|
| **Microphone** | To record you, only while you are recording (a notification shows "Bayan is listening"). |
| **Accessibility** | To notice when you tap into a text box, so the mic bubble can appear, and to type your text into that box. At the moment of inserting, Bayan reads the text already in that box only to place your new text at the cursor. Bayan **does not** read, store or send your chats, messages or anything else on your screen. Password fields are never touched. |
| **Notifications** | To show the recording notification and tell you when a message was processed or failed. |
| **Internet** | To reach the AI service you chose (and the quote service above). |

## Clipboard

If "Copy to clipboard" is on (the default), the final text is copied to your clipboard so you can paste it anywhere. Other apps that can read your clipboard could see it, as with anything you copy.

## Children

Bayan is not designed for children and does not knowingly collect anything from anyone: it collects nothing itself.

## Contact

Questions or concerns: open an issue at [github.com/aumohsin99/bayan/issues](https://github.com/aumohsin99/bayan/issues).

_Last updated: 2026-12-08._
