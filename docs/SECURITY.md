# Ubuntu Vision security notes

What Ubuntu Vision protects, against whom, how, and what is still open. Written 28 Nov 2026 from the code on `develop`;
keep it in step when security-relevant code changes. Privacy rules for users are in
[`docs/store/PRIVACY_POLICY.md`](store/PRIVACY_POLICY.md); this file is the engineering view.

## What there is to protect

| Asset | Where it lives |
|---|---|
| AI provider keys and OpenClaw tokens (Gemini, OpenAI, Anthropic, Tavily) | App settings, sealed with AES-256-GCM by a key in the Android Keystore (`security/SecretBox`, `SecretStore`, `KeystoreKey`) |
| Conversations, memories, notes, meetings, meals, documents, photos, known faces, SOS recordings, the "What Ubuntu Vision did" log | App-private storage (`files/`, `shared_prefs/`), never on shared storage |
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
- Home suggests turning app lock on once (a card with Turn on / Not now) while it's off.
- *Limit*: with app lock off and the phone unlocked, anyone holding it can use the app.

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
- **Only the phone's system certificate authorities** are trusted, written out in the config (`<trust-anchors>` with
  `src="system"` only, no `debug-overrides`), so a certificate a user or a fake "Wi-Fi login" page talks someone into
  installing can't read the app's traffic. `NetworkSecurityConfigTest` fails if user CAs, extra anchors or pins appear.
- Every web client (the shared OkHttp client in `util/Http.kt`, the Anthropic SDK's own OkHttp client, the Gemini Live
  websocket) uses Android's default trust manager, so all of them follow `network_security_config.xml`.
- *Limit*: no certificate pinning (decided, see below). A certificate wrongly issued by a CA the phone trusts, or a
  rooted phone with a CA added to the system store, could still intercept traffic.

#### Certificate pinning: decided against (29 Nov 2026)
Weighed for the AI providers (Gemini, OpenAI, Anthropic, Tavily). Not done, because the risk it removes is small and
the failure it adds would cut every user off at once.

What the providers served on 29 Nov 2026 (leaf issuer, root):

| Host | Issuing CA | Root |
|---|---|---|
| `generativelanguage.googleapis.com` (Gemini, also the Live websocket) | Google Trust Services WE2 | GTS Root R4 |
| `api.openai.com` | Google Trust Services WE1 (via Cloudflare) | GTS Root R4 |
| `api.anthropic.com` | Google Trust Services WE1 (via Cloudflare) | GTS Root R4 |
| `api.tavily.com` | Amazon RSA 2048 S23 | Amazon Root CA 1 |
| DuckDuckGo, Yahoo Finance | DigiCert Global G2 TLS RSA SHA256 2020 CA1 | DigiCert Global Root G2 |
| Open-Meteo, Open Food Facts | Let's Encrypt YE2 / YR1 | ISRG Root YE / Root YR |
| Hugging Face (offline brain download) | Amazon RSA 2048 M01 | Amazon Root CA 1 |
| GitHub (voice and language downloads) | Sectigo DV E36 | Sectigo Root E46 |

