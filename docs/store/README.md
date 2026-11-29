# Store readiness (Google Play)

Drafts written 28 Nov 2026 from the code of 0.10.0. None of this has been submitted. Nothing here is legal advice;
have the privacy policy read by someone who knows POPIA before the app is offered to the public.

| File | What it is |
|---|---|
| [`PRIVACY_POLICY.md`](PRIVACY_POLICY.md) | Plain-language privacy policy covering POPIA (responsible party, what's collected and why, on-phone vs AI providers, cross-border transfer s72, retention, rights, security, children, contact) |
| [`DATA_SAFETY.md`](DATA_SAFETY.md) | Answers for Play Console's Data safety form, with the reasoning for each |
| [`LISTING.md`](LISTING.md) | Name, short and full description, category, content rating notes, graphics list, Play policy declarations |

## Ready (drafts)
- [x] Privacy policy draft with placeholders
- [x] Data safety answers
- [x] Store listing text (short description 73 chars, full description ~3,060 of 4,000)
- [x] List of graphics and sizes
- [x] List of Play policy declarations the app will trigger

## The owner must do or decide

### Blockers (Play will reject or can't publish without these)
- [ ] **Release signing key.** Release builds are signed with the **sample debug keystore** checked into the repo
      (`sample.keystore`). Anyone with the repo can sign an "update". The build is ready for a private key (28 Nov):
      1. In the project folder run `keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000`
         and choose your own password (keep a copy of the file and password somewhere safe: a lost upload key
         has to be reset through Play support)
      2. Add four lines to `local.properties` (never committed): `upload.storeFile=upload.jks`,
         `upload.storePassword=…`, `upload.keyAlias=upload`, `upload.keyPassword=…`
      3. Release builds then sign with it automatically (`*.jks` is git-ignored); without it they fall back to the
         sample key. For CI, the same four values go in as `UPLOAD_*` secrets
      4. Enrol in **Play App Signing** on the first upload. Note: phones with today's sideloaded APK can't update to the
      Play-signed one without uninstalling (data is lost: no backup yet)
- [ ] **Google Play developer account** (once-off USD 25 fee; identity verification; a personal account needs
      the closed test with 12+ testers for 14 days before production)
- [x] **Contact details**: name and contact email filled in (tlhogikgatshe@gmail.com). Address: Cape Town, South
      Africa. Still open: `[DATE]` (set the date on the day you publish)
- [ ] **Privacy policy URL**: hosted on GitHub in this repo's docs:
      https://github.com/Letlhogonolo-Kgatshe/OpenVisionAndroid/blob/master/docs/store/PRIVACY_POLICY.md.
      Play needs a page anyone can open, so it only works once the repository is public (it's private today)
      and the policy is on master (next release PR). Then put the URL in Play Console and, later, in the app
- [ ] **Target SDK**: `targetSdk = 34`; Play requires a newer target for new apps. Raise it and retest
- [ ] **SMS permission declaration** for SOS / share my trip: may be refused. Decide: apply with the
      Permissions Declaration Form, or switch to opening the SMS app with the message filled in
- [ ] **Background location declaration** + video, and a proper **prominent disclosure** screen before the
      "Location all the time" prompt (today the row only says "So location reminders work with the app closed",
      which is likely too little for Play's rule)
- [ ] **Generative AI reporting**: an in-app way to report an offensive AI answer (mockup first)
- [ ] **Meta Wearables app ID**: `APPLICATION_ID = 0` is developer mode; register the app with Meta and check
      Meta's terms allow a public Play release. If not, publish without glasses claims or wait
- [ ] **Graphics**: feature graphic (1024 × 500) and at least 4 phone screenshots (no personal data)

### Confirm (marked "Owner to confirm" in the documents)
- [ ] Name: keep "Ubuntu Vision" or rename to "Ubuntu Vision" after a trademark check (Canonical owns "Ubuntu")
- [ ] What Google ML Kit (Play services) and Meta's DAT SDK send to Google / Meta; add to Data safety if needed
- [ ] Each AI provider's current terms and data use (e.g. Gemini free tier may use data to improve products);
      the policy links to them
- [ ] Information Regulator contact details, and whether you must register an Information Officer
- [ ] Audience 18+ and the content rating answers
- [ ] "Encrypted in transit: Yes" (local OpenClaw / Share view on the home Wi-Fi are plain HTTP)
- [ ] Whether to mention the glasses in the listing before they're tested on real glasses

### Should do (improves the policy's promises)
- [x] **"Delete all my data"** button (Settings → Safety & privacy)
- [ ] A way to delete **SOS recordings** one by one; today only "Delete all my data" or uninstalling removes them
- [ ] **"Privacy policy" link in Settings** once the URL exists (deliberately not added yet: it changes the UI,
      so mockup first, and there's no URL to point at)
- [ ] Credits / licences screen in the app listing NLLB-200 (CC-BY-NC 4.0), OPUS-MT, Kokoro and others
- [ ] Re-check these documents whenever a feature sends something new off the phone (weather warnings checked
      28 Nov; next: Wikipedia packs)
