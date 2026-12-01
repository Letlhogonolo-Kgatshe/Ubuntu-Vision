# Next to-do (cleaned up 1 Dec 2026)

Only what's still open. Done work is in [`CHANGELOG.md`](CHANGELOG.md); feature status is in
[`FEATURE_ROADMAP.md`](FEATURE_ROADMAP.md); layout checks in [`LAYOUT_TODO.md`](LAYOUT_TODO.md); security open items in
[`docs/SECURITY.md`](docs/SECURITY.md); the full project state in [`PROGRESS.md`](PROGRESS.md).
Released: **0.16.0** (1 Dec 2026), signed with the private release key: the camera screen, voice speed slider and
working with no signal. New work goes to `develop`; the next release when the owner says so.

## 1. Needs the owner (decisions and accounts)
- [ ] **Protect `develop` on GitHub** (Settings, Branches): the repo deletes merged branches, and release merges have
      deleted `develop` twice (pushed back each time)
- [ ] **Host the offline translator**: the NLLB SA pack points at a sa-translate release that doesn't exist (that repo
      is private), so today it can only be sideloaded. Pick a public home (a release on a public repo, or a bucket)
- [ ] **Keep or remove the offline translator** (524 MB): it works offline (tested 1 Dec), but it's the biggest pack
      after the offline brain
- [ ] **The recogniser's start beep**: since 0.16.0 it's one beep each time the app starts listening (the busy loop
      that beeped every 0.6 s is fixed). Mute it while the app listens, or leave Android's sound
