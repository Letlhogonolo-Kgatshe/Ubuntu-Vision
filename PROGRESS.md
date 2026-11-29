# Project state (29 Nov 2026)

Version **0.13.0** (29 Nov 2026); the app is **Ubuntu Vision** since 0.12. Behind-the-scenes video and how it was made:
[`docs/video/`](docs/video/README.md).

The one place to pick the project up from. Open work: [`TODO_NEXT.md`](TODO_NEXT.md) · layout:
[`LAYOUT_TODO.md`](LAYOUT_TODO.md) · features: [`FEATURE_ROADMAP.md`](FEATURE_ROADMAP.md) · changes:
[`CHANGELOG.md`](CHANGELOG.md) · licences: [`LICENSES.md`](LICENSES.md) · designs: [`docs/mockups/`](docs/mockups/).

## Where things are
| What | Where |
|---|---|
| App repo | `C:\Users\tlhog\AndroidStudioProjects\OpenVisionAndroid`, GitHub `Letlhogonolo-Kgatshe/OpenVisionAndroid` (private) |
| Language engine | `sa-translate` repo (private), included here as a git subtree in `sa-translate/` (Gradle module `:satranslate`, package `za.openvision.satranslate`) |
| Videos | [`docs/video/`](docs/video/README.md); the scripts that make them are in `tools/video/` |
| Mockups (live, clickable) | "Ubuntu Vision app mockup" design canvas in the owner's Claude account: https://claude.ai/artifact/LnvJR6BVr4KL6sYu3mPtax (pages: v2 ideas, full app dark, full app light, explorations) |
| Mockup images | `docs/mockups/` (1 directions, 2 full app dark, 3 light, 4 v2 ideas, 5 the app on the S21), regenerate with `tools/render_boards.py` |
| Model conversion | `C:\Users\tlhog\AndroidStudioProjects\model-convert` (Python venv `.venv`, staged packs in `out/push/`) |
| Releases | GitHub releases, published by CI from `master` only. Latest: **0.7.0 (build 76)** |

## Branches and rules
- Work goes to **`develop`** (or a short-lived feature branch off it, merged then deleted). Never push or merge to
  `master`: the owner merges a `develop` → `master` release PR. Keep branches in sync and delete merged ones.
- `develop` = **f2e1bbe** plus the docs commit that added this file; it holds everything since 0.7.0.
- Commits end with `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`; author Letlhogonolo Kgatshe.
  PR bodies end with "🤖 Generated with [Claude Code](https://claude.com/claude-code)".
- **Mockups first**: anything that changes the UI is designed on the canvas and approved before it's built.

## Build and test
- JDK 17: `export JAVA_HOME="/c/Program Files/Java/jdk-17"`; `./gradlew :app:assembleDebug`, unit tests
  `./gradlew :app:testDebugUnitTest` (SentenceSplitter, SaPhoneNumbers, CameraPrivacy, InputChecks).
- Phone: Galaxy S21, package **`com.openvision.android`**; adb at `$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe`
  (prefix phone paths with `MSYS_NO_PATHCONV=1` in Git Bash). Install `adb install -r -d app-debug.apk`.
- On-phone tests: build `:app:assembleDebugAndroidTest`, `adb install -r -t` the test APK, then
  `adb shell am instrument -w -e class com.meta.wearable.dat.externalsampleapps.cameraaccess.ToolSmokeTest com.openvision.android.test/androidx.test.runner.AndroidJUnitRunner`
  (10/10 pass on 27 Nov). **Never `connectedDebugAndroidTest`**: it uninstalls the app and wipes its data.
  `AccessibilityAuditTest` is the ATF audit.
- Debug builds allow `adb shell run-as com.openvision.android …`; release builds don't. CI release APKs are signed
  with the repo's sample keystore, so they install over debug builds with `-r -d`.
- Language packs are sideloaded with `sa-translate/tools/sideload.ps1`. On the phone now: **NLLB-200 SA edition**
  (513 MB). The full NLLB pack and the OPUS-MT Tshivenda → English pack were removed (owner's requests); Tshivenda
  is to be added into the NLLB SA edition (TODO_NEXT §8).
- Editing tips: change Kotlin with small Python scripts (`model-convert/.venv/Scripts/python.exe -I`) rather than
  heredocs with quotes; Gemini for one-off requests is `gemini-3.8-flash` with a busy fallback to another Flash model.

## What's built (since 0.7.0, on `develop`)
- **New look** from the approved v2 mockups: Home (stat chips, calories arc, Glasses/Timer cards, tip, My Day),
  floating tab bar Home · Plan · Languages · More with a round ✦ talk button, Welcome on first run only.
- **Plan** (month calendar + day sheet, add sheet, hold to delete), **Meals** (photo scan, barcode via ML Kit +
  Open Food Facts, goal, edit), **Timer** (typed minutes, presets, recent timers, spoken alerts), **Appearance**
  (nine colour pairs), **Photos** gallery, **Your documents** (PDF/text, search by voice).
- **Voice tools** added: log_meal, count_money, explain_document, grocery_total, share_trip, hearing_boost,
  call_control, find_object, daily_briefing, search_documents (plus the 0.7.0 set).
- **SA first**: code-switching and SA panic phrases in every backend's prompt; Rand counting; paperwork in your
  language; trolley total with budget; share my trip; SOS records a minute of audio; faces blurred when sharing.
- **Camera**: CameraX preview, 1280×960 frames, full-resolution stills, Read tile, Try-saying chips, tool cards,
  swipe to switch camera, reconnect + "put your glasses on"; phone mode on the loudspeaker.
- **Validation**: `util/InputChecks.kt` (keys, host/port, names, times) and tool-argument checks.

Code map for the new parts: `ui/MainShell.kt` (tabs, Home), `ui/PlanScreen.kt`, `ui/MealsScreen.kt`,
`ui/TimerScreen.kt`, `ui/LibraryScreens.kt` (Photos, Documents), `ui/LanguagePill.kt`, `ui/ScreenParts.kt`,
`food/Meals.kt`, `sa/SaFirst.kt`, `everyday/Everyday.kt`, `assist/Privacy.kt`, `assist/Extras.kt` (audio routing,
tool cards, gallery, documents), `tools/AlertStore.kt` (timers/reminders store, `AppEvents`).

## Decisions (owner)
- NLLB: the trimmed "SA edition" (95.1 % identical to the full model, 98.96 chrF, 525 MB) is the one to use;
  keep sideloading the Tshivenda model; Tshivenda/isiNdebele otherwise online-only.
- Natural voices (Kokoro) built 27 Nov (`voice/`). On hold: "Call my helper" until the glasses arrive. On-device AI: Gemma 4 E2B benchmarked on the S21
  (27 Nov 2026: 14 tokens/s CPU, 16–17 GPU, `docs/ON_DEVICE_AI.md`): go, built 28 Nov as the "Offline brain" backend (follow-ups: TODO_NEXT §5). Dropped: load-shedding alerts; wallpaper (Material You) colours.
- Claude backend is built; the owner adds their key when ready. Repos stay private.
- UI direction: Home from "Glanceable home" (WHOOP/Oura), camera from "Calm glass"; inspiration from BitePal
  (meals), Opal (timer), Structured (plan), Apple-style colour pairs.

## Needs the owner
See `TODO_NEXT.md` §2: real conversations per backend, weather in the briefing with the app open, Notification
access for calls, SOS / share-trip with a real contact, meal photo and barcode, light theme, the glasses.
CI: if Meta's SDK download fails, add the `GPR_TOKEN` repo secret (classic PAT, read:packages).
