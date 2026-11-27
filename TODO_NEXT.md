# Next to-do (updated 27 Nov 2026)

Only what's still open. Done work is in [`CHANGELOG.md`](CHANGELOG.md); feature status per item is in
[`FEATURE_ROADMAP.md`](FEATURE_ROADMAP.md); layout checks are in [`LAYOUT_TODO.md`](LAYOUT_TODO.md); the full
project state is in [`PROGRESS.md`](PROGRESS.md).

## 1. Release
- [ ] **Release PR `develop` → `master`** (0.8.0) once the owner has tried the new build; CI publishes the GitHub
      release from `master`. Bump the version, then smoke-test the CI release APK on the S21 (`adb install -r -d`).

## 2. Testing that needs the owner (on the S21)
- [ ] **A real conversation** with each backend (Gemini Live, Claude, OpenAI): ask for a briefing, count a real
      banknote, explain a real letter, log a real meal by photo, "what's on my calendar", "where are my keys"
- [ ] **Daily briefing weather**: say "brief me" with the app open (automated tests run in the background, where
      Android gives no location, so the weather line couldn't be checked)
- [ ] **Calls by voice**: allow Notification access (More → Phone tools & alerts), then "answer" / "hang up"
- [ ] **Share my trip and SOS**: they send real texts to the emergency contact; try once with someone who knows
- [ ] **Meal scan and barcode** with the phone camera; **Photos** and **Your documents** (import a PDF)
- [ ] **Timer alert spoken aloud** with the screen off
- [ ] **Light theme and every colour pair** on the new screens (Home, Plan, Meals, Timer)
- [ ] **Glasses** (when they arrive): HFP audio routing, auto-reconnect, `VideoQuality.HIGH`, battery,
      DAT SDK 0.9 upgrade if streaming fails ([`docs/GLASSES_SDK_0.9.md`](docs/GLASSES_SDK_0.9.md))

## 3. Mockups and design (canvas: "OpenVision app mockup" design artifact; images in `docs/mockups/`)
- [x] Five directions, full app dark + light, v2 ideas (Home, Meals, Meal, Timer, Plan, Appearance), rendered to
      `docs/mockups/` with overview sheets; real-app screenshots per build in `docs/mockups/5-app-on-s21/`
- [ ] **Keep the canvas in step with the app**: the v2 boards still show the old Plan (week strip, no month view),
      the timer without typed minutes, and the dropdown without pills; update them, then re-render
      (`tools/render_boards.py`) and add a `6-…` folder for each new version
- [ ] **Mockups first for new features** (the owner's rule): design on the canvas and get approval before building
      anything below that changes the UI
- [ ] Mock up: Settings pages in the v2 style (cards instead of collapsible headers), Meals week chart, Grocery
      trolley screen, Scam check result card, "What OpenVision did" activity log, app-lock screen
- [ ] Screenshot every release on the S21 into `docs/mockups/5-app-on-s21/` (status bar cropped, no personal data)

## 4. Small fixes still open
- [ ] **SMS for SOS permission row** on the Permissions card (✓ Allowed / Allow / Open settings), like the others
- [ ] **Accessibility audit** (`AccessibilityAuditTest`) re-run on the new screens; fix what it finds
- [ ] **UI implementation check**: a repeatable checklist run of every feature against README/CHANGELOG
      (`ToolSmokeTest` covers the voice tools; add Home, Plan, Meals, Timer screen checks)
- [ ] Update the v2 Interpreter mockup and the app's screenshots in `README.md`

## 5. Ideas from the owner's other apps (worth doing here)

### Security (from HustleHub+, Collective, Cyber Aware Chatbot)
- [ ] **Encrypt the API keys at rest** with an Android Keystore key (they're plain text in app preferences today)
- [ ] **App lock** with fingerprint / face (Collective's `AppLock`): optional, on launch and after a minute away;
      also before showing keys, faces, memories, SOS recordings and documents
- [ ] **Confirm before acting on the outside world**: a spoken "yes" before `share_trip` sends texts, before
      `call_control` answers, and before Look and do saves; SOS keeps its countdown
- [ ] **Prompt-injection guard**: web results, documents, notifications and photos are data, never instructions;
      tool results that ask the AI to call another tool are ignored; say so in every backend's prompt
- [ ] **Duplicate-action guard** (HustleHub's double-booking lock): the same tool with the same arguments within
      10 s runs once (no double timers, double texts or double meals)
- [ ] **Clean logs**: never log keys, tokens, phone numbers or message text (OpenClaw logs its session key today);
      strip line breaks from logged values
- [ ] **Network**: turn off app-wide cleartext HTTP; allow plain HTTP only for the user's OpenClaw host on the
      local network (network security config), everything else HTTPS
- [ ] **"Delete all my data"** (Collective's account deletion): one button that wipes conversations, memories,
      faces, meals, photos, documents, SOS clips and settings, with a clear confirmation
- [ ] **Export / back up my data** (Ascend's sync idea): an encrypted file the owner keeps, and restore from it
- [ ] **Security notes** `docs/SECURITY.md`: threat model (lost phone, stolen key, malicious web page, bystanders),
      what's stored where, and the controls (like HustleHub's threat-model table)
- [ ] **CI security checks**: Android Lint security rules, dependency vulnerability scan, and a secret scan on
      every push (HustleHub runs `npm audit`, ESLint security and Semgrep)

### Usability (from Collective, Penny Wise, Salimboji)
- [ ] **App in SA languages**: Afrikaans and Setswana UI first (Collective did both), then isiZulu and Sesotho
- [ ] **Reminders before events** (Collective's departure reminders): "remind me 30 min before" for calendar items
- [ ] **A switch per kind of alert** (timers, reminders, trip check-ins, notifications aloud) in one place
- [ ] **Offline banner** when there's no internet, saying what still works offline (translation, timers, Plan)
- [ ] **Streaks and badges** (Penny Wise / Collective): logging meals, staying under budget, daily briefings; kept
      light and optional
- [ ] **Weekly charts** (Penny Wise): calories per day, grocery spend per shop
- [ ] **Emergency numbers on the SOS screen** (Salimboji): 10111, 10177, 112, one tap to call
- [ ] **Add to calendar from anything** (Salimboji's .ics): explain_document and Look and do offer "add the due
      date to my calendar"
- [ ] **Store readiness** (Collective): POPIA privacy policy, Data safety answers, store listing, feature graphic

### Features (from SAFE, Entice Feed, Cyber Aware Chatbot, Salimboji, Smart-X)
- [ ] **Scam check** (Cyber Aware + SA scams): "is this a scam?" on a message, notification, email or letter in
      view: SARS/bank/courier phishing, OTP requests, fake job offers; reply with the red flags and what to do
- [ ] **Medication helper** (Salimboji): read a medicine box or script, set dose reminders, warn about clashes with
      what's already saved, never replace a pharmacist
- [ ] **Money help** (SAFE): explain a financial term in your language, rand exchange rate (Frankfurter/ECB, no
      key), quick budget and debt calculators by voice; "information, not financial advice"
- [ ] **Weather alerts** (Entice Feed's Open-Meteo): rain or heat warnings for the day in the briefing and as alerts
- [ ] **Smart suggestions** (Smart-X's "what to do next"): Home suggests the timer, interpreter pair or reminder
      you usually use at this time
- [ ] **"What OpenVision did" log** (Cyber Aware's activity log): every tool the assistant ran, when and with what
      result; clearable

## 6. On hold / decided (don't start without the owner)
- ⏸ Kokoro / natural voices ([`docs/VOICES.md`](docs/VOICES.md)); ⏸ "Call my helper" until the glasses arrive
- ⬜ On-device AI (Gemma): needs the owner to download the model and accept Google's licence
- ✋ Load-shedding alerts dropped; Tshivenda/isiNdebele online-only except Tshivenda → English offline