- [ ] **Play Store**: raise `targetSdk` (34 now; Play wants the current level), developer account, Play App Signing
      (upload the private key's certificate), privacy policy date
- [ ] **Store listing details**: the privacy policy is public in `docs/store/` on master. Still open: feature graphic
      (mockup first), Play declarations ([`docs/store/README.md`](docs/store/README.md))

## 2. Testing that needs the owner (on the S21)
- [ ] **A real conversation** with each backend (Gemini Live, Claude, OpenAI): a real banknote, a real letter, a meal
      by photo, "what's on my calendar", "where are my keys"
- [ ] **Sarah, Adam or Michael reading Gemini Live's answers** (voice sheet on the camera screen): natural voice, no
      echo, one voice at a time
- [ ] **Gemini Live over a Bluetooth headset**: replies started 2.6 to 3.7 s after you stopped talking (1.2 to 1.8 s on
      the phone speaker, 1 Dec). Compare the two and check the headset's mic is used, not the phone's
- [ ] **A long Gemini Live answer** on 0.16.0 with the natural voice picked (count to 100 now finishes with Gemini's
      own voice)
- [ ] **Spoken yes**: "share my trip" asks first and only sends after "yes"; "no" or silence cancels
- [ ] **Scam check** by voice: "is this a scam?" on a real suspicious SMS or letter
- [ ] **Backup and restore** round trip with your own data (keep the passphrase safe; it can't be recovered)
- [ ] **Start-assistant token**: the Quick Settings tile and the long-press "Ask Ubuntu Vision" shortcut still start the
      assistant; nothing else can
- [ ] **Offline brain**: *Save memory*, and the fallback with Claude/OpenAI offline (talking, timers, reminders,
      notes and the calendar work offline, tested 1 Dec)
- [ ] **Calls by voice**: allow Notification access, then "answer" / "hang up"
- [ ] **Meal scan and barcode** with the phone camera; **Your documents** (import a PDF)
- [ ] **Weather**: "what's the weather" with location on, then the warning notification at about 06:30 on a rainy or
      hot day
- [ ] **Shared phone voice**: timer alert spoken aloud with the screen off, Speaker messages, and a chat voice reply
      that can be interrupted
- [ ] **Your instructions**: add a few lines, then check Gemini Live, Claude and the offline brain follow them
- [ ] **Web search in Gemini Live**: "what time does a shop near me close today?"; check the Sources line, and the
      free-search fallback on a free-tier key (log: "Google Search refused")
- [ ] **Welcome tour** with TalkBack and large text: all six steps, Skip and Back, "Try it now"
- [ ] **Light theme, every colour pair, large text and TalkBack** on the new screens ([`LAYOUT_TODO.md`](LAYOUT_TODO.md))
- [ ] **Glasses**: HFP audio routing, auto-reconnect, `VideoQuality.HIGH`, DAT SDK 0.9 upgrade if streaming fails
      ([`docs/GLASSES_SDK_0.9.md`](docs/GLASSES_SDK_0.9.md))

## 3. Offline (airplane-mode test, 1 Dec)
Worked with no signal: translation (NLLB, English to isiZulu in a few seconds), the interpreter's typed lines,
"Hear it again" in a natural voice, Home, Plan, the trolley, notes, timers and the Offline & data page. Talking to
the offline brain works too (Android's on-device English speech, fetched on Wi-Fi), and it sets timers and
reminders, saves and lists notes and reads the calendar (Gemma on the GPU, 9 s first load). Deleting notes, forgetting
memories and adding events stay online-only on purpose.
- [ ] **Offline speech on other phones**: phones with no on-device recogniser still need Google's offline English
      pack (the camera screen's "Open" button). Fallback if neither works: sherpa-onnx streaming English (~70 MB)
- [ ] **The offline brain on the CPU** when free memory is low (it was 1.8 GB on 1 Dec): replies are much slower.
      Say so on the camera screen, or suggest closing apps
- [ ] **Spoken SA languages offline**: the interpreter shows the text but can't say it in isiZulu etc. (no voice on
      the phone since the in-app language voices were removed in 0.15.0). Point to Qfrency or Google voices, or
      bring back a small voice pack for the most used languages
- [ ] **Faster offline translation**: decoder with past key/values (section 8)

## 4. Build next (roughly quickest first)
- [ ] **Home screen widgets** (owner, 30 Nov): e.g. one tap to ask with the camera, "Read this", the trolley total,
      the next timer or reminder. Mock up first, then build with Glance
- [ ] **A default setup that suits most people out of the box** (owner, 30 Nov): a new user can start talking without
      visiting Settings (AI and voice chosen, wake word, data saver on mobile data, text size, permissions asked only
      when first needed); check what the welcome tour still has to ask
- [ ] **Train the offline AI more** (owner, 30 Nov): Gemma knows little about South Africa and its languages. Options:
      a South African fine-tune (LoRA), better prompts with local examples, and answers grounded in offline Wikipedia
      and the user's documents (section 5). Measure before and after on a fixed set of questions
- [ ] **Backup options** (owner, 30 Nov): make clear what a backup contains and what restoring deletes or overwrites
      (today a restore replaces everything). Add choices: what to back up, merge instead of replace, and a summary of
      what will change before restoring
- [ ] **Phone first, glasses as an add-on** (owner, 30 Nov; README done 1 Dec): review Home, the welcome tour, wording and the store
      listing so the glasses are never required or front and centre
- [ ] **SOS refinement** (owner, 30 Nov):
  - [ ] What the emergency contact receives: name, a map link, the time, battery level, and what happened; preview it
        in Settings
  - [ ] Location tracking after an SOS: updates every few minutes until the user stops it, with a visible
        notification and one tap to end it
  - [ ] A few seconds of audio recorded and kept on the phone (or shared, with consent), clear about what's recorded
        and where it goes
  - [ ] Airtime: SMS fails with no airtime. Workarounds: a "please call me" (free USSD on SA networks), WhatsApp or
        data when there's data, retrying when signal returns, a warning in Settings when the last SMS failed, and the
        emergency numbers (10111, 112) that work without airtime
- [ ] **UI implementation check**: a repeatable run of every feature (`ToolSmokeTest` covers the voice tools; add Home,
      Plan, Meals, Timer, Settings screens)
- [ ] **Rewrite Meta's sample InstrumentationTest** for the new screens, so every on-phone test passes again
- [ ] **Battery %** for the glasses and case once the DAT SDK reports it
- [ ] Tap on the glasses' touchpad as a trigger: check whether DAT passes it to third-party apps

## 5. Offline brain follow-ups (Gemma 4 E2B; [`docs/ON_DEVICE_AI.md`](docs/ON_DEVICE_AI.md))
Keep in mind: use **LiteRT-LM**; **stay on E2B** (E4B is 3.65 GB, ~3× slower); the glasses mic over HFP is 8 kHz.
- [ ] **Phone check**: "what am I looking at" offline (vision loads on the CPU in about 1.6 s), how soon the voice
      starts
- [ ] Documents added to the offline prompt only when the question needs them
- [ ] Smarter document search: EmbeddingGemma (~200 MB RAM), loaded only while searching
- [ ] **Offline Wikipedia** for "who / what / where" questions:
  - [ ] English "top" intros (`wikipedia_en_top_mini`, 283 MB) plus the SA-language ones (~350 MB in all)
  - [ ] Check licences first: libkiwix / libzim are GPL; Wikipedia text is CC BY-SA (credit it in LICENSES.md)
  - [ ] Optional download in Settings (Wi-Fi only, shows the size)

## 6. Efficiency
- [ ] **Save in the background**: history, memories and meals written off the main thread; long history paged
- [ ] **Lighter wake word**: a small on-device engine instead of a looping SpeechRecognizer, or tap-to-talk on battery
- [ ] **Data saver beyond video**: also prefer on-phone work while it's on (packs, offline voice, smaller photos)
- [ ] **Cloud when online, pack when offline** for translation and answers, with the order as a setting
- Keep on the phone always (never delegated): SOS, timers, notes, barcodes, OCR

## 7. Mockups and design (canvas "Ubuntu Vision app mockup"; images in `docs/mockups/`)
- [ ] **Mockups first for new UI** (the owner's rule): design on the canvas, get approval, then build
- [ ] Bring the canvas in step with the app: Plan month view, typed timer minutes, Home option B, the Interpreter;
      re-render with `tools/render_boards.py`
- [ ] Screenshot each release on the S21 into `docs/mockups/` (status bar cropped, no personal data)

## 8. One model for all ten languages: NLLB-200 SA edition + Tshivenda (owner's plan)
Tshivenda uses the online AI until it's part of the SA edition. NLLB-200 has no Tshivenda, so it has to be taught.
1. [ ] **Data**: Tshivenda ↔ English parallel text with licences that allow it (Autshumato / SADiLaR, government texts,
       OPUS; check each licence; JW300 is not reusable). Hold back a test set
2. [ ] **Tokenizer**: check the word pieces cover Tshivenda letters (ḓ ḽ ṅ ṋ ṱ); add missing pieces and `ven_Latn`
3. [ ] **Fine-tune** NLLB-200 distilled 600M (cloud GPU) with a share of the nine languages in every batch
4. [ ] **Check quality**: Tshivenda chrF / BLEU; `tools/nllb_evaluate.py` on FLORES-200 must keep today's scores
5. [ ] **Clean up the model**: re-prune the vocabulary to the ten languages, drop unused language tokens, strip
       metadata, a merged decoder with past key/values (much faster), 4-bit decoder weights if quality holds
6. [ ] **Ship as one pack** "NLLB-200 SA edition", hosted publicly (section 1), with LICENSES.md (NLLB CC-BY-NC 4.0 +
       data licences)

## 9. On hold (don't start without the owner)
- Rewriting Git history to drop the old 43 MB video (not approved)
- "Call my helper" until the glasses arrive
- Option A layout (kept on the canvas; the owner chose the original tabs)
