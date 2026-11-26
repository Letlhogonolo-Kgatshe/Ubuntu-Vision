# Next to-do (26 Nov 2026)

## Reminder: start on FEATURE_ROADMAP.md (next big block of work)
- [ ] **Work through [FEATURE_ROADMAP.md](FEATURE_ROADMAP.md)**, South Africa-first items first. Still open there:
  - SA-first: speak any official language in any mix (code-switching), Rand banknote and coin recognition,
    help with paperwork (municipal bills, SARS letters, school forms, leases), visible consent and privacy
    (recording light/sound, face-storage notes, blurring), grocery running total
  - Everyday: conversation focus / hearing boost, hands-free WhatsApp calls, "where did I leave my keys?",
    daily briefing (weather, calendar, JSE/NYSE markets)
  - OpenVision ports: on-device AI (no internet), natural Kokoro voices, search your own documents
  - Glasses-dependent (wait for the glasses): HFP audio routing, auto-reconnect, temple tap
  - Tick off roadmap rows that are already done (memory, Look and do, live translation, assistive mode,
    captions/haptics/earcons, slim release build, Claude backend, notifications aloud, data saver, SOS,
    Settings split, language picker)

## Done (were paused)
- [x] **Smaller NLLB pack comparison**: Option 2 won (95.1% identical, 98.96 chrF, 525 MB); shipped as the
      NLLB-200 SA edition pack
- [x] **Release APK test**: build 66 passed on the S21; PR #1 (develop → master) is open

## Check what was built (some features don't work as intended)
- [ ] **UI implementation check**: a repeatable end-to-end check of every feature on the phone (a checklist plus an
      on-device test like AccessibilityAuditTest), comparing what each screen and voice command actually does
      with what README / CHANGELOG say. List and fix what's broken or half-done
- [x] **Camera screen captions cut off**: when a message is longer than the caption box, the text is clipped instead
      of scrolling to show the latest words. Make the box follow the end of the text (auto-scroll, or show the last
      lines), with a way to see the full reply. Done: captions follow the newest words; tap for the full reply
- [x] **"Stop looking" (privacy pause)**: check it really works: the voice command triggers it, the banner shows, no
      frames reach Gemini / chat backends / faces / Look and do / Share view while paused, and "You can look again"
      resumes. Test with each backend. Done: every frame path goes through `CameraPrivacy.allow` (unit tests)

## Camera quality
Done on `next` (check on the S21: preview sharpness, Photo button, Read this page): CameraX preview on screen,
1280×960 RGBA analysis frames (~10/s), full-resolution stills (≤2048 px) for Read this page, Look and do and Photo,
AI frames ≤1024 px (512 data saver) at JPEG 70; page/card reading sends 1600 px.
- [x] **Real preview**: add a CameraX `Preview` to the camera screen, so you see the camera's full live picture
      (now the screen shows the analysis frames)
- [x] **Higher analysis size**: request ~1280×960 or 1920×1080 for `ImageAnalysis` (it defaults to 640×480),
      `phone/PhoneCameraManager.kt`
- [x] **Convert frames once**: use CameraX's RGBA output instead of YUV → JPEG → Bitmap (two JPEG passes);
      this also fixes the row-stride bug that can smear or skew frames on some phones
- [x] **Keep the AI fast**: still downscale what's sent to the AI (~1024 px; data saver 512 px), but from the sharp
      frame; consider Gemini JPEG quality 50 → 70
- [x] **Full-resolution stills** for Read this page and Look and do (CameraX `ImageCapture`), where detail matters
- [ ] **Glasses** (when they arrive): try `VideoQuality.HIGH` instead of MEDIUM (`stream/StreamViewModel.kt`); check
      battery and Bluetooth bandwidth

## UX fixes from the screenshot review
- [x] **Interpreter**: coloured dots, three-step start card, status line only while running (checked on the
      S21, in 0.7.0)
- [x] **Settings pages** (Notifications, Assistive mode, Web search, Developer now lead with their switch): drop the section header when a section has only one control (e.g. "Read notifications aloud");
      keep headers that group several controls (e.g. Camera)
- [x] **Long hints**: one short line plus "Learn more" (location-reminders privacy note → "How your data is stored")
- [x] **Permission rows that show their state** (Permissions card on Phone tools & alerts; SMS for SOS still
      to add): "✓ Allowed" (green) / "Not allowed" + Allow (amber) /
      "Blocked in Android settings" + Open settings; recheck on return to the screen. For phone tools, precise and
      all-the-time location, notification access, SMS for SOS
- [ ] **SMS for SOS permission row**: add it to the Permissions card (same ✓ Allowed / Allow / Open settings states)

## Verification and validation

> **Reuse `SaPhoneNumbers` from the Collective app** (`com.collective.app.util`, pasted 26 Nov): E.164 storage,
> network lookup by ICASA prefix, placeholder-digit check, clear error messages. Adapt for OpenVision:
> - Emergency contact may be a **landline** (a parent's home or work number): add an `allowLandline` option
>   with SA area codes, keep mobile-only for SMS (SOS texts can't go to a landline: warn when it isn't mobile)
> - Accept `+27 0XX…` (people often keep the trunk 0 after +27): drop that 0 instead of WRONG_LENGTH;
>   `sanitizeInput` would also need 12 digits for that case
> - Copy its unit tests, and add these cases: `+27 082…`, 060/061 shared prefixes, 087 VoIP, 0800 toll-free
- [x] **South African phone numbers** (emergency contact; in 0.7.0 with unit tests):
  - accept `0XX XXX XXXX`, `+27 XX XXX XXXX`, `27XXXXXXXXX`, with spaces, dashes or brackets
  - store in one format (E.164, `+27XXXXXXXXX`), show it formatted (`+27 82 123 4567`)
  - check it's a real SA number: 9 digits after +27, valid prefixes (mobile 06x/07x/08x, landline area codes
    such as 010–018, 021–023, 027–028, 031–036, 039–041, 043–049, 051, 053–058); reject 0800/086x
    service numbers for SOS
  - clear inline error ("That isn't a South African number: it should be 10 digits starting with 0, e.g.
    082 123 4567"); disable Save / Allow SMS until valid; a contact picked from Contacts gets the same check
  - unit tests for valid / invalid examples
- [x] **All other inputs** (`util/InputChecks.kt`, unit-tested; errors show under each Settings field):
  - API keys: format check per provider before saving (Gemini `AIza…`, OpenAI `sk-…`, Anthropic `sk-ant-…`),
    trim spaces and new lines, then "Test connection"
  - OpenClaw host and port: a valid URL / host, port 1–65535
  - Model names, wake word: not empty, sensible length
  - Location reminder radius and timers: in range
  - Translation box: length limit, empty input disabled
  - Faces and memory names: not empty, trimmed
- [x] **Data from the AI** (tool arguments; reminders, calendar, Look and do contacts/events): validate numbers, dates and phone numbers the assistant passes to
      tools (SOS, reminders, calendar) before acting, and ask again when they're invalid
