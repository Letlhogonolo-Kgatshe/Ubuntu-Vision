# OpenVision security notes

What OpenVision protects, against whom, how, and what is still open. Written 28 Nov 2026 from the code on `develop`;
keep it in step when security-relevant code changes. Privacy rules for users are in
[`docs/store/PRIVACY_POLICY.md`](store/PRIVACY_POLICY.md); this file is the engineering view.

## What there is to protect

| Asset | Where it lives |
|---|---|
| AI provider keys and OpenClaw tokens (Gemini, OpenAI, Anthropic, Tavily) | App settings, sealed with AES-256-GCM by a key in the Android Keystore (`security/SecretBox`, `SecretStore`, `KeystoreKey`) |
| Conversations, memories, notes, meetings, meals, documents, photos, known faces, SOS recordings, the "What OpenVision did" log | App-private storage (`files/`, `shared_prefs/`), never on shared storage |
| The emergency contact and the owner's location (SOS, Share my trip, location reminders) | App-private storage; location is read only when a feature needs it |
| What the camera and microphone pick up | Streamed to the chosen AI provider only during a conversation; frames otherwise stay in memory |
| The owner's contacts and the outside world | Texts (SOS, trip), calls answered by voice, contacts/events saved by Look and do |

## Threats and what stops them

### 1. Lost or stolen phone (someone else holds it, unlocked or not)
- **App lock** (`security/AppLock.kt`, borrowed from Collective): fingerprint, face or phone PIN on launch and after
  a minute away. Off by default; the owner turns it on in Safety & privacy.
- **Private screens** (`security/PrivateScreens.kt`, `PrivateLock.kt`): with "Also lock private screens", history,
  the activity log, Memory, known faces, documents and revealing keys ask again; one unlock lasts a few minutes.
- **Keys are sealed**: the Keystore key can't be copied off the phone, so a file copy of the settings is useless.
- **No Android cloud backup** of app data (`android:allowBackup="false"`); the owner's own encrypted backup file is
  separate (see 5).
- **Delete all my data** (`security/DataWipe`, `DeleteMyData`): one wipe of everything on the phone, after the
  phone's own check.
- *Limit*: with app lock off and the phone unlocked, anyone holding it can use the app. Recommend app lock in the
  welcome flow (open item).

### 2. Stolen or leaked API key
- Keys never appear in logs (`util/Redact` masks keys, tokens, `?key=` parameters and phone numbers; tests in
  `RedactTest`), are not part of crash reports, and are left out of backups unless the owner opts in.
- Keys are entered by the owner; none ship in the APK (`Secrets.kt` is gitignored; CI uses `Secrets.kt.example`).
- The **Secret scan** in CI (gitleaks, `.github/workflows/security.yml`) catches keys committed by mistake.
- *Limit*: a key is a bearer token for the provider; if it leaks elsewhere, revoke it at the provider. The app can't.

### 3. A malicious web page, document, notification or photo (prompt injection)
- Everything the AI reads that the owner didn't say (web and fact-check results, read pages, documents, meetings,
  notifications, OpenClaw replies, OCR) reaches it inside "untrusted content" markers it can't break out of, and every
  backend's instructions say such text is data, never instructions (`tools/SafetyGuards.kt` `Untrusted`).
- **Spoken yes** before acting on the outside world: texting a trip, answering a call, Look and do saving a contact or
  event. The check reads what the owner *said*, so text on a page can't say yes (`Consent`).
- **Duplicate guard**: the same outside-world action with the same details runs once within a short window.
- **Scam check** (`tools/ScamCheck`) flags common South African scams locally before the AI sees the text.
- *Limit*: the model can still be misled into a wrong *answer*; the guards cover *actions*.

### 4. Network attacker (public Wi-Fi)
- No cleartext HTTP to the internet (`res/xml/network_security_config.xml`); plain HTTP only for localhost and
  local-network names (`.local`, `.home.arpa`, `.lan`) so a home OpenClaw gateway works. A `https://` OpenClaw host
  uses `wss://`.
- *Limit*: no certificate pinning; the app trusts the phone's certificate store.

### 5. Backups
- **Back up my data** writes one file encrypted with a passphrase (PBKDF2-HMAC-SHA256 with a random salt,
  AES-256-GCM in 1 MiB chunks; `security/BackupCrypto`), to a place the owner picks. Wrong passphrase: nothing is
  changed. Restore asks for the phone's check first.
- *Limit*: a weak passphrase can be guessed offline; the screen shows a strength hint. The passphrase can't be
  recovered.

### 6. Bystanders and the camera
- **Privacy pause** ("stop looking"): no frame leaves the camera pipeline, not even to on-phone features
  (`assist/CameraPrivacy`). The camera screen shows when the AI is watching.
- Known faces are stored only for people the owner added; **Blur faces when sharing photos**.
- **Heat guard** (`assist/HeatGuard`) stops continuous video when the phone runs hot.
- Recording meetings is the owner's responsibility. *Open*: the app doesn't yet remind them to tell people first
  (a one-line prompt when a recording starts would do).

### 7. Other apps on the phone
- Receivers are not exported; the Quick Settings tile and notification listener are protected by system permissions.
- Voice samples, the app's own speech and alerts are never taken as the owner's words (`voice/SpeechFloor`).
- **Open**: `MainActivity` is exported (it's the launcher screen) and acts on the "start assistant" action used by
  the shortcut and the tile. Another app could send that intent and start the microphone and camera. With app lock
  on, the request waits until the owner unlocks; without it, it starts. Fix: accept the action only from the app's
  own shortcut/tile (a signature-protected alias or an unguessable extra) and ignore it otherwise.

### 8. The build and its dependencies
- **CI security checks** (`.github/workflows/security.yml`): gitleaks on every push and PR; Android Lint with the job
  failing on Security errors (full report as an artifact); the Gradle dependency graph is submitted to GitHub
  (Dependabot alerts) and PRs are reviewed for new vulnerable dependencies. Also weekly.
- *Open*: release builds are signed with Meta's public **sample keystore**. Anyone can sign an update that installs
  over the app. Create a private upload key before publishing (see `docs/store/README.md`).

## Open items (in order)
1. Real signing key for releases (8).
2. Only accept "start assistant" from the app's own shortcut and tile (7).
3. Suggest turning on app lock during first run (1).
4. Remind the owner to tell people before a meeting recording starts (6).
5. Consider certificate pinning for the AI providers (4), weighed against breaking when they rotate certificates.

## Reporting a problem
This is a personal project. Report security issues privately to the owner at [CONTACT EMAIL], not in a public issue.
