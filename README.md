# Ubuntu Vision for Android

**A voice-and-vision AI assistant for Meta smart glasses (or just your phone), built for South Africa: it
sees what you see, talks with you in any of the official languages, and gets things done hands-free.**

An Android port of [OpenVision](https://github.com/rayl15/OpenVision) (iOS), built on the Android sample from
[VisionClaw](https://github.com/Intent-Lab/VisionClaw), and extended with offline South African language
translation, accessibility features, memory and more. Works with Ray-Ban Meta / Oakley Meta glasses through
Meta's Wearables Device Access Toolkit, or with the phone's own camera (**Start on Phone**).

> **Status:** personal project, version in **Settings** (e.g. `0.10.0 (build 167)`). Tested on a Galaxy S21
> (Android 15) with the phone camera. Glasses support comes from Meta's SDK and hasn't been tested on real
> glasses yet.

## Screenshots

On the Galaxy S21 (light theme). More in [`docs/mockups/10-app-0.11/`](docs/mockups/10-app-0.11/).

| Home | What can I say? | Accessibility | Safety & privacy |
|---|---|---|---|
| <img src="docs/mockups/10-app-0.11/01-s21-screenshot-home-glasses-last-question-recent-items.png" width="200" alt="Home: glasses connected (camera ready, open-ear audio), last question and answer, recent items, next timer"> | <img src="docs/mockups/10-app-0.11/03-s21-screenshot-what-can-i-say.png" width="200" alt="What can I say: searchable voice commands by category"> | <img src="docs/mockups/10-app-0.11/06-s21-screenshot-accessibility.png" width="200" alt="Accessibility: text size and spacing, one-tap profiles"> | <img src="docs/mockups/10-app-0.11/07-s21-screenshot-safety-and-privacy.png" width="200" alt="Safety and privacy: app lock, private screens, emergency contact"> |
| **Daily summary** | **Phone tools & alerts** | **Languages** | **Settings** |
| <img src="docs/mockups/10-app-0.11/05-s21-screenshot-daily-summary.png" width="200" alt="Daily summary: choose and reorder what the briefing includes"> | <img src="docs/mockups/10-app-0.11/04-s21-screenshot-phone-tools-and-alerts.png" width="200" alt="Phone tools and alerts: permissions with Turn off, alert switches"> | <img src="docs/mockups/10-app-0.11/09-s21-screenshot-languages.png" width="200" alt="Languages: offline translation and live interpreter"> | <img src="docs/mockups/10-app-0.11/02-s21-screenshot-more-menu.png" width="200" alt="Settings menu"> |

## Contents

- [Screenshots](#screenshots)
- [Features](#features)
- [Get the app](#get-the-app)
- [Setup](#setup)
- [Using it](#using-it)
- [Settings at a glance](#settings-at-a-glance)
- [Privacy: what's stored where](#privacy-whats-stored-where)
- [Build from source](#build-from-source)
- [Project layout](#project-layout)
- [Branches, CI and releases](#branches-ci-and-releases)
- [Roadmap](#roadmap)
- [Credits and licenses](#credits-and-licenses)

## Features

### Talk and see
| | |
|---|---|
| **Choose your AI** | **Gemini Live** (real-time voice + vision), **OpenAI** (or any OpenAI-compatible server), **Claude** (Anthropic), or **OpenClaw** (Gemini Live plus actions in your other apps). |
| **Hands-free** | Tap the orb, say **"Ok Vision"**, use the **Ask Ubuntu Vision** Quick Settings tile, or long-press the app icon. Follow-ups within 20 seconds don't need the wake word. |
| **Fast replies** | Claude and OpenAI speak sentence by sentence while the answer is still arriving. |
| **Web search** | Up-to-date answers (DuckDuckGo, or Tavily with a key; Claude uses its own search). |
| **Fact-check** | "Is that true?" searches the web and gives a verdict with the source. |

### South African languages
| | |
|---|---|
| **Translate** | All 11 written official languages. **Offline** between English, Afrikaans, isiZulu, isiXhosa, Sepedi, Sesotho, Setswana, siSwati and Xitsonga (NLLB-200), plus **Tshivenda → English** (OPUS-MT, converted for this app). isiNdebele and English → Tshivenda use your online AI. |
| **Live interpreter** | Face-to-face conversation, turn by turn, with a big-text view the other person can read. |
| **Live translation** | **Listen** mode: continuous one-way translation of a speaker, lecture or radio, into your ear or as captions. |
| **Voices** | Speaks in whichever installed text-to-speech engine has the language (see [docs/VOICES.md](docs/VOICES.md)). |

### See and do
| | |
|---|---|
| **Look and do** | "Save this card" → contact; poster → calendar event; Wi-Fi card → join network; receipt → note. |
| **Read a page** | "Read this page to me" reads a whole page, letter, menu or label word for word, and says how to move the camera if part is cut off. |
| **Faces** | "Remember this person as Sara" / "Who is this?". On the phone only, and only with consent. |

### Accessibility
| | |
|---|---|
| **Assistive mode** | For blind and low-vision users: hazards first, clock-position directions, exact text reading, optional automatic "glance checks". |
| **Captions & cues** | Live captions, tones and vibration when the assistant starts, stops or hears the wake word. |
| **Appearance** | Light, dark or follow the phone, and your choice of 20 accent colours (Ubuntu Vision teal by default). |

### Everyday tools
| | |
|---|---|
| **Phone tools** | Timers, Pomodoro, reminders, calendar, location-tagged notes, clipboard. |
| **Location reminders** | "Remind me to buy bread when I get to Checkers" / "…when I'm back here". |
| **Meeting notes** | "Start taking notes" … "stop taking notes" → summary with decisions and action items. |
| **Memory** | "Remember that my sister is Thandi"; it also learns lasting facts from conversations. |
| **Notifications** | Reads notifications aloud from the apps you choose. |
| **SOS** | "Help" / "SOS": 5-second countdown you can cancel, then a text with your location to your emergency contact. |
| **History** | Every conversation saved on the phone. |

### Privacy and data
| | |
|---|---|
| **Privacy pause** | "Stop looking" cuts the camera off completely until "you can look again". |
| **Data saver** | One small frame every 3 seconds instead of one a second (~85% less video data). |
| **Share view** | Watch the camera in a browser or OBS on the same Wi-Fi (secret link, off by default). |

## Get the app

- **Releases**: every passing build of `master` publishes an APK on the repo's [Releases](../../releases)
  page (`Ubuntu Vision-<version>-build<N>.apk`). Download it on the phone and install it (allow "Install unknown
  apps" for your browser or files app when asked).
- Or [build it yourself](#build-from-source).

## Setup

1. **An AI key** (one is enough): a free **Gemini** key from <https://aistudio.google.com/apikey> in
   **Settings → AI & voice**. OpenAI and Claude keys go in the same place.
2. **Permissions**: microphone and camera ("While using the app"). **Settings → Phone tools & alerts →
   Allow phone tools** adds notifications, calendar and location.
3. **Offline translation** (optional): **Settings → Languages & interpreter → Offline models → NLLB-200**
   (~870 MB, over Wi-Fi). The Tshivenda → English pack is installed from a computer for now
   (`sa-translate/tools/sideload.ps1`).
4. **Glasses**: turn on **Developer Mode** in the Meta AI app, then **Connect my glasses**. No glasses?
   Use **Start on Phone**.

## Using it

- **Start**: tap the orb on the camera screen, or the **Ask Ubuntu Vision** tile. With OpenAI or Claude, begin with
  "Ok Vision".
- **Ask about what you see**: "What am I looking at?", "Read this page", "Who is this?".
- **Translate**: "How do you say 'where is the station' in isiZulu?", "Interpret for me in Sesotho",
  "Translate the lecture from isiXhosa".
- **Do things**: "Set a 10-minute timer", "Remind me to call mom at 6pm", "Remind me to buy milk when I get
  to Pick n Pay", "Add lunch with Sipho tomorrow at 1", "Save this card", "Is that true?".
- **Privacy**: "Stop looking" / "You can look again".
- **Meetings**: "Start taking notes" … "stop taking notes"; later, "What did we decide?".
- **Back** always returns to the previous screen.

## Settings at a glance

| Page | What's there |
|---|---|
| Languages & interpreter · Memory · Meetings · Conversation history | The app's own screens |
| **AI & voice** | AI backend, keys and models, Gemini voice, wake word, web search, custom instructions |
| **Accessibility & display** | Captions & cues, appearance (theme), assistive mode |
| **Phone tools & alerts** | Read notifications aloud, phone tools, location reminders |
| **Safety & privacy** | Emergency contact, known faces, camera (video to AI, data saver, share view) |

## Privacy: what's stored where

Everything stays **on the phone**, in the app's private storage (deleted when you uninstall), unless noted.

| Data | Where | Leaves the phone? |
|---|---|---|
| API keys, settings | App preferences | Only to the service each key belongs to |
| Conversations, notes, meetings, memories | App files (`files/*.json`) | Text goes to your chosen AI while you use it |
| Known faces | `files/known_faces.json` (numbers describing a face, no photos) | No |
| Location reminders | `files/nudges.json` (text, place name, coordinates) | No. Looking up a place name sends only that name to the phone's map service |
| Offline language models | `files/translate/` | No |
| Camera frames | Not stored | To your AI only during a session or when you ask; never while privacy-paused |
| Shared view | Not stored | Only to devices on your Wi-Fi that have the secret link, and only while sharing is on |

## Build from source

Requirements: Android Studio and **JDK 17** (the JDK 25 bundled with new Android Studio is too new for this
Gradle/Kotlin), plus a GitHub token for Meta's SDK.

1. GitHub token (classic, `read:packages`) in `local.properties`:
   ```properties
   github_token=YOUR_TOKEN
   ```
2. Copy `app/src/main/java/.../cameraaccess/Secrets.kt.example` to `Secrets.kt` (git-ignored; leave the
   placeholders and enter keys in the app instead).
3. Build:
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Java\jdk-17"; .\gradlew assembleDebug
   ```
   Release (R8-shrunk, arm64 only): `.\gradlew assembleRelease`. Unit tests: `.\gradlew testDebugUnitTest`.

**Versioning**: `appVersionName` in `gradle.properties` is the version; the build number is the git commit
count.

## Project layout

```
app/src/main/java/com/meta/wearable/dat/externalsampleapps/cameraaccess/
  gemini/       Gemini Live session (voice + vision) and the session view model
  chat/         OpenAI and Claude backends, streaming, web search, voice loop
  tools/        Phone tools, Look and do, read page, fact-check, SOS, location reminders, notifications
  assist/       Assistive mode, captions/cues feedback, privacy pause
  translate/    The translate and interpreter voice tools
  interpreter/  Live interpreter and live translation
  memory/ meetings/ faces/ history/
  ui/           Compose screens and the Ubuntu Vision theme
  stream/ wearables/ phone/   Glasses and phone camera, view sharing (MJPEG)
sa-translate/   South African translation engine (git subtree of the sa-translate repo):
                NLLB-200 + OPUS-MT on ONNX Runtime, tokenizers, model packs, conversion tools
docs/           Voices, glasses SDK notes, feature research
```

## Branches, CI and releases

- **`develop`**: day-to-day work. CI builds debug + release and runs the unit tests on every push.
- **`master`**: releases. When CI passes on `master`, it publishes a GitHub release with the APK.
- Merge `develop` into `master` to release. If CI can't download Meta's SDK, add a repository secret
  `GPR_TOKEN` (classic PAT with `read:packages`).

## Roadmap

[`PROGRESS.md`](PROGRESS.md) tracks what's done and what's next, [`LAYOUT_TODO.md`](LAYOUT_TODO.md) the
layout checklist, [`FEATURE_ROADMAP.md`](FEATURE_ROADMAP.md) ideas from other glasses projects, and
[`docs/FEATURE_RESEARCH.md`](docs/FEATURE_RESEARCH.md) what users ask for. Waiting on the glasses: glasses
audio, auto-reconnect, glasses/phone camera switch, temple tap, and "Call my helper".

## Credits and licenses

See [`CREDITS.md`](CREDITS.md). OpenVision is MIT (`LICENSE-OpenVision`). The glasses code comes from Meta's
sample via VisionClaw and is covered by Meta's Wearables Developer Terms. NLLB-200 (downloaded in the app) is
CC-BY-NC 4.0, so offline translation with it is for personal, non-commercial use; OPUS-MT models are CC-BY 4.0.
