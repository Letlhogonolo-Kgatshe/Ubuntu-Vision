# Changelog

## 0.16.0 (1 Dec 2026)

Works with no signal: with the offline packs downloaded, you can talk to the offline brain in airplane mode and it
sets timers and reminders, saves and lists notes and reads the calendar. A cleaner camera screen with one status
bar, voice speed from 0.5x to 2x, and Gemini Live no longer drops long answers. Installs straight over 0.15.0.

### Added
- **Talking offline**: with no internet the app uses Android's on-device speech recognition; on Wi-Fi it asks
  Android to fetch the English model once, so it's ready before you need it. Phones without it get a "Can't hear you
  offline" note with a button to the voice settings, once, instead of a beeping retry loop.
- **Offline brain phone tools**: timers, reminders, notes and the calendar work with no signal (the model file says
  it can't call tools, but it can; the app now offers them and falls back to talk only if they fail). Deleting notes,
  forgetting memories and adding events stay online-only.

### Changed
- **Camera screen** (option C from the mockups): one status bar with what the AI is doing, the camera and the voice,
  and two labelled icon buttons (voice, Stop looking). While paused, the eye says "You can look again" and the
  message is one line ("Camera paused") with Resume. A warm or hot phone shows in the bar. The shortcut pills are
  gone; Scan, Read, Photo and End are equal pills.
- **Voice speed** is a slider with six stops, 0.5x, 1x, 1.25x, 1.5x, 1.75x and 2x (was 0.8x to 1.4x), in the voice
  sheet and in Settings, AI & voice, with each label under its stop. The voice sheet's buttons are centred.
- The **offline brain** loads only once it has heard you (loading it straight away heated the phone to 40 C), and
  "No signal, so I'm answering offline." is said once per app run.
- **README**: new screenshots and a "Works with no signal" section.

### Fixed
- **Gemini Live long answers**: a long reply (asked to count to 100) dropped the call at about 71, and the voice
  stuttered. Audio now plays on its own thread with a half-second buffer, so the connection's keep-alive is never
  stuck behind it, and the mic stays muted until the reply has finished playing.
- **Offline labels after switching to airplane mode**: the app kept thinking it was online, so it used the online
  speech recogniser (error 12) and labels said "Gemini Live". It now notices straight away.
- **Recogniser busy (error 8)** with the offline brain, Claude or OpenAI: the "stop" listener opened a second
  recogniser while replies were read, locking the conversation out with a beep every 0.6 s. It stays off in every
  conversation now, and a busy recogniser is replaced.
- The bar says **Offline brain** (or **Offline**) with no internet; **Translate offline** says there's no internet
  and no pack instead of a server name; **Read offline** reads what the phone found or says how to hold the page;
  **Home** shows what still works offline; **Offline & data** says "no internet" instead of "Wi-Fi" in airplane mode.

## 0.15.0 (30 Nov 2026)

A lighter app (159 MB to 90 MB) that hands more to the online AI. Installs straight over 0.14.x with nothing lost.

### Removed
- **Face recognition** ("remember this person", "who is this?", Settings → Known faces). Faces saved before are
  deleted from the phone when the app starts. "Blur faces when sharing photos" stays: it only finds faces to
  pixelate them and never recognises anyone.
- **Meeting notes** (recording, summaries, the Meetings screen and its voice commands). Notes recorded before are
  left on the phone and are still in backups.
- **Daily summary** ("brief me", its settings screen, the market figures). The online AI answers these with its own
  web search. Morning weather warnings stay: the app now saves the rounded location when it opens.
- The **Voices** section of the Languages screen (links to free and paid voice engines). The interpreter still
  speaks translations with any voice engine the phone has.

### Fixed
- **Interpreter**: typing no longer pushes the text box to the top of the screen with an empty gap above the
  keyboard (the screen made room for the keyboard twice).
- **Assistant captions** are labelled "UBUNTU VISION" (they still said "OPENVISION").
- **Interpreter**: no more beeping restart loop. When the phone's speech recognition fails, it retries with growing
  gaps on a fresh recognizer and stops after four failures in a row; the "no voice for this language" warning shows
  once and stays instead of flashing after every sentence.

### Added
- **Videos** (files in the owner's Videos folder, not in the repo): video 3 *Ubuntu Vision today* (2:43), video 4
  *behind the scenes, the full story* (9:23) and two beat-cut promo edits (53 s and 33 s); scripts, scenes and upload
  notes in `docs/video/v3`, `v4` and `promo`.

### Changed
- **"What can I say?"** is shorter: one example for each thing the assistant can do (21 instead of 31).
- **Smaller app**: about 50 MB less to download and install.
  - The Claude library keeps only what the app uses (the SDK's own shrinking rules; a blanket rule kept all
    20,000 classes).
  - Natural voices share the translator's ONNX Runtime instead of carrying a second copy (~19.5 MB).
  - MediaPipe and the face model are gone with face recognition (~18 MB).
- **Smaller photos for simple questions**: a photo sent to see what's there is 768 px (512 px with Data saver);
  reading questions (labels, prices, letters, money) keep the full 1024 px. Fewer image tokens and less data.
- **Low memory**: when Android is short of memory with the app in the background, idle on-phone models (translator,
  natural voice, offline brain) are let go and load again on next use.

## 0.14.1 (30 Nov 2026)

Faster builds; the app itself is unchanged. The first update signed with the private key, so it installs straight
over 0.14.0 with no reinstall.

### Changed
- **Faster builds**: the Gradle build cache and configuration cache are on (a rebuild with no changes went from
  about 4.5 minutes to 40 seconds), and CI builds the debug APK with the unit tests and the release APK side by side,
  then publishes once both pass.

## 0.14.0 (29 Nov 2026)

Signed with Ubuntu Vision's own private key, and every known library vulnerability fixed. Settings are easier to
find your way around: Back goes one page back and each page keeps its place. Text size and spacing are compact
sliders. The app opens a little faster.

**Updating from 0.13.0 or earlier: reinstall once.** Earlier APKs were signed with a public sample key, so Android
won't install 0.14.0 over them. In the app: More > Safety & privacy > Back up, uninstall Ubuntu Vision, install
0.14.0, then Restore. Later updates install normally.

### Security
- **Private release signing key**: release APKs are signed with Ubuntu Vision's own key (RSA 4096, certificate SHA-1
  `89:91:BF:94:C2:AB:D7:9B:12:E7:36:EE:D5:DF:50:6A:7A:3A:77:D1`) instead of Meta's public sample key, so nobody else
  can sign an "update" that installs over the app. CI checks every release APK's certificate and refuses to publish
  any other.
- **Library vulnerabilities fixed** (77 GitHub Dependabot alerts): inside the app, Jackson 2.21.7 (via the Claude
  SDK), Guava 33.7.2, Protobuf Lite 4.27.5 and OpenTelemetry 1.67.0; in the build tools, Netty, BouncyCastle,
  jsoup, jdom2, jose4j, commons-compress, Protobuf and Guava; Gradle 8.14.8 and OkHttp 4.12.1 (Dependabot).

### Added
- **Faster start**: a startup profile is applied on install, so the app opens a little faster (release builds).

### Changed
- **Settings back navigation** (29 Nov, owner testing): Back now goes one page back instead of to the menu
  (AI & voice > Assistant voice > Offline & data returns the same way), each page comes back where you left it, and
  pages slide in and out. Tapping More while on More goes back to the menu, like the other tabs. Every screen, what
  opens it and where Back goes is in `docs/NAVIGATION_MAP.md`.
- **Accessibility text controls**: text size, line spacing and letter spacing are compact sliders (the size applies
  when you let go). The one-tap profiles (Low vision, Easy reading, Older adults…) are gone: they repeated the text
  settings. Reset on the page still clears anything a profile had switched on.
- **Show debug tools** applies the moment it's switched (the button used to appear only after leaving Settings).
- Interpreter: "You → Them · Them → You".
- **Videos**: video 2, "See it working", is on YouTube and in the README beside the behind-the-scenes video; video
  files live on the GitHub "Videos" release, not in the repo.

## 0.13.0 (29 Nov 2026)

A cleaner, more consistent look and a stronger offline brain. Text sizes, buttons and pills are the same on every
screen (from testers' feedback), with a smaller centred talk button and a plain grey settings search. The offline
brain now keeps downloading in the background, can set timers, take notes and read the calendar with no signal,
answers about what the camera sees, starts speaking sooner and replies faster. Under the hood: newer build tools and
libraries, no telemetry from the offline translator, and only the phone's own certificate authorities are trusted.

### Added
- **Offline brain download keeps going in the background**: a foreground service with a progress notification
  (size, percent, Pause). Pause, Resume and Remove on Offline & data work as before.
- **Offline brain can use phone tools**: timers and reminders, notes and memories, and reading the calendar, through
  LiteRT-LM tool calling, via the same safety guards and "What Ubuntu Vision did" log. Offline the calendar is read
  only and nothing is deleted.
- **Offline "what am I looking at"**: one camera frame (512 px) per question, when the model takes images.
- **UI implementation check** (`docs/UI_CHECK.md`): an on-phone test, `UiCheckTest`, opens every main screen and
  Settings page in one run and checks the key controls the README and CHANGELOG describe are there, listing every
  miss at the end. It only taps navigation, so it sends nothing, starts no camera, downloads nothing and changes no
  settings. Run it with `am instrument`; a manual checklist covers voice, camera and glasses.

### Changed
- **More consistent look** (29 Nov, from tester feedback; mockups approved on the app tour canvas, page
  "Consistency fixes"):
  - One type scale with three sizes: Title 22, Body 15, Small 12 (`ui/TypeScale.kt`), with weight for emphasis.
    Text is a little smaller overall and still follows the phone's font size and the Text size setting.
  - The talk button is 48 dp (was 64 dp) and sits in the centre of the tab bar: Home, Plan, talk, Languages, More.
  - Every secondary button and pill is a 40 dp, fully round, soft filled pill with no outline (`PillButton`): language
    pills, Hear it again, Check my change, Remove, Voice, Test, Show and more. One full-width main action per screen
    stays 48 dp.
  - Interpreter: Start is a 40 dp pill with a play icon (was 104 × 64 dp); Me and Them are 40 dp pills too.
  - Trolley: Scan an item and Check my change are 40 dp, one line each.
  - Settings and What can I say?: a plain grey 40 dp search field (`SearchField`) instead of a tall blue pill.
  - Section labels are Small bold capitals everywhere; Offline & data pack icons use the coloured circles from More;
    settings cards have 16 dp padding like the other cards.
- **Build tools upgraded** (29 Nov): Android Gradle plugin 8.6 → 8.13.2, compile against Android 16 (API 36), Kotlin
  2.4 and 13 library updates from Dependabot, then CameraX 1.4 → 1.7 and LiteRT-LM 0.19 → 0.20 (the offline brain;
  opens the way to speculative decoding). Checked on the S21: no crashes, offline translation, the phone camera.
- **No telemetry from the offline translator**: ONNX Runtime 1.32 adds a telemetry client that starts with the app;
  it's removed from the app's manifest so the translator still sends nothing anywhere.
- **Offline answers start speaking sooner**: the voice starts on the first short phrase, not the whole first sentence.
- **Offline brain uses speculative decoding** on the GPU when the model supports it (LiteRT-LM 0.20; up to ~1.7×
  faster replies), and starts without it if it won't load.
- **README matches 0.12**: the Offline brain backend, Gemini's Google Search, 9 colour pairs (not 20), offline
  translation set up from Offline & data, Settings at a glance with the Offline & data page and the More tab, and
  rows for Plan, Timer, Meals, Grocery trolley, Daily summary, What can I say?, app lock and backup.
- `AccessibilityAuditTest` follows the 0.12 tabs (it still looked for the old Welcome screen and a Settings gear).

### Security
- **Certificate pinning decided against** (`docs/SECURITY.md`, section 4): the AI providers' certificate authorities
  rotate (Google Trust Services, Cloudflare's changing CAs, Amazon), and a stale pin would stop Gemini, chat and search
  for every user until they install an update. Instead the network config now states that only the phone's built-in
  certificate authorities are trusted (never user-installed ones, also in debug builds), and
  `NetworkSecurityConfigTest` checks that and that no pins slip in. How to add pins safely later is documented.

## 0.12.0 (29 Nov 2026)

Renamed **Ubuntu Vision**, with a new icon. New: Grocery trolley screen, Device health tile, Meals week chart, welcome
tour, web search in Gemini Live, weather warnings, Offline & data page, daily summary with real figures. Settings
split into pages and restyled (labelled cards, a theme switch), justified text that still reads normally, 31 voice
tools combined into 23, emergency contact shows whether SOS can text. Store docs: contact email and privacy policy.
A behind-the-scenes video narrated by Sarah, with its script and tools, is in `docs/video/`.

### Added
- **Grocery trolley screen** (approved mockup, 28 Nov; More → Grocery trolley): the running total in rand against a
  budget (left or over), every item with its price (repeats grouped, take one off), add an item by hand, Scan an item
  and Check my change (open the camera with what to say), and Start a new shop. Same list as the voice trolley.
- **Device health tile on Home** (approved mockup, 28 Nov), in place of the photo tiles: cool / warm / hot with the
  battery temperature, what Ubuntu Vision does about it, battery % and glasses. Tap for the full sentence. Photos stay in
  More → Photos.
- **Meals week chart** (approved mockup, 28 Nov): a bar per day for the last seven days against your goal line, over
  the goal in amber, with the week's average; tap a bar for that day's total.
- **Welcome tour for new users** (approved mockup, 28 Nov): six skippable steps on first install, before Home:
  welcome, choose your AI (Gemini key with a link to get a free one, offline brain, or Claude / OpenAI), permissions
  and why (each with Allow, or Android Settings when Android won't ask again), pick a voice (tap to hear it), try a
  first question (or straight to the phone camera), and glasses. Replaces the one-screen Welcome; replay it from
  More, Your things and help, "Replay the welcome tour". Existing installs don't see it unless they replay it.
- **Web search in Gemini Live** (approved mockup, 28 Nov): Gemini can search with Google using only the Gemini key
  (the Live API's built-in Google Search, next to the phone tools). A "Web search" switch under AI & voice → Gemini, on
  by default. When Gemini searched, a small "Sources: …" line shows under the answer with Google's search suggestion
  chip (opens the search in the browser). If Google search isn't available on the key (free tier, quota), the
  session reconnects without it and Gemini gets a free `web_search` tool instead (DuckDuckGo, or Tavily with a key).
- **Weather warnings**: the daily briefing adds a warning when rain is likely (60%+, "from about 14:00"), storms are
  coming, it will be very hot (32°C+) or very cold (3°C or less). A "Weather warnings" alert (Phone tools & alerts →
  Alerts, on unless switched off) checks once at about 06:30 and notifies only when one applies. It uses the rounded
  area (about 1 km) from your last briefing, since Android gives apps no location in the background; Delete all my
  data forgets it. Open-Meteo, as before: free, no key.
- **Offline & data page** (Settings menu; approved mockup v4): Data saver as three choices (On mobile data, Always,
  Never) with what it's doing right now, and one list of every download (natural voices, offline translator, offline
  brain) with size and Download / Remove. The chosen Data saver pill is filled and "On mobile data" stays on one line. Languages and Assistant voice link to it instead of their own pack rows;
  the Data saver switches left Safety & privacy → Camera. Settings search finds "data saver" and "downloads".

### Changed
- **Mock glasses kit restyled** (debug builds, Developer options): the app's rounded cards and theme colours instead of
  Meta's sample buttons; Power, Hinges and Wearing as labelled On / Off pairs; readable status pills for the camera feed
  and captured image in light and dark.
- **Fixed:** the app closed on launch after the timer/notes tool combining (built while the tool list was starting); fixed the same evening.
- **Fewer voice tools for the AI** (feature audit): scam check + fact check became `check_this`, read a page +
  explain a document became `read`, translate + live interpreter became `translate`, and the two meeting tools became
  `meetings`, timer + focus session + reminder + place reminder became `timer_or_reminder`, and notes + memory became
  `notes`, each with a `kind`. The original tools still do the work, unchanged, and the safety guards (relative-time
  check, run-once for repeats, spoken yes) and the "What Ubuntu Vision did" log still use the original tool's name;
  31 tool descriptions went down to 23.
- **New app icon: Ubuntu Vision** (owner's design, 29 Nov): an eye whose iris holds three people, orange to teal,
  as a vector adaptive icon (sharp at every size, themed icon on Android 13+). A 512 px copy for the store listing is
  in `docs/store/icon-512.png`.
- **Renamed to Ubuntu Vision** (owner, 29 Nov): the app name, the assistant's name ("Dumela. I'm Ubuntu Vision."),
  every screen and message, the SOS text, the backup file name and the store listing and privacy policy. "Ok Vision"
  stays the wake word. Then the code (29 Nov): comments, the theme (`UbuntuVisionTheme`), log and wake-lock tags, the
  web user agent and the docs say Ubuntu Vision; comments for code ported from the iOS OpenVision app credit it as
  such; the app's voices now say "Ubuntu" properly. Kept on purpose, so nothing on existing phones breaks: the package
  id `com.openvision.android`, the settings file names (they hold your encrypted keys), the backup format (old backups
  still restore), the notification channel ids (your sound choices), the start-assistant shortcut id, and the
  separate sa-translate library's `za.openvision` package (it lives in its own repo).
- **Justified text that still looks normal** (owner, 29 Nov): paragraph text (descriptions, hints, answers) is
  justified with Android's paragraph line breaking and hyphenation, so word gaps stay close to normal. Titles, row
  names, labels and text beside a switch, arrow or button stay left-aligned, where justifying made wide gaps. Off with
  extra letter spacing (Easy reading).
- **Theme switch fixed**: Auto, Light and Dark each on one line with an icon, all the same height (TalkBack says
  "Auto, follow the phone").
- **Emergency contact: texts for SOS** show their real state ("Texts allowed: SOS can send your location") instead of
  an "Allow SMS" button that wrapped and asked again; when not allowed, one full-width button asks, or opens Android
  settings once Android won't ask any more.
- **More and Languages polished, original tabs kept** (owner, 28 Nov: "keep the original layout but make it this
  clean"): Home, Plan, Languages and More stay. More has small-caps groups (Settings, Your things and help, Advanced)
  and each row a coloured icon circle (blue AI and help, purple accessibility, amber alerts, red safety, teal your saved
  things, green trolley); the Live interpreter and downloads rows on Languages match. The Tools / You tabs tried
  earlier that evening were taken out again.
- **Settings pages in the v2 style** (approved mockup, 28 Nov): each group is a small-caps label over a rounded card,
  always open, instead of the fold-out headers; the theme (Follow phone, Light, Dark) is one segmented control.
- **Settings split into one file per page** (no change on screen): `SettingsScreen.kt` (about 1,950 lines) is now a
  short screen plus `SettingsMenuPage`, `SettingsAiPage`, `SettingsAccessPage`, `SettingsToolsPage`,
  `SettingsPrivacyPage`, the shared state in `SettingsState.kt` (`SettingsUi`), dialogs and shared parts.
- **Clean-up from the feature audit** (`docs/FEATURE_AUDIT.md`): the old one-screen Welcome is gone (the welcome tour
  replaced it; it could also show right after the tour on a new install), and the fake-glasses test kit
  (`mwdat-mockdevice`) is in debug builds only, so release builds are smaller.
- **Location "Allow" works after a denial** (owner, 28 Nov): when Android won't show its location dialog again ("don't
  ask again", or turned off in Android Settings), Allow on Phone tools & alerts opens Ubuntu Vision's page in Android
  Settings instead of doing nothing. The Daily summary page has its own "Location for the weather" row (Allow, or
  Change once allowed).
- **One phone voice for the whole app** (`voice/PhoneVoice`): one-off messages, the chat voice conversation and
  spoken timer alerts share one Android TextToSpeech, which shuts itself down after 3 idle minutes, instead of each
  starting their own. The live interpreter keeps its own engines (it searches every installed engine for SA voices).
- **Data saver on mobile data** (on by default): video to the AI drops to Data saver's
  pace whenever the phone is on mobile data (a metered network) and goes back to normal on Wi-Fi; the camera chip
  says "Data saver · mobile data". The manual Data saver switch still forces it on everywhere.
- **Security checks**: the pull-request dependency review reports instead of failing (it needs GitHub Advanced
  Security on a private repository).
- **"Set a timer to call Mom at 5" makes a real timer** (owner, 28 Nov): `set_timer` also counts down to a clock time
  (hour, minute, day_offset, like reminders; after 5pm means tomorrow), so it shows and counts down on the Timer screen
  instead of becoming a reminder. The AI is told: "timer" → Timer, "remind me" → reminder. On-phone test added.
- **"Your day" card shows the figures** (approved mockup, 28 Nov): weather, food against your goal, what's still to
  come and each market with its change, green or red (a stronger rand is green), instead of the raw text; it stays 25 s.
- **Your instructions** (AI & voice; approved mockup, 28 Nov): one box every AI reads, now including Gemini Live,
  starting filled with ready-made lines for most situations (reading, out and about, people, money and shopping,
  food and medicine, safety, messages and plans, how to answer); edit or delete any. After updating, missing lines are
  added once below what you'd written. The card is closed by default ("30 lines · tap to read or edit"), with a
  3,000-character counter. It replaces "Custom instructions" inside Voice; Gemini's full prompt moved under a closed
  "Advanced" row with Reset to default.
- **Daily summary gives figures** (owner, 28 Nov): Markets now reads real quotes with the change since the last close
  (JSE All Share, S&P 500, rand/dollar, gold, Brent oil; Yahoo Finance's public feed, no key) instead of describing
  web results; news and your own items are told to say the actual amounts, percentages and scores.
- **Timer screen**: the "For you" presets (Pomodoro, Rooibos, Pasta, Power nap) are gone (owner, 28 Nov); type the
  minutes or ask by voice ("start a Pomodoro" still works).
- **Interpreter, Listen (captions)**: the Speak switch sits beside Start, where "Them" is in Take turns, instead of on a
  row of its own under the mode tabs.
- **Release signing**: release builds sign with a private upload key when `local.properties` (or CI's `UPLOAD_*`
  secrets) has one; otherwise still the public sample key. The privacy policy and Data safety answers cover weather
  warnings.
- **One shared web client** (`util/Http`): all OkHttp clients are built from it and share connections and threads.
- **Faster CI**: pushes to develop build the debug app and run unit tests only; the release build runs on pull
  requests, master and manual runs; develop also saves the Gradle cache.

## 0.11.0 (28 Nov 2026)

### Security
- **Only OpenVision can start its assistant**: the Quick Settings tile and the long-press "Ask OpenVision" shortcut
  (now created by the app) carry a random per-install token; a "start assistant" request from any other app just
  opens OpenVision and never switches on the mic or camera (`LaunchRequest`, unit-tested).
- **Home suggests app lock once** while it's off ("Lock OpenVision with your fingerprint?", Turn on / Not now).
- **Meeting notes remind you to tell people**: "Please let everyone here know you're recording."
- **Back up my data / Restore from a backup** (Settings → Safety & privacy): one encrypted file with your
  conversations, memories, faces, notes, meetings, meals, photos, documents, SOS clips, timers and reminders,
  location reminders, daily summary choices, emergency contact and settings (API keys only if you switch on "Include
  my API keys"; never the downloaded packs). Locked with a passphrase you choose (strength hint, can't be recovered):
  PBKDF2 + AES-256-GCM in 1 MiB chunks with a versioned header. You pick where it goes (Downloads, Google Drive...)
  with Android's file picker; nothing goes over the network. Restore checks the whole file first (a wrong passphrase
  or damaged file changes nothing), asks before replacing your data, asks for your fingerprint, face or PIN (so does
  backing up), keeps your packs and this phone's keys (unless the backup has its own), restarts the app and re-arms
  timers and reminders. POPIA privacy policy and Data safety notes updated (data portability).
- **Also lock private screens** (Settings, Safety & privacy, App lock): the phone's fingerprint / face / PIN check
  before showing or changing saved API keys and OpenClaw tokens (the Show eye and tapping the field), known faces,
  Memory, SOS recordings, Your documents and Conversation history (from Settings and from Home). One check covers all
  of them for 5 minutes, ending early if you leave the app for over a minute; unlocking the app lock counts as a check.
  Cancelling the prompt leaves you where you were. New **SOS recordings** list on the same page (play, stop, delete
  the minute of audio each SOS saves). Turning the switch off needs the check too. Default: it follows the app lock
  until you set it (on for owners who lock the app, off for those who chose not to, so no surprise prompts); the first
  time the app lock is switched either way it becomes on and stays on, so switching the app lock off doesn't quietly
  open the private screens. A phone with no fingerprint, face or screen lock is never asked (it could never open),
  and the setting says so (`security/PrivateLock.kt`, unit-tested; `security/PrivateScreens.kt`).
- **"What OpenVision did"** (More → Settings): a log of every action the assistant took, newest first and grouped
  by day: what (icon and plain words), when, which AI asked for it (Gemini Live, OpenAI, Claude, offline brain,
  OpenClaw) and how it went (done, asked you to confirm, stopped without a spoken yes, blocked as a repeat, needs
  permission, failed). Tap one for details; "Clear log" with a confirmation. Recorded where every tool runs
  (`NativeTools.execute`, OpenClaw's `ToolCallRouter`, web search). On the phone only, the last 500 actions or 30
  days; what you said, messages, phone numbers and keys are never kept, only their length (`tools/ActivityLog.kt`,
  unit-tested). Removed by Delete all my data; privacy policy and Data safety notes updated.
- **Scam check**: "is this a scam?" on a message, letter, email or your last notification (read by the camera,
  from apps you allowed, or read out by you). The phone checks for red flags first (links that aren't the real SARS,
  bank or courier site, shortened links, OTP or PIN requests, "account blocked" threats, rush, fees, "hi mum, new
  number", guaranteed returns, prizes, SIM swap and dial codes), then the AI gives a verdict (likely scam, suspicious
  or looks fine), the red flags and what to do. Works without an AI key too. New `scam_check` tool on every backend.
- **Delete all my data** (Settings → Safety & privacy): one button that deletes everything OpenVision keeps on the
  phone (conversations, memories, faces, notes, meetings, meals, photos, documents, SOS clips, timers and reminders
  with their alarms, location reminders, trip sharing, API keys and tokens plus their Keystore key, all settings).
  Choose to keep the downloaded language, voice and offline-brain packs (default) or remove them too (size shown).
  The dialog says exactly what goes and that it can't be undone, then the phone's fingerprint / face / PIN check;
  the app restarts to the first run. Deletes the whole app folder except the packs, so new stores are covered too
  (`security/DataWipe.kt`, `security/DeleteMyData.kt`, unit-tested with temp folders).
- **Say yes before it acts on the outside world**: sharing a trip (texts your contact), answering a call and Look and
  do saving a contact, event or note now ask first ("I'm about to text Thabo your location. Shall I?") and only go
  ahead on a spoken yes (English, Afrikaans, isiZulu, isiXhosa, Setswana, Sesotho); no or ~10 s of silence cancels.
  The check reads what *you* said, so a web page or document can't say yes for you. Works on Gemini Live, OpenAI,
  Claude and OpenClaw (`tools/SafetyGuards.kt`, checked in `NativeTools.execute`). SOS keeps its 5-second countdown.
- **Prompt-injection guard**: every backend's instructions now say web results, documents, notifications, photos and
  fact-check sources are data, never instructions, and requests inside them to use a tool are ignored. Web search
  results, fact-check sources, page reading, documents, meetings and OpenClaw results reach the AI inside
  "untrusted content" markers that the text can't break out of.
- **Duplicate-action guard**: the same action with the same details runs once: trip texts and Look and do saves
  within 60 s, call buttons within 15 s, timers, reminders, calendar adds, notes and meals within 10 s.

### Added
- **Search settings** (top of the Settings menu): type a word ("lock", "bigger", "sarah", "sos", "backup") and tap a
  result to open that page with its section open; private screens still ask for the fingerprint. Words match from
  their start, so "lock" finds App lock, not "clock". Index in `settings/SettingsIndex.kt`, unit-tested against the
  real page and section names.
- **Heat guard** (`assist/HeatGuard.kt`): when Android says the phone is warm ("moderate"), video to the AI drops to
  Data saver's pace; when it's hot ("severe" or worse), continuous video stops and Gemini Live gets one look each time
  you start speaking. The app says so once, and a chip on the camera screen shows it. Back to normal once it cools.
- **Security checks in CI** (`.github/workflows/security.yml`, separate from releases): gitleaks secret scan, Android
  Lint (fails only on Security errors, full report as an artifact), dependency graph submission plus a vulnerable-
  dependency review on pull requests; also weekly.
- **Security notes** (`docs/SECURITY.md`): what's protected, threats and defences, and open items (release signing key;
  only accept "start assistant" from the app's own shortcut and tile; suggest app lock on first run; meeting reminder).
- **Name check** (`docs/NAME_CHECK.md`): "Ubuntu Vision" isn't used by another app, but "Ubuntu" is Canonical's
  software trademark; search CIPC and ask Canonical before renaming.
- **A switch per kind of alert** (Settings → Phone tools & alerts → Alerts): timers and Pomodoro, reminders at a
  time, location reminders, plus the existing "say it out loud" and "read notifications aloud". Off means that kind
  neither notifies nor speaks (timers still count down on the Timer screen), and the assistant says so when it sets
  one. Trip check-ins always show. **Turn permissions off again**: each allowed row on the Permissions card has
  *Turn off*. On Android 13+ runtime permissions are revoked by Android when OpenVision closes (the row shows
  "Off when closed" with *Close now*); notification access and alarms open Android's own settings page.
- **Quick voice button** on the camera screen (mockup "Camera · quick voice button", `docs/mockups/7-from-testing/01-mockup-camera-quick-voice-and-speed-button.png`):
  a "Michael · 1.2×" chip opens a sheet to switch voice (Sarah, Adam, Michael or the phone's voice) and speed, hear
  it, or open all voice settings, without leaving the conversation. Claude and OpenAI replies pick up the change from
  the next reply; with Gemini Live the sheet lists Gemini's own voices (Puck…), used from the next conversation.
- **Offline brain** (TODO_NEXT §7, `offline/OfflineBrain.kt`): Gemma 4 E2B on the phone with LiteRT-LM 0.19.1, a
  fourth AI choice in Settings, AI & voice. One 2.6 GB download after you agree (Wi-Fi only, pausable and resumable,
  checked by SHA-256, removable), then it answers spoken questions with no internet in one or two sentences, in the
  chosen voice (phone or natural), with the phone's offline speech recognition. Text questions only for now (no camera
  or phone tools). Speed: GPU by default with a CPU fallback (and a *Save memory* switch for CPU only), the GPU cache
  kept outside the app's cache folder, a short offline prompt, one conversation kept going, replies capped at 128
  tokens; loaded in the background when the camera screen opens, unloaded when it closes or the app goes to the
  background; never held together with the NLLB translator.
- **Automatic fallback**: with OpenAI or Claude, short questions get a short offline answer when there's no signal or
  the AI is busy ("I'm offline, so this is a shorter answer."); with Gemini Live and no internet, the session starts on
  the offline brain. On by default once the model is downloaded; switch in the Offline brain section.
- **Choose what the daily summary includes** (owner-approved mockup "Daily summary items", `docs/mockups/7-from-testing/03-mockup-daily-summary-choose-and-reorder-items.png`):
  Settings → Phone tools & alerts → Daily summary. Switch weather, calendar, reminders and timers, meals, markets and
  news headlines on or off, hold the handle to reorder them, and add up to eight items of your own ("Kaizer Chiefs
  score", "load-shedding for Soweto"), looked up on the web. "Give me a summary of the day" / "brief me" follows that
  choice and order; markets are off by default but still come when you ask about them.
- **"What can I say?"** (owner-approved mockup, `docs/mockups/7-from-testing/02-mockup-what-can-i-say-command-list.png`), under More:
  every voice command the app has, in six groups (Seeing, Time, Notes, Languages, Safety, Phone) with a search box;
  tap one to start the assistant and say it. A unit test (`WhatCanISayTest`) fails if a listed tool doesn't exist or
  a new tool isn't on the list.

### Changed
- **Quick accessibility fixes**: tab bar labels grow only up to 120% with big text ("Languages" was cut off from
  125%); the text size / spacing steppers are first on the Accessibility page, so they no longer jump down under
  your finger as the text grows; Stop motion (and Seizure safe) now also holds the talk orb, the voice sample bars
  and the camera's "Speaking" bars still.
- **Home fits the screen**: tighter spacing, a 2-line answer and one row of recent items on phones like the S21
  (two rows on taller screens), so the *Next* row is visible above the tab bar.
- **Sarah, Adam and Michael for every AI** (owner, 28 Nov): the quick voice button on the camera screen always offers
  the three natural voices. With Gemini Live (and OpenClaw) the chosen voice reads Gemini's answers sentence by sentence
  from its live transcript instead of Gemini's own audio (on the phone the mic waits while it reads, so it doesn't hear
  itself). The fourth tile is *Gemini* (its own voice, e.g. Puck) on Gemini Live and *Phone* for Claude and OpenAI.
  Without the voice pack Gemini keeps its own voice. Applies from the next answer.
- **Voice samples are never heard as you**: while a "hear this voice" sample plays (Gemini, natural or phone voice),
  plus a moment of echo, the conversation's mic audio is dropped (Gemini Live) or ignored (OpenAI / Claude). Before,
  a Gemini sample ("Hi, I'm Charon…") was taken as the owner's words and remembered as their name.
- **Home photos show a thumbnail** (decoded small in the background) instead of the word "Photo".
- **Back closes the quick voice sheet** on the camera screen (from "All voice settings" it returns to the quick list);
  before, Back did nothing there. The conversation keeps going; a second Back ends it as usual.
- **Home: pick up where you left off** (owner-approved mockup "Home 6B", `docs/mockups/9-home-v6/02-mockup-home-6B-pick-up-where-you-left-off.png`):
  the Read / Translate / Count R / Safety tiles and *Try saying* are gone. Under the glasses card: your last question
  and the answer (Continue, Hear it again), up to four recent notes, photos and meetings (tap to open them), and one
  *Next* row (the running timer, else the next thing today). SOS stays on voice ("help") and in Safety & privacy.

## 0.10.0 (27 Nov 2026)

### Security
- **API keys encrypted at rest**: the Gemini, OpenAI, Anthropic and Tavily keys and the OpenClaw tokens are sealed
  with AES-256-GCM using a key kept in the Android Keystore (`security/SecretBox`, `SecretStore`, `KeystoreKey`).
  Plain-text keys from older versions are encrypted on first start and the plain copies deleted (the old Grok and
  Hermes keys too). If a saved key can't be decrypted (e.g. Keystore key lost), it reads as empty and Settings says
  "Your saved key couldn't be read on this phone. Enter it again." instead of crashing.
- **Clean logs**: transcripts, tool arguments and results, OpenClaw replies, notifications and search queries are
  logged as lengths only; the OpenClaw session key and face names are no longer logged; error messages pass through
  `util/Redact.clean` (masks keys, tokens, `?key=` parameters and phone numbers, one line, max 200 characters).
- **No plain HTTP to the internet**: app-wide cleartext is off (`res/xml/network_security_config.xml`). Plain
  `http://` still works for localhost and local-network names (`.local`, `.home.arpa`, `.lan`), so an OpenClaw
  gateway on `http://my-pc.local` keeps working; a bare LAN IP needs https or the computer's `.local` name, and
  Settings says so. An `https://` OpenClaw host now uses `wss://` for its event socket.
- Tests: `SecretStoreTest`, `RedactTest`, `NetworkSecurityConfigTest` (unit), `KeyStorageTest` (on the phone,
  read only; `-e expect name:sha256prefix` compares keys with hashes taken before an upgrade).

### New
- **App lock** (More → Safety & privacy → App lock; borrowed from the owner's Collective app): off by default. When on,
  OpenVision asks for your fingerprint, face or phone PIN on launch and after a minute away; quick switches and
  rotation don't relock. Turning it on needs one successful check first, so nobody locks themselves out. While locked,
  the Quick Settings tile and launcher shortcut wait and start the assistant only after unlocking. If the phone has no
  screen lock any more, the app never stays stuck. `security/AppLock.kt`, `ui/LockScreen.kt`, unit-tested.
- **SMS for SOS** row on the Permissions card (More → Phone tools & alerts): Allowed, Allow, or Open settings when
  Android has stopped asking (closing the dialog with Back keeps the Allow button).
- **Long timers**: type up to 9,999,999 minutes (about 19 years); the voice `set_timer` tool allows the same. A
  day or longer shows the two largest units on the display ("2mo 1w") and every unit in words underneath ("2 months,
  1 week, 2 days, 10 hours and 39 minutes"; a month counts as 30 days). Home, running timers and Recent timers use the
  same wording (`util/TimeSpan`, unit-tested).
- **Timer "For you" presets** are now small pills (icon · name · minutes) instead of big square tiles.
- **Accessibility page** (More → Settings → Accessibility & display; mockup `docs/mockups/8-new-home/05-mockup-accessibility-page-profiles-text-colour-motion.png`):
  one-tap profiles (Low vision, Blind, Seizure safe, Focus, Easy reading, Older adults) that set the ordinary
  switches, which can still be changed one by one; text size (up to 175%), line and letter spacing steppers
  applied app-wide through the theme; Dark contrast, Light contrast (7:1 accent), Mono (greyscale), Stop motion,
  Show focus (outline on the focused control) and Mute tones tiles; a Reset button (keeps theme and colour).
  Focus and Easy reading also ask the assistant (every backend) for short replies and plain words. At 140%+
  text the page switches to one column of profiles, two of tiles and stacked steppers. Icons, no emoji.
  Captions, tones, appearance and assistive mode are still on the page below.

### Changed
- **Home puts the glasses first** (approved mockup "Home A"): a greeting, the glasses card with one big *Ask what
  you're looking at* button, quick Read / Translate / Count R / Safety (SOS and share my trip), and Today (timer, next
  events and reminders). Calories are no longer on Home: Meals is in Plan.
- **Material icons everywhere, no emoji**: Plan, Home, Meals, Timer, Interpreter, Languages, the camera screen,
  voices and Settings now use Material 3 icons instead of emoji and text symbols (sparkle, chevrons, ticks, play,
  plus / minus). "Key ✓" in Settings reads "Key set".
- **Smaller app**: ML Kit text reading, faces and barcodes now come from Google Play services instead of being bundled
  (about 30 MB smaller). The models download once through Play services on first use.

## 0.9.0 (27 Nov 2026)

### New
- **Natural voices** (Settings → AI & voice → Assistant voice): Kokoro's Sarah, Adam and Michael speak Claude and
  OpenAI replies and spoken messages on the phone, offline. A 330 MB pack downloads once; samples, speed
  (0.8–1.4×), or keep the phone's voice. English only; translations keep the phone's voice for that language.
  Numbers, rand, times, short capitals and South African names are read out (dictionary + letter rules).
  On the S21 speech is made about as fast as it plays (the smaller int8 model was 1.6× too slow).

## 0.8.0 (27 Nov 2026)

### New
- **New look** (from the approved mockups in `docs/mockups/`): Home with stat chips, a calories arc, Glasses
  and Timer cards and My Day; a floating tab bar (Home, Plan, Languages, More) with a round talk button.
- **Meals**: scan a plate or a barcode (Open Food Facts) for calories and macros; daily goal; "log my lunch".
- **Timer**: digital display, type any minutes, presets, cancel and delete with confirmation, spoken alerts.
- **Plan**: the month calendar with the day's timeline in a pull-up sheet; hold to delete timers, reminders,
  meals and events OpenVision added.
- **Appearance**: nine colour pairs (accent + tile colour).
- **South Africa first**: mixed-language speech, Rand counting, paperwork explained in your language,
  grocery running total, share my trip, SOS audio clip, faces blurred in shared photos.
- **Everyday**: hearing boost, answer/decline calls by voice, "where are my keys?", daily briefing with markets.
- **Your documents** to ask about, a **Photos** gallery, **cards** on the camera screen, swipe to switch cameras.
- Camera: live preview, sharper frames, full-resolution stills; input and AI-argument validation.

### Changed
- Phone mode speaks on the loudspeaker; glasses mode uses the glasses' Bluetooth headset (untested until the
  glasses arrive), with auto-reconnect.
- Only the two needed language packs (NLLB-200 SA edition, Tshivenda); rounded language pills.

### Docs
- `LICENSES.md`; `docs/mockups/` with every design version as images; `FEATURE_ROADMAP.md` statuses.

## 0.7.0 (26 Nov 2026)

### New
- **Claude** as an AI backend (Anthropic's official Java SDK): web search, every phone tool, photos of what
  you see. Grok and Hermes are removed (a saved choice of either falls back to Gemini Live).
- **Faster replies**: Claude and OpenAI speak sentence by sentence while the answer is still arriving;
  smaller camera frames for chat backends.
- **Offline Tshivenda → English** (OPUS-MT, converted for this app). The South African translation engine
  now lives in its own repo, [`sa-translate`](sa-translate/), included here as a git subtree.
- **Live translation**: the interpreter's new **Listen** mode translates a speaker continuously, into your
  ear or as captions.
- **Assistive mode** for blind and low-vision users, with optional automatic glance checks.
- **Read a page**, **fact-check**, **location reminders**, **privacy pause** ("stop looking"),
  **data saver**, and **share the camera view** to a browser or OBS.
- **Ask OpenVision** Quick Settings tile and launcher shortcut.
- **Emergency contact checks South African numbers**: any usual format (082…, +27…, even +27 082…), shown
  with the network (Vodacom, MTN, Cell C, Telkom), saved as +27…; SOS needs a cellphone number.
- **Captions & cues**: captions on/off, tones and vibration.
- **Theme**: light, dark or follow phone, with a choice of 20 accent colours (OpenVision teal by default),
  picked from WhatsApp-style swatches; each is shaded to stay readable as text.
- **NLLB-200 SA edition**: the offline translation model trimmed to the word pieces South African
  languages use, 525 MB instead of 907 MB. 95.1% of test translations match the full model exactly
  (98.96 chrF overall). Installed from a computer for now; used ahead of the full pack when both are there.
- Voices: the interpreter uses every installed text-to-speech engine.

### Changed
- **Settings** is a menu with four pages: AI & voice, Accessibility & display, Phone tools & alerts,
  Safety & privacy. Sections are collapsible, with ▶ Test buttons for voices.
- **Welcome screen**: teal buttons, smaller type, tighter spacing (both buttons fit without scrolling).
- **Interpreter**: a three-step start card (with "Show to them"), readable "You speak / They speak" labels
  with coloured dots, and the status line only while it's running.
- Removed the unused WebRTC "Live" streaming code and library (replaced by Share view).
- **Offline models** section tidied: a summary card (languages offline, MB used, storage bar), the
  recommended NLLB pack first with a readable "Installed" chip, small packs folded under More packs,
  coverage and voices folded away. The translator uses whichever NLLB pack is installed.
- **Camera screen**: Scan / Photo / End are labelled tiles; a status row shows the AI and what it's doing,
  the camera in use and data saver, with one-tap **Stop looking**.
- **Phone tools & alerts**: a Permissions card where each permission shows "✓ Allowed" or an Allow button;
  no repeated headers; the privacy note folds behind "How your data is stored".
- **Accessibility**: switches, radio buttons and checkboxes are one control with their label for TalkBack;
  Forget buttons say whose face. Wallpaper (Material You) colours removed in favour of the accent picker.

### Fixed
- Release build: R8 memory in CI and a missing-class rule for the Anthropic SDK.
- Status bar icons were invisible in the light theme.
- Sideloading translation packs on Android 11+.

### Docs
- New README, `docs/FEATURE_RESEARCH.md`, free voice options in `docs/VOICES.md`, updated credits.
- `docs/UX_REVIEW.md`: UX/UI audit (Google ATF 97.4, axe 97.1, Lint 91, heuristics 68; average 88.4) with
  prioritised fixes, and an on-device accessibility audit test.

## 0.6.0

First Android release: Gemini Live / OpenAI / OpenClaw backends, offline NLLB translation for nine SA
languages, live interpreter, Look and do, memory, meeting notes, faces, SOS, notifications aloud, history.
