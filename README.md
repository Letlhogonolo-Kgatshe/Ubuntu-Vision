# Ubuntu Vision for Android

**A voice-and-vision AI assistant for your phone, built for South Africa: point the camera and ask, talk with it in
any of the official languages, and get things done hands-free. Meta smart glasses are an optional add-on.**

An Android port of [OpenVision](https://github.com/rayl15/OpenVision) (iOS), built on the Android sample from
[VisionClaw](https://github.com/Intent-Lab/VisionClaw), and extended with offline South African language
translation, an offline AI, accessibility features, memory and more. It works with the phone's own camera
(**Ask with the phone camera** on Home), and with Ray-Ban Meta / Oakley Meta glasses through Meta's Wearables
Device Access Toolkit.

> **Status:** personal project, version **0.15.0** (30 Nov 2026); the exact version and build are at the bottom
> of the **More** tab. Tested on a Galaxy S21 (Android 15) with the phone camera. Glasses support comes from Meta's
> SDK and hasn't been tested on real glasses yet. The APK is about 90 MB; the offline packs are optional downloads.

## Videos

| See it working (2 min 41 s) | Behind the scenes (8 min) |
|---|---|
| [![Ubuntu Vision: see it working](docs/video/v2/thumbnail.jpg)](https://youtu.be/pHWRcvuoYXY) | [![Ubuntu Vision: behind the scenes](docs/video/poster.jpg)](https://youtu.be/2vl9s5Ke0tI) |
| The problem it solves and the AI at work on a real phone: reading, counting money, translating, even offline. | How the app came together in four days, from the first error message to version 0.12. |
| **[Watch on YouTube](https://youtu.be/pHWRcvuoYXY)** · [Script and how it was made](docs/video/v2/README.md) | **[Watch on YouTube](https://youtu.be/2vl9s5Ke0tI)** · [Download](https://github.com/Letlhogonolo-Kgatshe/Ubuntu-Vision/releases/download/videos/ubuntu-vision-behind-the-scenes.mp4) · [Chapters, script and how it was made](docs/video/README.md) |

## Screenshots

On the Galaxy S21, 1 Dec 2026 (dark theme; light theme and nine colour pairs are in Accessibility & display). More
in [`docs/mockups/14-app-0.15/`](docs/mockups/14-app-0.15/); the design history from the first mockups is in
[`docs/mockups/`](docs/mockups/).

| Home | Camera | Voice | Translate |
|---|---|---|---|
| <img src="docs/mockups/14-app-0.15/01-s21-screenshot-home-glasses-phone-camera-pick-up-device-health.png" width="200" alt="Home: your glasses, ask with the phone camera, pick up where you left off, device health and your latest note"> | <img src="docs/mockups/14-app-0.15/02-s21-screenshot-camera-one-status-bar-pill-actions.png" width="200" alt="Camera screen: one status bar with the AI and what it's doing, Scan, Read, Photo and End"> | <img src="docs/mockups/14-app-0.15/03-s21-screenshot-voice-sheet-natural-voices-speed-slider.png" width="200" alt="Voice sheet: Sarah, Adam, Michael or Gemini's own voice, and a speed slider from 0.5x to 2x"> | <img src="docs/mockups/14-app-0.15/04-s21-screenshot-languages-offline-nllb-translation.png" width="200" alt="Languages: English to isiZulu translated offline by NLLB"> |
| **Interpreter** | **Plan** | **Grocery trolley** | **Offline & data** |
| <img src="docs/mockups/14-app-0.15/05-s21-screenshot-interpreter-typed-line-offline-nllb.png" width="200" alt="Interpreter: a typed English line and its isiZulu translation, both directions offline"> | <img src="docs/mockups/14-app-0.15/06-s21-screenshot-plan-month-calendar.png" width="200" alt="Plan: month calendar with today's sheet"> | <img src="docs/mockups/14-app-0.15/07-s21-screenshot-grocery-trolley-monthly-shop.png" width="200" alt="Grocery trolley: a monthly shop with the running total in rand against the budget"> | <img src="docs/mockups/14-app-0.15/08-s21-screenshot-offline-and-data-three-packs.png" width="200" alt="Offline and data: data saver and the three packs (natural voices, offline translator, offline brain)"> |

## Contents

- [Videos](#videos)
- [Screenshots](#screenshots)
- [Features](#features)
- [Works with no signal](#works-with-no-signal)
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
| **Choose your AI** | **Gemini Live** (real-time voice + vision), **OpenAI** (or any OpenAI-compatible server), **Claude** (Anthropic), **OpenClaw** (Gemini Live plus actions in your other apps), or the **Offline brain** (Gemma 4 E2B on the phone, no signal needed). With Gemini Live and no internet, the offline brain takes over by itself. |
| **Hands-free** | Tap the talk button, say **"Ok Vision"**, use the **Ask Ubuntu Vision** Quick Settings tile, or long-press the app icon. Follow-ups within 20 seconds don't need the wake word. |
| **Camera screen** | One status bar shows the AI and what it's doing (listening, thinking, speaking), with a "Stop looking" eye and a warm-phone warning; **Scan**, **Read**, **Photo** and **End** sit at the bottom. |
| **Voices** | Gemini's own voice, or a natural on-phone voice (**Sarah, Adam or Michael**) for every AI, at **0.5× to 2×** speed on one slider. |
| **Fast replies** | Claude, OpenAI and the offline brain speak sentence by sentence while the answer is still arriving. |
| **Web search** | Up-to-date answers (Gemini Live uses Google Search with your Gemini key; otherwise DuckDuckGo, or Tavily with a key; Claude uses its own search). |
| **Fact and scam checks** | "Is that true?" searches the web for a verdict with the source; "Is this a scam?" checks a message or letter. |

### South African languages
| | |
|---|---|
| **Translate** | All 11 written official languages. **Offline** between English, Afrikaans, isiZulu, isiXhosa, Sepedi, Sesotho, Setswana, siSwati and Xitsonga (NLLB-200 SA edition, 524 MB), plus **Tshivenda → English** (OPUS-MT). isiNdebele and English → Tshivenda use your online AI. |
| **Live interpreter** | Face-to-face conversation, turn by turn, spoken or typed, with a big-text view the other person can read. |
| **Live translation** | **Listen** mode: continuous one-way translation of a speaker, lecture or radio, into your ear or as captions. |
| **Speaking the languages** | Uses whichever text-to-speech engine on the phone has the language (Google or Qfrency; see [docs/VOICES.md](docs/VOICES.md)); with none, the interpreter shows the text in big type instead. |

### See and do
| | |
|---|---|
| **Look and do** | "Save this card" → contact; poster → calendar event; Wi-Fi card → join network; receipt → note. |
| **Read a page** | "Read this page to me" reads a whole page, letter, menu or label word for word, and says how to move the camera if part is cut off. |
| **Count money** | "Count my money" names South African notes and coins. |

### Accessibility
| | |
|---|---|
| **Assistive mode** | For blind and low-vision users: hazards first, clock-position directions, exact text reading, optional automatic "glance checks". |
| **Captions & cues** | Live captions, tones and vibration when the assistant starts, stops or hears the wake word. |
| **Appearance** | Light, dark or follow the phone, and nine colour pairs. |

### Everyday tools
| | |
|---|---|
| **Phone tools** | Timers, Pomodoro, reminders, calendar, notes, clipboard. |
| **Plan** | A month calendar with today's events, timers and reminders; add a timer or a meal from it. |
| **Meals** | Scan a plate or a barcode for calories and macros, a daily goal and a week chart. |
| **Grocery trolley** | A running total in rand against your budget: scan price labels, add by hand or by voice, check your change. |
| **Location reminders** | "Remind me to buy bread when I get to Checkers" / "…when I'm back here". |
| **Weather warnings** | A morning notification on rainy or very hot days, from your last rounded location. |
| **Memory** | "Remember that my keys are in the blue bag"; it also learns lasting facts from conversations. |
| **Your documents** | Add a manual, recipe or guide (PDF or text) and ask about it. |
| **Notifications** | Reads notifications aloud from the apps you choose; answer or hang up calls by voice. |
| **SOS** | "Help" / "SOS": a 5-second countdown you can cancel, then a text with your location to your emergency contact. |
| **Device health** | Phone temperature and battery on Home; the camera screen warns when the phone gets warm and slows the video when hot. |
| **History** | Every conversation saved on the phone, and a log of every action the assistant took ("What Ubuntu Vision did"). |
| **Help** | "What can I say?" lists 21 example commands (tap one to try it); a welcome tour for new users, replayable from More. |

### Privacy and data
| | |
|---|---|
| **Privacy pause** | "Stop looking" (or the eye on the camera screen) cuts the camera off completely until "you can look again". |
| **App lock** | Fingerprint, face or PIN to open the app, and optionally again for private screens. |
| **Back up** | One encrypted file with your data, to restore on this or another phone. |
| **Data saver** | One small frame every 3 seconds instead of one a second (~85% less video data), and smaller photos: on mobile data, always or never. |
| **Share view** | Watch the camera in a browser or OBS on the same Wi-Fi (secret link, off by default). |

## Works with no signal

With the offline packs downloaded (**More → Offline & data**), most of the app keeps working in airplane mode or
during load-shedding when the towers are down. Tested on the S21 on 1 Dec 2026.

| Works offline | Needs |
|---|---|
| Talking to the **offline brain** (questions, follow-ups, "what am I looking at") | Offline brain pack (2.6 GB) and Android's on-device English speech (the app asks Android to fetch it on Wi-Fi) |
| **Translate** and the **interpreter** in nine languages | Offline translator pack (524 MB) |
| Natural voices (Sarah, Adam, Michael), "Hear it again" | Natural voices pack (330 MB) |
| Reading text with the camera, timers, notes, the trolley, Plan, meals history | Nothing extra |
| Weather, web search, news, prices | Not offline: the app says it's offline instead of guessing |

The screens show when there's no internet ("Offline brain" in the camera bar, a line on Home, "Online, but there's
no internet now" for translation routes). Gemma knows less than the online AIs, especially about South Africa; the
online AI is used whenever there's signal.

## Get the app

- **Releases**: every release of `master` publishes an APK on the repo's [Releases](../../releases) page
  (`UbuntuVision-<version>-build<N>.apk`). Download it on the phone and install it (allow "Install unknown apps"
  for your browser or files app when asked).
- **Installed a version up to 0.13.0? Reinstall once.** Releases after 0.13.0 are signed with the app's own private
  key (earlier APKs used a public sample key), so Android won't install them over an older APK ("App not
  installed" / "package conflicts"). Before updating: **More > Safety & privacy > Back up** (save the file somewhere
  you can reach), uninstall Ubuntu Vision, install the new APK, then **Restore** the backup. After that, updates
  install normally again. The release certificate's SHA-1 is
  `89:91:BF:94:C2:AB:D7:9B:12:E7:36:EE:D5:DF:50:6A:7A:3A:77:D1`.
- Or [build it yourself](#build-from-source).

## Setup

1. **An AI key** (one is enough): a free **Gemini** key from <https://aistudio.google.com/apikey> in
   **More → AI & voice** (or in the welcome tour). OpenAI and Claude keys go in the same place.
2. **Permissions**: microphone and camera ("While using the app"). **More → Phone tools & alerts →
   Permissions** has an Allow for notifications, calendar, location and SMS (for SOS).
3. **Offline packs** (optional, over Wi-Fi): **More → Offline & data** has the natural voices and the offline brain.
   The **offline translator** (NLLB-200 SA edition) isn't hosted for download yet; for now it's installed from a
   computer with `sa-translate/tools/sideload.ps1 -Pack nllb-sa`, as is the Tshivenda → English pack.
4. **Glasses** (optional): turn on **Developer Mode** in the Meta AI app, then tap **Your glasses** on Home (or
   **Connect my glasses** in the welcome tour).

## Using it

- **Start**: tap **Ask with the phone camera** on Home, the round talk button beside the tabs, or the
  **Ask Ubuntu Vision** tile. With OpenAI or Claude, begin with "Ok Vision".
- **Ask about what you see**: "What's in front of me?", "Read this page", "Count my money".
- **Translate**: "How do you say 'where is the station' in isiZulu?", "Interpret for me in Sesotho",
  "Translate the lecture from isiXhosa".
- **Do things**: "Set a 10-minute timer", "Remind me to call mom at 6pm", "Remind me to buy milk when I get
  to Pick n Pay", "Add lunch with Sipho tomorrow at 1", "Save this card", "Is that true?".
- **Privacy**: "Stop looking" / "You can look again", or the eye on the camera screen.
- **Back** always returns to the previous screen.

## Settings at a glance

Settings are on the **More** tab (Languages has its own tab).

| Page | What's there |
|---|---|
| **AI & voice** | AI backend, keys and models, assistant voice and speed, web search, wake word, your instructions |
| **Accessibility & display** | Captions & cues, appearance (theme and colour), assistive mode |
| **Phone tools & alerts** | Permissions, alerts (timers, reminders, location reminders, weather warnings), read notifications aloud |
| **Safety & privacy** | App lock, emergency contact, camera (video to AI, share view), back up, restore or delete my data |
| **Offline & data** | Data saver (on mobile data, always, never) and the packs: natural voices, offline translator, offline brain |
| Your things and help | What can I say?, replay the welcome tour, conversation history, What Ubuntu Vision did, memory, grocery trolley, photos, your documents |

## Privacy: what's stored where

Everything stays **on the phone**, in the app's private storage (deleted when you uninstall), unless noted.

| Data | Where | Leaves the phone? |
|---|---|---|
| API keys, settings | App preferences | Only to the service each key belongs to |
| Conversations, notes, memories | App files (`files/*.json`) | Text goes to your chosen AI while you use it; nothing with the offline brain |
| Location reminders | `files/nudges.json` (text, place name, coordinates) | No. Looking up a place name sends only that name to the phone's map service |
| Offline packs (voices, translator, brain) | App files | No |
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
   On-phone check of every screen: [`docs/UI_CHECK.md`](docs/UI_CHECK.md).

**Versioning**: `appVersionName` in `gradle.properties` is the version; the build number is the git commit
count.

## Project layout

```
app/src/main/java/com/meta/wearable/dat/externalsampleapps/cameraaccess/
  gemini/       Gemini Live session (voice + vision), audio, and the session view model
  chat/         OpenAI and Claude backends, streaming, web search, voice loop, offline speech
  offline/      The offline brain (Gemma 4 E2B on LiteRT-LM), its download and phone tools
  voice/        Natural voices (Kokoro on sherpa-onnx), the shared phone voice, speed
  tools/        Phone tools, Look and do, read page, fact and scam checks, SOS, location reminders
  assist/       Assistive mode, captions/cues feedback, privacy pause, heat guard
  sa/           South Africa first: money counting and local tools
  everyday/ food/   Weather warnings, trolley, meals and barcodes
  translate/    The translate and interpreter voice tools
  interpreter/  Live interpreter and live translation
  memory/ history/ settings/ security/ util/
  openclaw/     OpenClaw (Gemini Live plus actions in other apps)
  ui/           Compose screens and the Ubuntu Vision theme
  stream/ wearables/ phone/   Glasses and phone camera, view sharing (MJPEG)
sa-translate/   South African translation engine (git subtree of the sa-translate repo):
                NLLB-200 + OPUS-MT on ONNX Runtime, tokenizers, model packs, conversion tools
docs/           Voices, on-device AI, glasses SDK notes, mockups, videos, store listing
```

## Branches, CI and releases

- **`develop`**: day-to-day work, merged in through pull requests from feature branches.
- **`master`**: releases only, through a release pull request from `develop`.
- **CI** (GitHub Actions) runs on pull requests into `master`, on `master`, and by hand (`workflow_dispatch`) on any
  branch: unit tests, a debug build, and the signed release APK with a check of its certificate. Each passing push
  to `master` publishes a GitHub release with the APK. If CI can't download Meta's SDK, add a repository secret
  `GPR_TOKEN` (classic PAT with `read:packages`).

## Roadmap

[`TODO_NEXT.md`](TODO_NEXT.md) is the open to-do list, [`CHANGELOG.md`](CHANGELOG.md) what each version changed,
[`PROGRESS.md`](PROGRESS.md) the full project state, [`LAYOUT_TODO.md`](LAYOUT_TODO.md) the layout checklist,
[`FEATURE_ROADMAP.md`](FEATURE_ROADMAP.md) ideas from other glasses projects, and
[`docs/FEATURE_RESEARCH.md`](docs/FEATURE_RESEARCH.md) what users ask for. Next up: home screen widgets, a default
setup that suits most people, a South African-trained offline AI, clearer backups, SOS refinements (what's sent,
live tracking, airtime workarounds), and Tshivenda in the offline translator.

## Credits and licenses

See [`CREDITS.md`](CREDITS.md). OpenVision is MIT (`LICENSE-OpenVision`). The glasses code comes from Meta's
sample via VisionClaw and is covered by Meta's Wearables Developer Terms. NLLB-200 is CC-BY-NC 4.0, so offline
translation with it is for personal, non-commercial use; OPUS-MT models are CC-BY 4.0; Gemma is under Google's Gemma
terms; the Kokoro voices are Apache 2.0.