Why not:
- **The providers rotate and say not to pin.** Google issues from several intermediates (WE1, WE2, WR1…) and roots
  (GTS R1–R4) and publishes that it may switch without notice. OpenAI and Anthropic sit behind Cloudflare, which picks
  the CA for its edge certificates itself (Google Trust Services, Let's Encrypt or SSL.com) and changes it. Even the
  roots move: Let's Encrypt is already serving from its new "Root YE/YR" hierarchy. A pin to today's intermediate or
  root is a guess about tomorrow.
- **A wrong pin breaks the app for everyone at once, and fixing it is slow.** The app is sideloaded (no store
  auto-update yet), so a stale pin means Gemini Live, chat and search stop for every installed copy until each owner
  installs a new APK. An `expiration` date on the pin-set only limits *how long* that can last; it doesn't stop it.
- **The gain is small on Android.** Since Android 7, apps targeting API 24+ ignore user-installed CAs, so the usual
  public Wi-Fi interception (install this profile/certificate) already fails; we now state that explicitly. What
  pinning would add is protection against a public CA wrongly issuing a certificate for one of these hosts, which is
  rare and caught by Certificate Transparency. Anyone with root on the phone can strip pins anyway.
- **Not all hosts can be pinned.** The OpenAI-compatible base URL and the OpenClaw gateway are typed in by the owner,
  so their certificates are unknown at build time.
- What's at stake is each owner's own API keys and conversations; keys can be revoked and re-created at the provider.

What we did instead: the explicit system-only trust anchors and the test above, HTTPS everywhere except local-network
names, keys kept out of logs, crash reports and backups (section 2), and this record.

**Revisit when** the app ships through a store with auto-updates *and* the app can switch pins off remotely or by an
in-app update prompt, or if a provider starts publishing a stable pin set.

**If pins are ever added** (how to do it safely):
1. Pin the **public keys of CA certificates**, never the leaf: for each host, at least two roots or intermediates from
   *different* CAs the provider documents (e.g. for Google: GTS Root R1 and R4 plus the GlobalSign cross-sign).
2. Get each pin with
   `openssl s_client -connect HOST:443 -servername HOST -showcerts`, save the CA certificate as `ca.pem`, then
   `openssl x509 -in ca.pem -pubkey -noout | openssl pkey -pubin -outform der | openssl dgst -sha256 -binary | openssl enc -base64`.
3. Add a `<domain-config>` per provider in `res/xml/network_security_config.xml` with
   `<pin-set expiration="YYYY-MM-DD">` no more than 6 months out and the backup `<pin digest="SHA-256">` entries.
4. Remove the `noCertificatePins` test, and add one that every `pin-set` has an `expiration` in the future and at
   least two pins.
5. Set a reminder to refresh the pins and ship a release well before the expiration date.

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
- Recording meetings is the owner's responsibility; when notes start, the app says "Please let everyone here know
  you're recording".

### 7. Other apps on the phone
- Receivers are not exported; the Quick Settings tile and notification listener are protected by system permissions.
- Voice samples, the app's own speech and alerts are never taken as the owner's words (`voice/SpeechFloor`).
- `MainActivity` is exported (it's the launcher screen), so any app can send it the "start assistant" action. Only the
  app's own tile and long-press shortcut carry a random per-install token (`LaunchRequest`); a request without it
  just opens the app and never switches on the mic or camera. With app lock on, even a genuine request waits for
  the unlock.

### 8. The build and its dependencies
- **CI security checks** (`.github/workflows/security.yml`): gitleaks on every push and PR; Android Lint with the job
  failing on Security errors (full report as an artifact); the Gradle dependency graph is submitted to GitHub
  (Dependabot alerts) and PRs are reviewed for new vulnerable dependencies. Also weekly.
- **Release signing** (29 Nov 2026): release builds are signed with a private key (RSA 4096, valid to 2054). It is
  never in the repo: CI gets it from the `UPLOAD_KEYSTORE_BASE64`, `UPLOAD_STORE_PASSWORD`, `UPLOAD_KEY_ALIAS` and
  `UPLOAD_KEY_PASSWORD` Actions secrets, and the owner keeps the original and its password offline. CI checks every
  release APK's certificate SHA-1 against `releaseCertSha1` in `gradle.properties` and refuses to publish anything
  else. APKs up to 0.13.0 used Meta's public sample key, so those installs need one uninstall and reinstall
  (README, "Get the app"). Debug builds still use the sample key.

## Open items (in order)

Done 28 Nov: start-assistant token (7), app lock suggestion on Home (1), meeting recording reminder (6).
Done 29 Nov: private release signing key (8), with a SHA-1 check in CI.
Decided 29 Nov: certificate pinning for the AI providers (4): not pinned; system-only trust anchors instead.

## Reporting a problem
This is a personal project. Report security issues privately to the owner at tlhogikgatshe@gmail.com, not in a public issue.
