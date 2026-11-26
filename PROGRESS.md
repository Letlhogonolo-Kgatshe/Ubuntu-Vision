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
| R4 | Theme (OpenVision colours, light/dark, choice in Settings) | ⬜ | |
| R5 | Faster responses (warm-up, caching, smaller frames, streaming) | ⬜ | |
| R6 | Separate language repo with the SA translation engine, connected to the app | ⬜ | |
| R7 | Research: Reddit wish-lists + existing repos → best / most used / unique / niche / underrated / hidden gems / friction removers | ⬜ | |
| A | SOS + emergency contact in Settings (later: learned from messages / connected apps) | ✅ | Countdown + cancel + SMS with location; not sent for real in testing |
| B | Read notifications aloud, per-app allow list in Settings | ✅ | Needs Notification access; off by default |
| C | Install Python, convert Tshivenda / isiNdebele models, add them | ⬜ | Answered: yes |
| D | Online SA voices: recommendation + list of options | ✅ | Chose Qfrency: app now picks the engine that has each language; "Get SA voices" button. You install/buy voices |
| E | Location nudges with background location (+ where location data is stored) | ⬜ | Answered: yes |
| F | Glasses SDK 0.4 → 0.9: on hold; write up what it gains | ✅ | docs/GLASSES_SDK_0.9.md; upgrade on hold |

## Round 1 items
| # | Feature | Status | Notes |
|---|---|---|---|
| 1 | Slim build: arm64-only native libs, R8 shrinking for release | ✅ | 246 MB → 145 MB debug, 78 MB release |
| 2 | Glasses audio: HFP mic/speaker at session start; phone mode on loudspeaker | ⬜ | Needs glasses to fully test |
| 3 | Glasses auto-reconnect + "put your glasses on" placeholder | ⬜ | Needs glasses to fully test |
| 4 | Live captions toggle, haptics, earcons | ⬜ | |
| 5 | Live translation mode (continuous, in your ear) | ⬜ | |
| 6 | Assistive mode (low vision) | ⬜ | |
| 7 | Fact-check | ⬜ | |
| 8 | Glasses/phone camera toggle | ⬜ | |
| 9 | Quick Settings tile + shortcut | ⬜ | |
| 10 | Temple tap pause/resume (if the SDK exposes it) | ⬜ | |
| 11 | Stream the camera to a browser / OBS | ⬜ | |
| 12 | Layout leftovers | ⬜ | |

## Branches
From 26 Nov 2026 ~06:40 all work goes to **`develop`**; `master` is left as-is (no merges). CI builds `develop`
on every push; releases are only published from `master`.

## Needs Letlhogonolo (nothing below blocks other work)
1. **Claude**: paste your Anthropic API key in Settings → AI backend → Claude, then tap Test connection.
2. **Qfrency voices**: install "Qfrency TTS" from the Play Store and buy the voices you want (isiZulu, isiXhosa,
   Sepedi, Tshivenda, isiNdebele...). The app uses them automatically.
3. **isiNdebele / Tshivenda offline (MADLAD-400)**: this PC has 7.6 GB RAM, too little to convert the 3B model
   (~12 GB needed). Choose: (a) convert on a bigger machine / free Colab, (b) use an existing third-party
   int8 ONNX copy from Hugging Face (not Google's own upload), or (c) stay online-only for these two.
   Tshivenda → English (OPUS-MT) can be converted here and will be added.
4. **CI**: if a build fails to download Meta's SDK, add repo secret `GPR_TOKEN` (classic PAT, read:packages).
5. **Testing that needs you**: SOS (real text to your contact), notification reading (grant access),
   Look and do with a real card/poster/Wi-Fi card, glasses features when the glasses arrive.
