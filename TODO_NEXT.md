# Next to-do (updated 27 Nov 2026)

Only what's still open. Done work is in [`CHANGELOG.md`](CHANGELOG.md); feature status per item is in
[`FEATURE_ROADMAP.md`](FEATURE_ROADMAP.md); layout checks are in [`LAYOUT_TODO.md`](LAYOUT_TODO.md); the full
project state is in [`PROGRESS.md`](PROGRESS.md).

## 1. Release
- [x] Next release: the ML Kit size cut (released as 0.10.0 build 167, 28 Nov) (§9.2) once its release build is tested on the S21 (0.9.0 build 127 is
      146 MB because the natural voices engine added 25 MB)

## 2. Testing that needs the owner (on the S21)
- [ ] **A real conversation** with each backend (Gemini Live, Claude, OpenAI): ask for a briefing, count a real
      banknote, explain a real letter, log a real meal by photo, "what's on my calendar", "where are my keys"
- [ ] **Daily briefing weather**: say "brief me" with the app open (automated tests run in the background, where
      Android gives no location, so the weather line couldn't be checked)
- [ ] **Calls by voice**: allow Notification access (More → Phone tools & alerts), then "answer" / "hang up"
- [x] **Share my trip and SOS**: they send real texts to the emergency contact; try once with someone who knows (owner tested OK 28 Nov)
- [ ] **Meal scan and barcode** with the phone camera; **Photos** and **Your documents** (import a PDF)
- [ ] **Timer alert spoken aloud** with the screen off
- [ ] **A Claude reply in the natural voice** (AI & voice → Claude, then ✦): should answer in the chosen voice
- [ ] **Light theme and every colour pair** on the new screens (Home, Plan, Meals, Timer)
- [ ] **Glasses** (when they arrive): HFP audio routing, auto-reconnect, `VideoQuality.HIGH`, battery,
      DAT SDK 0.9 upgrade if streaming fails ([`docs/GLASSES_SDK_0.9.md`](docs/GLASSES_SDK_0.9.md))

## 3. Mockups and design (canvas: "OpenVision app mockup" design artifact; images in `docs/mockups/`)
- [ ] **Keep the canvas in step with the app**: the v2 boards still show the old Plan (week strip, no month view),
      the timer without typed minutes, and the dropdown without pills; update them, then re-render
      (`tools/render_boards.py`) and add a `6-…` folder for each new version
- [ ] **Mockups first for new features** (the owner's rule): design on the canvas and get approval before building
      anything below that changes the UI
- [ ] Mock up: Settings pages in the v2 style (cards instead of collapsible headers), Meals week chart, Grocery
      trolley screen, Scam check result card, "What OpenVision did" activity log, app-lock screen
- [ ] Screenshot every release on the S21 into `docs/mockups/5-app-on-s21/` (status bar cropped, no personal data)

## 4. Small fixes still open
- [x] **Accessibility page follow-ups** (done 28 Nov: stop motion in orb/voice/overlay, tab labels capped at 120%, steppers first):
      - Make `VoiceOrb.kt`, `VoiceScreen.kt` and `GeminiOverlayView.kt` read `LocalStopMotion` and hold still
        (Stop motion / Seizure safe set it; Material's own small transitions still run)
      - Tab bar at big text (`MainShell.kt`): "Languages" is clipped from 125% up; cap the label size or drop
        labels to icons there
      - Text size `+`/`−` move down the page as the text above them grows, so quick repeated taps miss; keep the
        row in place (scroll by the height change) or put the steppers first
- [x] **SMS for SOS permission row** on the Permissions card (✓ Allowed / Allow / Open settings), like the others (done 27 Nov)
- [ ] **UI implementation check**: a repeatable checklist run of every feature against README/CHANGELOG
      (`ToolSmokeTest` covers the voice tools; add Home, Plan, Meals, Timer screen checks)
- [x] Update the v2 Interpreter mockup and the app's screenshots in `README.md` (screenshots done 28 Nov: `docs/mockups/10-app-0.11/`; Interpreter mockup still old)

## 5. Ideas from the owner's other apps (worth doing here)

### Security (from HustleHub+, Collective, Cyber Aware Chatbot)
- [x] **Encrypt the API keys at rest** with an Android Keystore key (done 27 Nov: AES-GCM, old plain keys migrated)
- [x] **App lock** with fingerprint / face (Collective's `AppLock`): optional, on launch and after a minute away
      (done 27 Nov)
- [x] Also ask for the fingerprint before showing keys, faces, memories, SOS recordings and documents (needs app lock)
      (done 28 Nov, branch `sensitive-lock`: "Also lock private screens", 5 minutes per check, `security/PrivateLock.kt`)
- [x] **Confirm before acting on the outside world**: a spoken "yes" before `share_trip` sends texts, before
      `call_control` answers, and before Look and do saves; SOS keeps its countdown (done 28 Nov: `tools/SafetyGuards.kt`)
- [x] **Prompt-injection guard**: web results, documents, notifications and photos are data, never instructions;
      tool results that ask the AI to call another tool are ignored; say so in every backend's prompt (done 28 Nov:
      `Untrusted.PROMPT` + "untrusted content" markers)
- [x] **Duplicate-action guard** (HustleHub's double-booking lock): the same tool with the same arguments within
      10 s runs once (no double timers, double texts or double meals) (done 28 Nov: 60 s for trip texts and Look and
      do saves, 15 s for call buttons, 10 s for timers, reminders, calendar adds, notes, meals; SOS never blocked)
- [x] **Clean logs**: never log keys, tokens, phone numbers or message text (OpenClaw logs its session key today);
      strip line breaks from logged values (done 27 Nov: `util/Redact`)
- [x] **Network**: turn off app-wide cleartext HTTP; allow plain HTTP only for the user's OpenClaw host on the
      local network (network security config), everything else HTTPS (done 27 Nov: localhost and .local / .home.arpa /
      .lan names only; bare LAN IPs need https or a .local name)
- [x] **"Delete all my data"** (Collective's account deletion): one button that wipes conversations, memories,
      faces, meals, photos, documents, SOS clips and settings, with a clear confirmation (done 28 Nov: Settings →
      Safety & privacy; keeps or removes downloaded packs; fingerprint check; restarts to first run)
- [x] **Export / back up my data** (Ascend's sync idea): an encrypted file the owner keeps, and restore from it
      (done 28 Nov, branch `backup-restore`: Settings → Safety & privacy; passphrase, PBKDF2 + AES-256-GCM; keys opt-in;
      restore replaces after a check and restarts)
- [x] **Security notes** `docs/SECURITY.md`: threat model (lost phone, stolen key, malicious web page, bystanders), (done 28 Nov: `docs/SECURITY.md`, with open items)
      what's stored where, and the controls (like HustleHub's threat-model table)
- [x] **CI security checks**: Android Lint security rules, dependency vulnerability scan, and a secret scan on (done 28 Nov: `.github/workflows/security.yml`)
      every push (HustleHub runs `npm audit`, ESLint security and Semgrep)

### Usability (from Collective, Penny Wise, Salimboji)
- [x] **A switch per kind of alert** (timers, reminders, notifications aloud) in one place (done 28 Nov, branch `alert-switches`)
- [x] **Turn permissions off again** (owner, 28 Nov): "Turn off" on each allowed row of the Permissions card; Android 13+ revokes when the app closes, special access opens Android's settings (done 28 Nov, branch `alert-switches`)
- [x] **Store readiness** (Collective): POPIA privacy policy, Data safety answers, store listing (drafts done 28 Nov in
      [`docs/store/`](docs/store/README.md); the owner's to-do list is there: signing key, contact details, hosting,
      feature graphic and screenshots, Play declarations)
- [x] reduce thee size offor you in plan page , make the tiles smaller in pill form (done 27 Nov: small pills, icon · name · minutes)
- [x] fix the timer to adjust, if  i enter 99999 minutes , it should show the years, months, weeks, days, hours, minutes, seconds appropriate for the time specified (done 27 Nov: up to 9,999,999 min; 99999 shows "2mo 1w" and "2 months, 1 week, 2 days, 10 hours and 39 minutes"; a month counts as 30 days)

### Features (from SAFE, Entice Feed, Cyber Aware Chatbot, Salimboji, Smart-X)
- [x] **Scam check** (Cyber Aware + SA scams): "is this a scam?" on a message, notification, email or letter in
      view: SARS/bank/courier phishing, OTP requests, fake job offers; reply with the red flags and what to do
      (done 28 Nov: `tools/ScamRules.kt` local red flags + `scam_check` tool; result card still to design)
- [ ] **Weather alerts** (Entice Feed's Open-Meteo): rain or heat warnings for the day in the briefing and as alerts
- [ ] **Smart suggestions** (Smart-X's "what to do next"): Home suggests the timer, interpreter pair or reminder
      you usually use at this time
- [x] **"What OpenVision did" log** (Cyber Aware's activity log): every tool the assistant ran, when and with what
      result; clearable (done 28 Nov: `tools/ActivityLog.kt`, Settings → What OpenVision did; on the phone only,
      500 actions / 30 days, redacted; cleared by Delete all my data)

## 6. On hold / decided (don't start without the owner)
- ⏸ "Call my helper" until the glasses arrive
- ⬜ On-device AI (Gemma): see §7. Gemma 4 is Apache 2.0, so there is no licence to accept any more; the owner only
      has to agree to the download size

## 7. Offline AI: Gemma 4 on the phone (researched and benchmarked 27 Nov 2026: **go**)
The owner's plan, checked against the docs. **Corrections first:**
- MediaPipe's Android `LlmInference` API is **deprecated**; use its successor **LiteRT-LM** (Kotlin API, `.litertlm` files)
- The E4B file is **3.65 GB** (not 2.5 GB); Google's own numbers are for an S26 Ultra (E4B GPU about 22 tokens/s,
  E2B about 52). **Measured on the S21** ([`docs/ON_DEVICE_AI.md`](docs/ON_DEVICE_AI.md)): E2B runs at about
  14 tokens/s on CPU (1.8 GB) and 16–17 on the Mali GPU (2.5 GB), first word in 0.4–3 s, no heat warnings.
  **Stay on E2B**: E4B won't fit next to the rest of the app
- The glasses camera streams at most **720×1280** (not 12 MP), at 2/7/15/24/30 fps; the glasses mic over HFP is
  **8 kHz** mono (not 16 kHz). Start HFP *before* the camera stream or audio fails silently
- `android:largeHeap` doesn't help: the model lives in native memory, not the Java heap. Skip it
- Already built, so not needed: the DAT SDK and developer mode, "Ok Vision" wake word (no Porcupine), TTS spoken
  sentence by sentence, PDF text via PdfRenderer + ML Kit OCR, document chunk search

**What's worth doing, in order:**
- [x] **"Offline brain" backend** (built 28 Nov on branch `offline-brain`, not yet tried on the S21): a fourth AI choice next to Gemini / OpenAI / Claude. The model downloads once into
      `filesDir` after the owner agrees (Wi-Fi only, resumable, shows the size), never in the APK. GPU first,
      CPU fallback; context capped at 2048 tokens; unloaded when the app is in the background. Build notes from the
      benchmark: litertlm-android 0.19.1 (0.20.0 needs a newer AGP), callback API (the Flow API needs newer
      coroutines), first GPU load 41 s once, then 4 s
  - [ ] **Try it on the S21**: download on Wi-Fi in Settings, AI & voice (or push the model by adb into
        `files/gemma/` with `run-as`), check the first GPU load notice, a few spoken questions in airplane mode
        (offline speech recognition needs the Google app's offline English pack), the CPU *Save memory* switch,
        Remove, and the fallback with Claude/OpenAI in airplane mode
  - [ ] Phone tools offline (timers, notes, calendar) through LiteRT-LM's tool calling; documents and memories
        added to the prompt only when the question needs them
  - [ ] Download as a foreground service with a notification: today it carries on while the app is open or in the
        background, pauses if Android stops the app, and resumes from where it stopped when you tap Resume
  - [ ] Mock up the Offline brain card on the canvas (built straight from the existing Settings patterns)
  - [ ] The LiteRT-LM native library adds about 22 MB to the APK (arm64 only); check the release size
- [ ] **Faster offline replies** (from the S21 benchmark; the delay you notice is the start, not the reply speed):
  - [x] Keep the GPU cache (`cache/gemma-*` files, about 1.4 GB): first GPU load 41 s without it, 4 s with it.
        Never clear it with the app's other caches (done: kept in `no_backup/gemma-cache`, apart from `cache/`)
  - [x] Keep Gemma loaded while the app is in use: load it in the background when the camera or ✦ opens; unload
        only when the app goes to the background
  - [x] GPU by default (first word 0.4–0.9 s against 0.65–1.7 s on CPU, about 15% faster); CPU when memory is tight
  - [x] Short prompts: a much shorter offline system prompt, one conversation kept going (so earlier turns aren't
        re-read), documents and memories only when the question needs them (a 580-token prompt = 1.5 s first word)
        (done: prompt under 1,000 characters, conversation restarted past 1,500 tokens; documents and memories
        aren't added yet, see above)
  - [x] Short answers: "one or two spoken sentences" in the prompt, and a cap on reply length
  - [ ] Speculative decoding (Google: up to about 1.7× faster on GPU): needs LiteRT-LM 0.20+, so first upgrade AGP /
        Kotlin; check it on the S21
  - [ ] Speak sooner: start the voice on the first short phrase rather than a whole sentence (Kokoro takes ~2.8 s
        for a short first sentence); option to use the phone's faster voice for offline answers
  - [x] Free memory: never hold Gemma (1.8–2.6 GB) and the NLLB translator at once (about 2.5 GB free when idle)
  - [x] Stay on E2B: E4B would be about 3× slower and probably won't fit in memory
- [x] **Automatic fallback** (28 Nov, branch `offline-brain`): when there's no signal or the cloud AI is busy, answer short questions offline and
      say so ("I'm offline, so this is a shorter answer")
- [ ] **Offline "what am I looking at"**: one frame from the glasses or phone, downscaled to 512 px, per question;
      never continuous
- [x] **Heat guard**: read `PowerManager.getCurrentThermalStatus()`; at "severe" stop continuous camera use, warn, (done 28 Nov: `assist/HeatGuard.kt`)
      and drop to one snapshot per question (cheap, worth doing even without Gemma)
- [ ] **Smarter document search**: EmbeddingGemma (Apache 2.0, about 200 MB RAM text-only) to find document passages
      by meaning, not just matching words. A few hundred chunks fit in a plain file with brute-force search: no
      ObjectBox or sqlite-vec needed. Load it only while searching so it never shares memory with Gemma
- [ ] **Offline Wikipedia** (for facts, not speed): Gemma E2B knows little about South Africa, so look up the matching
      article and give Gemma a few paragraphs for "who / what / where" questions only (each lookup adds ~0.5–1 s).
      Kiwix ZIM files (checked 27 Nov 2026 on download.kiwix.org):
  - [ ] Start with English "top" intros (`wikipedia_en_top_mini`, 283 MB) plus the SA-language ones, about 350 MB:
        Afrikaans 456 MB (no pictures), Setswana 29 MB, isiZulu 24 MB, Sepedi 14 MB, isiXhosa 9.6 MB, Sesotho
        5.6 MB, Xitsonga 4.4 MB, siSwati 3.7 MB, Tshivenda 2.6 MB (no isiNdebele Wikipedia exists). Bigger options:
        English top without pictures 2.6 GB, all English without pictures 49 GB
  - [ ] Later: our own South Africa set (articles in Wikipedia's South Africa categories), much smaller and more useful
  - [ ] Check licences first: Kiwix's libkiwix / libzim are GPL, so check they fit the app's licence or read the
        ZIM files another way; Wikipedia text is CC BY-SA, so credit it in Credits / LICENSES.md
  - [ ] Optional download in Settings (Wi-Fi only, shows the size), searched on the phone, works offline
- [ ] Tap on the glasses' touchpad as a trigger: check whether DAT passes it to third-party apps (unclear in docs)

**Benefit:** works with no data or signal (load-shedding, data costs), nothing leaves the phone, no API costs.
**Cost:** a 1.5–3.7 GB download, battery and heat, slower and weaker answers than Gemini, more app complexity.

## 8. From owner testing on the S21 (27 Nov 2026)
- [x] **Bug: two voices at once.** (fixed 27 Nov: SpeechFloor; check on the S21) Reading a news article in a Gemini Live session buffered, then Gemini's voice and
      the natural voice (Michael) spoke over each other. Only one voice may speak at a time: when Gemini Live is
      talking, the natural voice waits (or Read uses Gemini's voice), and starting one stops the other
- [x] **Bug: cards overlap on the camera screen.** (fixed 27 Nov; check on the S21) The "Your day" tool card, the conversation card and the
      "Camera paused" banner draw on top of each other; stack them instead. Also hide raw ids like
      "Cancelled: function-call-7507…" (say "Stopped" instead)
- [x] **Quick voice button** (built 28 Nov on branch `quick-voice`; check on the S21) on the camera / talk screen: change voice (Sarah, Adam, Michael, phone) and speed without
      going into Settings (mockup first)
- [x] **"What can I say?" list** (built 28 Nov: More > What can I say?) in the app: all quick commands, grouped (seeing and reading, time and plans, notes and
      memory, people and safety, languages, everyday), each one tappable to try (mockup first)
- [x] **Add to the daily summary**: (done 28 Nov: Settings → Phone tools & alerts → Daily summary; check on the S21) choose what "give me a summary of the day" includes (weather, calendar, markets,
      meals, reminders, news…) and add your own items (mockup first)

## 9. Efficiency: faster, lighter, less battery and data (planned 27 Nov 2026), in this order
1. [~] **One shared voice manager** (first step done: SpeechFloor keeps one voice at a time; merging the five engines still open) instead of five TextToSpeech instances (replies, alerts, interpreter, Speaker,
       natural voice): one queue, only one voice at a time. Also fixes the "two voices at once" bug (§8)
2. [x] **ML Kit from Google Play services** (text, faces, barcodes): ~24 MB smaller. *In progress: change made on
       develop, release build and phone test pending*
3. [x] **Lighter camera analysis** (done: 4 fps, resolution kept so text in frames stays readable): 640×480 at 2–5 fps normally (now 1280×960 at ~10 fps); full detail only for
       reading text, scanning and photos
4. [x] **Claude prompt caching** (tools + instructions were cached; now the conversation too): cache the long system prompt and tool list, so replies start sooner and each request
       costs much less
5. [ ] **Baseline profile** (androidx.profileinstaller + a generated profile): usually 20–30% faster startup and
       smoother scrolling
6. [ ] **Fake-glasses kit only in test builds**: move `mwdat-mockdevice` and the MockDeviceKit screens to the debug
       source set
7. [ ] **Send only the tools that fit**: ~30 tool descriptions go with every message; send the likely ones (camera
       tools only while the camera is on, etc.)
8. [ ] **Smaller photos to the AI**: compress more for simple questions; full size only for documents
9. [ ] **One shared OkHttp client** for the whole app (voices, chat, previews, downloads): reused connections
10. [ ] **One heavy model at a time**: Kokoro voices, the NLLB translator and (later) Gemma never loaded together;
        each unloads when idle (the voices already do)
11. [ ] **Save in the background**: history, memories, meals and meetings written off the main thread; long history
        loaded page by page
12. [ ] **Lighter wake word**: a small on-device wake-word engine instead of a looping SpeechRecognizer, or tap-to-talk
        by default on battery
13. [ ] **Replace MediaPipe** (face embeddings only) with a small ONNX face model on the existing ONNX Runtime: ~18 MB
14. [ ] **One ONNX Runtime**: sherpa-onnx (voices) and the translator share one copy if versions match: up to ~17 MB
15. [ ] **Faster CI**: Gradle cache between runs, debug-only build on develop pushes (now 13–17 min)
16. [ ] **Rewrite Meta's sample InstrumentationTest** for the new screens (it looks for "Start streaming" and the old
        home tip), so every on-phone test passes again

## 10. Small app, optional offline packs, Data saver (SA data costs and load-shedding)
Meta AI and a Claude Pro subscription can't be called from OpenVision (DAT gives no Meta AI access and Meta AI is
often unavailable in SA; Pro is for Claude's own apps, the app uses an API key). So the cloud AI already connected
(Gemini / Claude keys) does the heavy work when there's signal, and big offline packs are opt-in downloads.
1. [ ] **Offline packs page** (Settings, mockup first): one list of optional downloads, each with size, Wi-Fi only,
       resumable, Remove: Natural voices (330 MB, exists), Offline translator (NLLB, ~600 MB), Offline brain
       (Gemma 4 E2B, 2.6 GB), Offline Wikipedia (§7). The app itself stays around 100 MB
2. [ ] **Cloud when online, pack when offline**: translation and answers go to the connected cloud AI when there's
       signal; the downloaded pack takes over with no signal or no data (translator already falls back the other
       way: make the order a setting)
3. [ ] **"Data saver" switch**: on mobile data prefer on-phone work (packs, offline voice, smaller photos, no video
       to the AI); on Wi-Fi use the cloud freely. Auto-detect Wi-Fi vs mobile data; show a small "Data saver" chip
4. [ ] Keep on the phone always (never delegated): faces (POPIA biometric data), SOS, timers, notes, barcodes, OCR

## 11. One model for all ten languages: NLLB-200 SA edition + Tshivenda (owner's plan, 27 Nov 2026)
Tshivenda uses the online AI until it is part of the SA edition. NLLB-200 has no Tshivenda, so it has to be taught.
1. [ ] **Data**: Tshivenda ↔ English parallel text with licences that allow it (e.g. Autshumato / SADiLaR resources,
       government texts, Bible translations, OPUS corpora; check each licence; JW300 is not reusable). Hold back a
       test set
2. [ ] **Tokenizer**: check that the SA edition's word pieces cover Tshivenda letters (ḓ ḽ ṅ ṋ ṱ); add the missing
       pieces and a new `ven_Latn` language token
3. [ ] **Fine-tune** NLLB-200 distilled 600M (needs a cloud GPU, e.g. Colab / a rented GPU): Tshivenda ↔ English
       plus a share of the existing nine languages in every batch so they don't get worse
4. [ ] **Check quality**: Tshivenda chrF / BLEU on the held-back set, and re-run
       `tools/nllb_evaluate.py` on FLORES-200 for the nine languages: they must stay at today's scores
5. [ ] **Clean up the model** (only what the app needs):
   - [ ] Re-prune the vocabulary to the word pieces the ten SA languages use (`tools/nllb_prune.py`)
   - [ ] Drop the ~190 unused language tokens (keep eng, afr, zul, xho, nso, sot, tsn, ssw, tso, ven)
   - [ ] Strip training-only parts and metadata from the ONNX files; slim `tokenizer.json` to what the app reads
   - [ ] **Decoder with past key/values (merged decoder)**: today every new word re-runs the decoder over the
         whole sentence; reusing past results makes long translations several times faster
   - [ ] Try 4-bit weights for the decoder (MatMulNBits) if quality holds: about half the size again
6. [ ] **Ship as one pack** "NLLB-200 SA edition" (ten languages), host the files (sa-translate release), update
       `TranslationPacks`, LICENSES.md (NLLB CC-BY-NC 4.0 + the data licences) and the Languages screen coverage

## 12. Approved mockups to build (owner approved 27 Nov 2026; boards on the canvas "v4" page, images in `docs/mockups/7-from-testing/`)
1. [x] **Quick voice chip and sheet** (built 28 Nov) on the camera screen: "Michael · 1.2×" chip next to the status; the sheet switches
       voice (Sarah, Adam, Michael, Phone) and speed, with "Hear it" and "All voice settings ›"
2. [ ] **"What can I say?"** page: search, groups (Seeing, Time, Notes, Safety, Languages, Everyday), each command
       tappable to run it; open it from More and from the camera screen
3. [ ] **Daily summary** page: switch weather, calendar, reminders and timers, meals, markets, news on or off, reorder,
       and add your own items; `daily_briefing` reads these settings
4. [ ] **Offline & data** page: Data saver (on mobile data / always / never) and one list of the optional packs (natural
       voices, offline translator, offline brain, offline Wikipedia) with sizes, Download / Remove; replaces the pack
       rows scattered over Languages and Assistant voice (§10)
5. [x] **Home A · glasses first** (`docs/mockups/8-new-home/01-HomeGlasses.png`): built on branch `home-glasses-first`
       (`ui/HomeGlasses.kt`). Still open from the mockup:
   - [ ] **Battery %** for the glasses and case: the DAT SDK (0.4) doesn't report it; show it when a later SDK does
   - [x] ~~**Weather line** in Today~~ (dropped 28 Nov: Home is now option B, without a Today list; the weather is in the daily summary)
   - [x] **Owner, 27 Nov: the Home quick-action tiles are redundant and add no value.** (done 28 Nov: option B built) Remove them and replace
         that part of the Home dashboard with something more useful (mockup first, for approval). This replaces the old
         "fix the blocks" item; the `home-tiles-wip` branch can be dropped
   - [x] **Mockup ideas for the new Home dashboard** (done 28 Nov: canvas page "v6", images in `docs/mockups/9-home-v6/`; waiting for the owner to pick A, B, C or a mix): several options on the canvas (new page) for what replaces the
         tiles, saved to `docs/mockups/`; owner picks one before anything is built
   - [x] ~~**Read / Count R open straight into the action**~~ (dropped 28 Nov: the Home tiles are gone; "Read this page" and "Count my money" are voice commands in What can I say?)

## 13. Name and icon (owner's choice 27 Nov 2026: **Ubuntu Vision**, for now)
- [ ] New icon ideas built around "Ubuntu Vision" (the first six were not liked), mockup first
- [x] Before renaming: check app-store and trademark clashes ("Ubuntu" is also Canonical's Linux trademark) (checked 28 Nov: `docs/NAME_CHECK.md`; next: CIPC search and ask Canonical)
- [ ] Backup names if "Ubuntu" can't be used: **Community Eyes**, **Eyes of the Nation** (owner, 28 Nov; check them like the first)
- [ ] Rename in the app (label, welcome, prompts "Ok Vision" stays), README, store listing; keep package id
