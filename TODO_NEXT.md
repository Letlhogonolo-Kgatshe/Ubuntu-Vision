# Next to-do (cleaned up 28 Nov 2026)

Only what's still open. Done work is in [`CHANGELOG.md`](CHANGELOG.md); feature status is in
[`FEATURE_ROADMAP.md`](FEATURE_ROADMAP.md); layout checks in [`LAYOUT_TODO.md`](LAYOUT_TODO.md); security open items in
[`docs/SECURITY.md`](docs/SECURITY.md); the full project state in [`PROGRESS.md`](PROGRESS.md).
Released: **0.10.0 (build 167)**. `develop` has everything since (no release until the owner says development is done).

## 1. Needs the owner (decisions and accounts)
- [ ] **Release signing key**: releases are still signed with Meta's public sample keystore; make a private upload key
      before any Play upload ([`docs/store/README.md`](docs/store/README.md), [`docs/SECURITY.md`](docs/SECURITY.md) item 1)
- [ ] **Turn on GitHub's dependency graph** (repo Settings → Code security → Dependency graph): until then the
      Security checks only report dependencies, they can't upload them
- [ ] **Name**: search CIPC (Classes 9 and 42) for "Ubuntu" and decide whether to ask Canonical
      ([`docs/NAME_CHECK.md`](docs/NAME_CHECK.md)); backups if not: **Community Eyes**, **Eyes of the Nation** (check them
      the same way). Then rename the app label, welcome, README and store listing; "Ok Vision" and the package id stay
- [ ] **Icon**: new ideas around the chosen name (the first six weren't liked), mockup first
- [ ] **Store listing details**: contact email, privacy policy hosted at a public URL, feature graphic, Play
      declarations ([`docs/store/README.md`](docs/store/README.md))

## 2. Testing that needs the owner (on the S21)
- [ ] **A real conversation** with each backend (Gemini Live, Claude, OpenAI): a briefing, a real banknote, a real
      letter, a meal by photo, "what's on my calendar", "where are my keys"
- [ ] **Sarah, Adam or Michael reading Gemini Live's answers** (pick one on the camera's voice chip; it says Puck
      now): natural voice, no echo, one voice at a time
