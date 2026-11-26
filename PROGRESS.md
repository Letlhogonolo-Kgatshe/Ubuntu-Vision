# Remaining work: progress

Worked through autonomously, no-input items first; each item is committed and pushed to the private repo.
Questions go in chat; if there's no answer within 30 minutes, progress is saved and work moves on.

Status: ✅ done · 🔨 in progress · ⏳ waiting for input · ⏭ on hold · ⬜ not started

## Round 2 (26 Nov 2026, 05:00)
| # | Item | Status | Notes |
|---|---|---|---|
| R1 | App version + build number in the APK | ✅ | 0.6.0, build = commit count; shown in Settings |
| R2 | CI workflow: build check on every push/PR; publish a GitHub release with the APK when master passes | 🔨 | Fixed gradlew permission; first green run pending |
| R3 | Proper README | ✅ | Features, setup, usage, privacy table, build, CI |
| R4 | Theme (OpenVision colours, light/dark, choice in Settings) | ✅ | Teal + saffron palette, light/dark/follow phone, optional wallpaper colours; Settings > Appearance |
| R5 | Faster responses (warm-up, caching, smaller frames, streaming) | 🔨 | Claude streams and speaks sentence by sentence; prompt caching on its instructions; camera frames 1024 px / JPEG 80 (~35% fewer image tokens). Gemini Live already streams. Left: OpenAI streaming |
| R6 | Separate language repo with the SA translation engine, connected to the app | ✅ | Private repo sa-translate, included as git subtree `sa-translate/` (:satranslate module); Tshivenda → English pack converted |
| R7 | Research: Reddit wish-lists + existing repos → best / most used / unique / niche / underrated / hidden gems / friction removers | ✅ | docs/FEATURE_RESEARCH.md; next: data saver, privacy pause, whole-page reader, call my helper, load-shedding |
| A | SOS + emergency contact in Settings (later: learned from messages / connected apps) | ✅ | Countdown + cancel + SMS with location; not sent for real in testing |
| B | Read notifications aloud, per-app allow list in Settings | ✅ | Needs Notification access; off by default |
| C | Tshivenda / isiNdebele | ✅ | Decided 26 Nov: online-only (MADLAD-400 too big to convert on this PC). The small Tshivenda → English OPUS-MT model may still be added offline |
| D | Online SA voices: recommendation + list of options | ✅ | Chose Qfrency: app now picks the engine that has each language; "Get SA voices" button. You install/buy voices |
| E | Location nudges with background location (+ where location data is stored) | ✅ | "Remind me … when I get to X / here"; Settings > Location reminders explains storage (on-phone only) and asks for "all the time" |
| F | Glasses SDK 0.4 → 0.9: on hold; write up what it gains | ✅ | docs/GLASSES_SDK_0.9.md; upgrade on hold |

## Round 1 items
| # | Feature | Status | Notes |
|---|---|---|---|
| 1 | Slim build: arm64-only native libs, R8 shrinking for release | ✅ | 246 MB → 145 MB debug, 78 MB release |
| 2 | Glasses audio: HFP mic/speaker at session start; phone mode on loudspeaker | ⬜ | Needs glasses to fully test |
| 3 | Glasses auto-reconnect + "put your glasses on" placeholder | ⬜ | Needs glasses to fully test |
| 4 | Live captions toggle, haptics, earcons | ✅ | Settings > Captions & cues: captions on/off, tones and vibration on start / stop / wake word |
| 5 | Live translation mode (continuous, in your ear) | ✅ | Interpreter "Listen (live)" mode: one-way, into your ear or captions-only with no listening gaps; voice: "translate the lecture from isiZulu" |
| 6 | Assistive mode (low vision) | ✅ | Settings > Assistive mode: hazard-first, clock-position, exact text reading (all backends); optional Gemini Live glance checks every 15/30/60 s |
| 7 | Fact-check | ✅ | "Is that true?" / "fact-check that": web search + verdict (True … Can't verify) with the source, any backend |
| 8 | Glasses/phone camera toggle | ⬜ | |
| 9 | Quick Settings tile + shortcut | ✅ | "Ask OpenVision" tile (edit Quick Settings to add it) and long-press app-icon shortcut: open the camera and start the assistant |
| 10 | Temple tap pause/resume (if the SDK exposes it) | ⬜ | |
| 11 | Stream the camera to a browser / OBS | ✅ | Settings > Camera > Share view: MJPEG on the same Wi-Fi, secret link, up to ~15 fps; respects privacy pause. Not tested with OBS yet |
| 12 | Layout leftovers | ⬜ | |

## Branches
From 26 Nov 2026 ~06:40 all work goes to **`develop`**; `master` is left as-is (no merges). CI builds `develop`
on every push; releases are only published from `master`.

## Needs Letlhogonolo (nothing below blocks other work)
1. **Claude**: paste your Anthropic API key in Settings → AI backend → Claude, then tap Test connection.
2. **Voices**: free: install the sherpa-onnx Afrikaans / Setswana engines (Languages screen button); paid:
   Qfrency TTS for the other languages. The app uses whichever is installed.
3. ~~isiNdebele / Tshivenda offline~~: decided, online-only (Tshivenda → English is offline via the new pack).
4. **CI**: if a build fails to download Meta's SDK, add repo secret `GPR_TOKEN` (classic PAT, read:packages).
5. **Tshivenda → English model hosting**: the converted files (~125 MB) can't download from a private repo.
   Choose: (a) make `sa-translate` public and I attach them to a release, (b) upload to your Hugging Face
   account, or (c) keep sideloading (I'll copy them to the phone over USB).
6. **Next features that need an answer** (docs/FEATURE_RESEARCH.md): "Call my helper": who should it
   video-call? Load-shedding alerts: an EskomSePush API key and your area.
7. **Testing that needs you**: SOS (real text to your contact), notification reading (grant access),
   Look and do with a real card/poster/Wi-Fi card, location reminders (allow location "All the time"),
   the Quick Settings tile (add it to your tiles), OBS/browser sharing, light/dark theme on every screen,
   glasses features when the glasses arrive.

## Still open (no input needed, next up)
- OpenAI replies: stream sentence by sentence like Claude.
- Glasses items 2, 3, 8, 10: code waits for the glasses to test against.
- Release APK smoke test on the S21 when it's connected.
