# OpenVision for Android

**An AI assistant for Meta smart glasses on Android: it sees what you see, talks with you, works in South
Africa's official languages, and gets things done hands-free.**

An Android port of [OpenVision](https://github.com/rayl15/OpenVision) (iOS), built on the Android sample from
[VisionClaw](https://github.com/Intent-Lab/VisionClaw), with South African languages, memory and more.
Works with Ray-Ban Meta / Oakley Meta glasses, or with just your phone's camera (**Phone mode**).

> Status: personal project, version shown in **Settings** (e.g. `0.6.0 (build 21)`). Tested on a Galaxy S21
> (Android 15) in Phone mode; glasses support comes from Meta's SDK but hasn't been tested with real glasses yet.

## Contents

- [What it can do](#what-it-can-do)
- [Get the app](#get-the-app)
- [Setup](#setup)
- [Using it](#using-it)
- [Privacy: what's stored where](#privacy-whats-stored-where)
- [Build from source](#build-from-source)
- [Project layout](#project-layout)
- [Roadmap](#roadmap)
- [Credits and licenses](#credits-and-licenses)

## What it can do

| | |
|---|---|
| **See and talk** | Real-time voice + vision with **Gemini Live**, or turn-based **OpenAI**, **Grok** or your own **Hermes** agent. **OpenClaw** adds actions in your other apps. Tap the orb or say **"Ok Vision"**. |
| **South African languages** | Translate between all 11 written official languages. **Offline** for English, Afrikaans, isiZulu, isiXhosa, Sepedi, Sesotho, Setswana, siSwati and Xitsonga (NLLB-200); Tshivenda and isiNdebele online for now. **Live interpreter** for face-to-face conversations, with a big-text view the other person can read. |
| **Look and do** | Tap **Scan** or say "save this card": business card → contact, poster → calendar event, Wi-Fi card → join network, receipt → note. |
| **Remember** | "Remember that my sister is Thandi". It also learns lasting facts from conversations; every AI backend uses them. |
| **Hands-free tools** | Timers, Pomodoro, reminders, calendar, location-tagged notes, clipboard, web search. |
| **Meeting notes** | "Start taking notes" … "stop taking notes" → summary with decisions and action items. |
| **Faces** | "Remember this person as Sara" / "Who is this?". On-device, only with consent. |
| **History** | Every conversation saved on the phone. |

## Get the app

- **Releases**: every passing build of `master` publishes an APK on the repo's
  [Releases](../../releases) page (`OpenVision-<version>-build<N>.apk`). Download it on the phone and install
  (allow "Install unknown apps" for your browser/files app when asked).
- Or build it yourself (below).

## Setup

1. **AI key** (one is enough to start): a free **Gemini** key from <https://aistudio.google.com/apikey>,
   pasted into **Settings → Gemini**. Or pick OpenAI / Grok / Hermes in **Settings → AI backend**.
2. **Permissions**: allow microphone and camera ("While using the app"). **Settings → Allow phone tools**
   adds notifications, calendar and location for timers, reminders and notes.
3. **Offline translation** (optional): **Settings → Languages & interpreter → Offline models → NLLB-200**
   (~870 MB, over Wi-Fi).
4. **Glasses**: turn on **Developer Mode** in the Meta AI app, then **Connect my glasses**. No glasses?
   Use **Start on Phone**.

## Using it

- **Start**: tap the orb on the camera screen. With OpenAI / Grok / Hermes, start sentences with
  "Ok Vision" (follow-ups within 20 s don't need it).
- **Ask about what you see**: "What am I looking at?", "Read this", "Who is this?".
- **Translate**: "How do you say 'where is the station' in isiZulu?", or open the interpreter.
- **Do things**: "Set a 10-minute timer", "Remind me to call mom at 6pm", "Add lunch with Sipho tomorrow
  at 1", "Note that I parked on level 3", "Save this card".
- **Meetings**: "Start taking notes" … "stop taking notes"; then "What did we decide?".
- **Back**: the back gesture always returns to the previous screen.

## Privacy: what's stored where

Everything below stays **on the phone** in the app's private storage (deleted if you uninstall), unless noted.

| Data | Where | Leaves the phone? |
|---|---|---|
| API keys, settings | App preferences | Only to the service each key belongs to |
| Conversations, notes, meetings, memories | App files (`files/*.json`) | Text is sent to your chosen AI while you use it |
| Known faces | `files/known_faces.json` (numbers describing a face, no photos) | No |
| Offline language models | `files/translate/` | No |
| Location (note tags) | Only the place name inside each note | No |
| Camera frames | Not stored | Sent to your AI only during a session / when you ask about what you see |

## Build from source

Requirements: Android Studio, **JDK 17** (the JDK 25 bundled with new Android Studio is too new for this
Gradle/Kotlin), and a GitHub token for Meta's SDK.

1. GitHub token (classic, `read:packages`) in `local.properties`:
   ```properties
   github_token=YOUR_TOKEN
   ```
2. Copy `app/src/main/java/.../cameraaccess/Secrets.kt.example` to `Secrets.kt` (git-ignored; you can leave the
   placeholders and enter keys in the app instead).
3. Build: `./gradlew assembleDebug` (or **Run** in Android Studio). Release: `./gradlew assembleRelease`
   (R8-shrunk, arm64 only, ~78 MB).

**Versioning**: `appVersionName` in `gradle.properties` is the version; the build number is the git commit
count. **CI** (`.github/workflows/android.yml`) builds every push and pull request, and publishes a release
when `master` passes. If CI can't download Meta's SDK, add a repository secret `GPR_TOKEN` (classic PAT with
`read:packages`).

## Project layout

```
app/src/main/java/com/meta/wearable/dat/externalsampleapps/cameraaccess/
  gemini/       Gemini Live session (voice + vision), session view model
  chat/         OpenAI / Grok / Hermes, web search, speech loop, shared online helpers
  tools/        Phone tools (timers, reminders, calendar, notes, clipboard), Look and do
  translate/    SA languages, NLLB / OPUS-MT on ONNX Runtime, tokenizers, model packs
  interpreter/  Live interpreter
  memory/       Long-term memory
  meetings/     Meeting notes
  faces/        Face recognition (ML Kit + MediaPipe)
  history/      Conversation history
  ui/           Compose screens
  stream/ wearables/ phone/   Glasses + phone camera (from Meta's sample via VisionClaw)
```

## Roadmap

See [`PROGRESS.md`](PROGRESS.md) (what's being worked on), [`FEATURE_ROADMAP.md`](FEATURE_ROADMAP.md)
(ideas from other glasses projects) and [`LAYOUT_TODO.md`](LAYOUT_TODO.md).

## Credits and licenses

See [`CREDITS.md`](CREDITS.md). OpenVision is MIT (`LICENSE-OpenVision`). The glasses code comes from Meta's
sample via VisionClaw and is covered by Meta's Wearables Developer Terms. The NLLB-200 model (downloaded in
the app) is CC-BY-NC 4.0, so offline translation is for personal / non-commercial use; OPUS-MT models are
CC-BY 4.0.