- [ ] **Spoken yes**: "share my trip" asks first and only sends after "yes"; "no" or silence cancels
- [ ] **Scam check** by voice: "is this a scam?" on a real suspicious SMS or letter
- [ ] **Backup and restore** round trip with your own data (keep the passphrase safe; it can't be recovered)
- [ ] **Start-assistant token**: the Quick Settings tile and the long-press "Ask OpenVision" shortcut still start the
      assistant (re-pin the shortcut if you'd pinned the old one); nothing else can
- [ ] **Offline brain**: download on Wi-Fi (AI & voice), first GPU load, a few questions in airplane mode (needs the
      Google app's offline English speech pack), *Save memory*, Remove, and the fallback with Claude/OpenAI offline
- [ ] **Daily briefing weather**: "brief me" with the app open (background tests get no location)
- [ ] **Calls by voice**: allow Notification access, then "answer" / "hang up"
- [ ] **Meal scan and barcode** with the phone camera; **Your documents** (import a PDF)
- [ ] **Timer alert spoken aloud** with the screen off
- [ ] **Light theme and every colour pair** on the new screens
- [ ] **Glasses**: HFP audio routing, auto-reconnect, `VideoQuality.HIGH`, DAT SDK 0.9 upgrade if streaming fails
      ([`docs/GLASSES_SDK_0.9.md`](docs/GLASSES_SDK_0.9.md))

## 3. Build next (roughly quickest first)
- [ ] **Weather alerts** (Entice Feed's Open-Meteo): rain or heat warnings in the briefing and as alerts
- [ ] **Offline brain download as a foreground service** with a notification (today it pauses if Android stops the app)
- [ ] **UI implementation check**: a repeatable run of every feature against README/CHANGELOG (`ToolSmokeTest` covers
      the voice tools; add Home, Plan, Meals, Timer, Settings screens)
- [ ] **Offline & data page** (approved mockup, canvas "v4", `docs/mockups/7-from-testing/`): Data saver (on mobile
      data / always / never) and one list of the optional packs with sizes, Download / Remove; replaces the pack rows
      on Languages and Assistant voice
- [ ] **Smart suggestions** on Home (Smart-X's "what to do next"; Home mockup option C on canvas "v6")
- [ ] **Certificate pinning** for the AI providers, weighed against breaking when they rotate certificates
      ([`docs/SECURITY.md`](docs/SECURITY.md))
- [ ] **Battery %** for the glasses and case once the DAT SDK reports it (0.4 doesn't)
- [ ] Tap on the glasses' touchpad as a trigger: check whether DAT passes it to third-party apps

## 4. Mockups and design (canvas "OpenVision app mockup"; images in `docs/mockups/`)
- [ ] **Mockups first for new UI** (the owner's rule): design on the canvas, get approval, then build
- [ ] Bring the canvas in step with the app: Plan month view, typed timer minutes and "For you" pills, Home option B,
      the Interpreter screen; re-render with `tools/render_boards.py`
- [ ] Mock up: Settings pages in the v2 style (cards instead of collapsible headers), Meals week chart, Grocery trolley,
      Scam check result card, "What OpenVision did" log (built without a mockup), app-lock screen, Offline brain card
- [ ] Screenshot each release on the S21 into `docs/mockups/` (status bar cropped, no personal data)

## 5. Offline brain follow-ups (Gemma 4 E2B; notes and measurements in [`docs/ON_DEVICE_AI.md`](docs/ON_DEVICE_AI.md))
Keep in mind: use **LiteRT-LM** (MediaPipe's `LlmInference` is deprecated); **stay on E2B** (E4B is 3.65 GB, ~3× slower
and won't fit); the glasses camera streams at most 720×1280 and the glasses mic over HFP is 8 kHz (start HFP before the
camera stream); `largeHeap` doesn't help (the model lives in native memory).
- [ ] Phone tools offline (timers, notes, calendar) through LiteRT-LM's tool calling; documents and memories added to
      the prompt only when the question needs them
- [ ] Offline "what am I looking at": one frame downscaled to 512 px per question, never continuous
- [ ] Speak sooner: start the voice on the first short phrase (Kokoro takes ~2.8 s for a short first sentence), or use
      the phone's faster voice for offline answers
- [ ] Speculative decoding (up to ~1.7× faster on GPU): needs LiteRT-LM 0.20+, so first upgrade AGP / Kotlin
- [ ] Check the release APK size (LiteRT-LM's native library adds ~22 MB, arm64 only)
- [ ] Smarter document search: EmbeddingGemma (~200 MB RAM) to find passages by meaning; brute-force search over a
      few hundred chunks in a plain file; load it only while searching
- [ ] **Offline Wikipedia** for "who / what / where" questions (Gemma knows little about South Africa):
  - [ ] Start with English "top" intros (`wikipedia_en_top_mini`, 283 MB) plus the SA-language ones (~350 MB in all:
        Afrikaans 456 MB without pictures, Setswana 29 MB, isiZulu 24 MB, Sepedi 14 MB, isiXhosa 9.6 MB, Sesotho
        5.6 MB, Xitsonga 4.4 MB, siSwati 3.7 MB, Tshivenda 2.6 MB; no isiNdebele Wikipedia exists)
  - [ ] Check licences first: libkiwix / libzim are GPL; Wikipedia text is CC BY-SA (credit it in LICENSES.md)
  - [ ] Optional download in Settings (Wi-Fi only, shows the size); later our own South Africa set

## 6. Efficiency: faster, lighter, less battery and data
- [ ] **One shared voice manager** instead of five TextToSpeech instances (SpeechFloor already keeps one voice at a time)
- [ ] **Baseline profile** (profileinstaller + a generated profile): usually 20–30% faster startup
- [ ] **Fake-glasses kit only in debug builds**: move `mwdat-mockdevice` and the MockDeviceKit screens to the debug source set
- [ ] **Send only the tools that fit**: ~30 tool descriptions go with every message; send the likely ones
- [ ] **Smaller photos to the AI** for simple questions; full size only for documents
- [ ] **One shared OkHttp client** for the whole app
- [ ] **One heavy model at a time**: Kokoro, the NLLB translator and Gemma never loaded together
- [ ] **Save in the background**: history, memories, meals and meetings written off the main thread; long history paged
- [ ] **Lighter wake word**: a small on-device engine instead of a looping SpeechRecognizer, or tap-to-talk on battery
- [ ] **Replace MediaPipe** (face embeddings only) with a small ONNX face model on the existing ONNX Runtime: ~18 MB
- [ ] **One ONNX Runtime** shared by sherpa-onnx (voices) and the translator: up to ~17 MB
- [ ] **Faster CI**: Gradle cache between runs, debug-only build on develop pushes (now 13–20 min)
- [ ] **Rewrite Meta's sample InstrumentationTest** for the new screens, so every on-phone test passes again

## 7. Optional packs and data costs (SA data costs and load-shedding)
The connected cloud AI does the heavy work when there's signal; big offline packs are opt-in downloads.
- [ ] **Cloud when online, pack when offline** for translation and answers, with the order as a setting
- [ ] **Data saver on mobile data**: auto-detect Wi-Fi vs mobile data and prefer on-phone work on mobile data (the
      switch exists today for video only)
- Keep on the phone always (never delegated): faces (POPIA biometric data), SOS, timers, notes, barcodes, OCR

## 8. One model for all ten languages: NLLB-200 SA edition + Tshivenda (owner's plan)
Tshivenda uses the online AI until it's part of the SA edition. NLLB-200 has no Tshivenda, so it has to be taught.
1. [ ] **Data**: Tshivenda ↔ English parallel text with licences that allow it (Autshumato / SADiLaR, government texts,
       Bible translations, OPUS; check each licence; JW300 is not reusable). Hold back a test set
2. [ ] **Tokenizer**: check the word pieces cover Tshivenda letters (ḓ ḽ ṅ ṋ ṱ); add missing pieces and `ven_Latn`
3. [ ] **Fine-tune** NLLB-200 distilled 600M (cloud GPU): Tshivenda ↔ English plus a share of the nine languages in
       every batch so they don't get worse
4. [ ] **Check quality**: Tshivenda chrF / BLEU on the held-back set; `tools/nllb_evaluate.py` on FLORES-200 for the
       nine languages must stay at today's scores
5. [ ] **Clean up the model**:
   - [ ] Re-prune the vocabulary to the word pieces the ten languages use (`tools/nllb_prune.py`)
   - [ ] Drop the ~190 unused language tokens (keep eng, afr, zul, xho, nso, sot, tsn, ssw, tso, ven)
   - [ ] Strip training-only parts and metadata from the ONNX files; slim `tokenizer.json`
   - [ ] Decoder with past key/values (merged decoder): several times faster for long translations
   - [ ] Try 4-bit decoder weights (MatMulNBits) if quality holds: about half the size again
6. [ ] **Ship as one pack** "NLLB-200 SA edition", host the files, update `TranslationPacks`, LICENSES.md (NLLB
       CC-BY-NC 4.0 + data licences) and the Languages screen

## 9. On hold (don't start without the owner)
- "Call my helper" until the glasses arrive
