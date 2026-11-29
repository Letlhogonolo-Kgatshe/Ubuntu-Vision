# Ubuntu Vision privacy policy

> **Draft for the owner (28 Nov 2026).** Written from what version 0.10.0 of the app actually does. Before
> publishing: fill in every `[PLACEHOLDER]`, check each item marked **Owner to confirm**, and have it read by
> someone who knows POPIA if the app will be offered to the public. This draft does not claim the app is
> certified or audited against POPIA or any other law.

**Effective date:** [DATE]
**App:** Ubuntu Vision for Android (package `com.openvision.android`). The app may be renamed "Ubuntu Vision"; this
policy will then apply under the new name.

## 1. In short

- Ubuntu Vision has **no account and no server of its own**. We (the developer) do not receive your conversations,
  photos, location or anything else you do in the app.
- Most of what you save (conversations, notes, memories, meals, photos, documents, known faces, SOS recordings)
  stays **on your phone**, in the app's private storage.
- When you talk to the assistant, your words, and camera images when the camera is on, are sent **directly from
  your phone to the AI provider you choose** (Google Gemini, OpenAI, Anthropic Claude, or your own OpenClaw /
  OpenAI-compatible server), using **your own API key**. Those providers are outside South Africa.
- Some features send small pieces of information to other services (web search, weather, food barcodes). They
  are listed in section 5.
- You can delete your data in the app, all of it at once with **Delete all my data** (Settings → Safety & privacy),
  or by uninstalling the app (section 8).
- You can take a copy of your data with **Back up my data**: one file encrypted with a passphrase you choose, saved
  where you pick. We never receive it (section 8).

## 2. Who is responsible (the "responsible party")

Under the Protection of Personal Information Act, 2013 (POPIA), the responsible party is:

- **Name:** Letlhogonolo Kgatshe
- **Contact email:** tlhogikgatshe@gmail.com
- **Postal / physical address:** [ADDRESS] (**Owner to confirm** whether a business is registered; if so use its
  details)
- **Information Officer:** Letlhogonolo Kgatshe (by default the head of a private body is its Information Officer; register
  with the Information Regulator if required: **Owner to confirm**)

Because the app has no server, we act as the responsible party only for the design of the app and for any
information you choose to send us directly (for example, an email to the address above). For information you
send to an AI provider with your own API key, that provider processes it under its own terms and privacy policy,
which you accept when you create the key.

## 3. What information the app handles, and why

| Information | When | Why (purpose) | Where it is kept |
|---|---|---|---|
| **Your voice** (microphone audio) | While the assistant is listening, during "Ok Vision" wake-word listening, the interpreter, live translation and meeting notes | To understand what you say and answer you | Not saved as audio, except SOS recordings (below). Speech is turned into text by your phone's speech recogniser or sent as audio to Gemini Live when you use Gemini Live |
| **Camera images** (glasses or phone camera) | Only while a camera session is open, and never while "Stop looking" (privacy pause) is on | To answer questions about what you see, read text, count money, scan meals and barcodes | Frames are not saved. Photos are saved only when you ask (Photos gallery, meal photos) |
| **Conversation text** | When you talk to the assistant | To keep the conversation going and show your history | On the phone (last 100 conversations). Sent to your chosen AI provider while you use it |
| **Memories and notes** | When you say "remember…" or save a note; the assistant may also save lasting facts it learns from conversations | To remember things for you | On the phone. Relevant memories are sent to your AI provider as context |
| **Meeting notes** | When you say "start taking notes" | To write a summary with decisions and action items | Transcript and summary on the phone; the transcript is sent to your AI provider to summarise it |
| **Known faces** (biometric information) | Only when you ask the app to remember a person, and only with that person's agreement | To tell you who is in front of you | On the phone only, as numbers describing the face (no photo). **Never sent to any AI provider or server** |
| **Location** (precise and approximate) | When you use location reminders, location-tagged notes, the daily briefing weather, SOS or "share my trip" | Reminders on arrival, weather, telling your emergency contact where you are | On the phone. See section 5 for what is shared |
| **Emergency contact** (name and phone number) | When you set it in Settings | SOS and "share my trip" text messages | On the phone; the number is used only by your phone's SMS service |
| **SOS audio recordings** | For one minute after an SOS is sent | A record of what happened | On the phone (`sos/` in private storage). Not uploaded anywhere |
| **Text messages (SMS)** | Only for SOS and "share my trip" | To send your location to your emergency contact | Sent through your mobile network from your phone. Normal SMS charges apply |
| **Calendar** | When you ask about or add events | To read and add events | Stays in your phone's calendar. Events you ask about are sent to your AI provider to answer you |
| **Notifications** | Only for apps you choose, if you turn on "Read notifications aloud" and allow Notification access | To read them aloud, and to answer or hang up calls | Read aloud on the phone only. Not saved and not sent to an AI provider |
| **Meals** | When you log food | Calorie and food diary | On the phone. Meal photos and descriptions are sent to your AI provider to estimate calories |
| **Your documents** | When you import a PDF or text file | So you can search and ask about them | On the phone. Matching passages are sent to your AI provider when you ask about them |
| **API keys** | When you enter them in Settings | To connect to the AI provider you chose | On the phone, encrypted with a key held in the Android Keystore. Each key is sent only to its own provider |
| **"What Ubuntu Vision did" log** | Every time the assistant runs a tool (sets a timer, saves a note, checks a message, shares a trip …) | So you can see what the assistant did for you, when, which AI asked for it and how it went (done, stopped for your spoken yes, blocked as a repeat, failed) | On the phone only (`files/activity_log.json`), the last 500 actions or 30 days. It holds the tool name, time, AI and outcome; what you said, messages, phone numbers and keys are never kept, only their length. Never sent anywhere. Clear it in Settings → What Ubuntu Vision did |
| **Settings** | Always | To run the app the way you chose | On the phone |

The app does **not** use advertising, does not sell or rent information, does not build profiles of you for
marketing, and does not include analytics or crash-reporting services of its own. (**Owner to confirm**: see the
note on third-party libraries in section 5.)

## 4. Special personal information

POPIA treats some information as **special personal information**, including **biometric information** and
information about health. In Ubuntu Vision:

- **Faces**: the app only remembers a person when you ask it to, and the assistant is told to do so only after
  you say that the person agreed. Getting that person's consent is your responsibility. The face description stays on your phone. You can forget a person at any time
  (Settings → Known faces, or "forget Sara").
- **Health**: meal and calorie logs, and anything you tell the assistant about your health, are stored on the
  phone. Text you speak to the assistant is sent to your AI provider.
- **Assistive mode** is designed for blind and low-vision users. Using it may reveal information about your
  eyesight to your AI provider through your requests.

You decide whether to use these features. They are all optional.

## 5. Who receives information, and cross-border transfers (POPIA section 72)

Ubuntu Vision sends information directly from your phone. We do not see it. All connections use encrypted HTTPS,
except a local OpenClaw server on your own Wi-Fi network, which may use plain HTTP if you set it up that way.

| Recipient | What is sent | When | Where it is processed |
|---|---|---|---|
| **Google (Gemini API)** | Your speech (audio) or text, camera images, conversation context, memories, tool results | When Gemini or OpenClaw is your AI backend; also for one-off tasks such as voice previews and some translations | Outside South Africa (Google's servers, mainly the USA) |
| **OpenAI**, or another OpenAI-compatible server you enter | Text, camera images, conversation context, memories, tool results | When OpenAI is your AI backend | Outside South Africa (USA), or wherever your chosen server is |
| **Anthropic (Claude)** | Text, camera images, conversation context, memories, tool results; Claude may also run web searches for you | When Claude is your AI backend | Outside South Africa (USA) |
| **Your OpenClaw gateway** | Requests to act in your other apps | Only if you set up OpenClaw | Your own computer or server |
| **DuckDuckGo** or **Tavily** (if you add a Tavily key) | The search words the assistant chose | Web search, fact-check, market news in the daily briefing | Outside South Africa |
| **Google Search (through Gemini)** | Search words Gemini makes from your question (only when Web search is on and Gemini decides to search) | Answers about current things: news, prices, opening hours | Google's servers, under the Gemini API terms |
| **Yahoo Finance** | Nothing about you (a request for public market prices) | Market figures in the daily summary, when Markets is on or you ask about the markets | Outside South Africa (United States) |
| **Open-Meteo** | Your location rounded to about 1 km (two decimal places) | Weather in the daily briefing, and the morning weather warning (about 06:30, also when the app is closed) | Outside South Africa (Europe) |
| **Open Food Facts** | The barcode number of a product you scan | Meal barcode scan | Outside South Africa (France) |
| **Your phone's map service** (Android Geocoder, usually Google) | A place name you said, such as "Checkers" | Location reminders by place name | Usually outside South Africa |
| **GitHub / Hugging Face** | A normal download request (your IP address) | Only when you download optional packs (natural voices, offline translator) | Outside South Africa |
| **Your emergency contact** | A text message with your location | SOS (after a 5-second countdown you can cancel) and "share my trip" | Your mobile network |
| **Devices on your Wi-Fi** | Live camera view | Only if you turn on "Share view" (off by default) and open the secret link | Your local network |
| **Google Play services** (ML Kit) | **Owner to confirm**: text recognition, face detection and barcode scanning run on the phone, but Google's ML Kit may send anonymous usage and performance information to Google | When those features are used | Google |
| **Meta** (Wearables Device Access Toolkit) | **Owner to confirm**: what, if anything, Meta's glasses SDK and the Meta AI app send to Meta when glasses are connected | When you use Meta glasses | Meta |

**Cross-border transfer.** POPIA section 72 allows personal information to be sent outside South Africa only in
certain cases, including when the recipient is bound by law, binding rules or an agreement giving protection
substantially similar to POPIA, or when **you consent**, or when the transfer is needed for a service you asked
for. The AI providers above are outside South Africa. By choosing an AI backend, entering your own API key and
using the assistant, you ask for and agree to this transfer. Each provider's own terms and privacy policy apply
([Google Gemini API terms](https://ai.google.dev/gemini-api/terms), [OpenAI](https://openai.com/policies/),
[Anthropic](https://www.anthropic.com/legal)). **Owner to confirm** these links and check each provider's current
data-use terms (for example, whether free-tier Gemini API use may be used to improve Google's products).

You can avoid cross-border transfers for many features by using the offline features: offline translation
(NLLB-200 / OPUS-MT), on-phone text reading, face recognition, timers, notes and the phone's own voice.

## 6. Permissions the app asks for

| Permission | Used for | Optional? |
|---|---|---|
| Microphone | Talking to the assistant, wake word, interpreter, meeting notes, SOS recording | Needed for voice use |
| Camera | Seeing for the assistant on the phone | Optional (glasses can be used instead) |
| Bluetooth | Connecting to the glasses and their audio | Only for glasses |
| Location (precise, approximate, and all the time) | Location reminders on arrival (including when the app is closed), notes, weather, SOS, share my trip | Optional |
| SMS (send) | SOS and share my trip | Optional |
| Calendar | Reading and adding events | Optional |
| Notifications | Timer and reminder alerts | Optional |
| Notification access (special access) | Reading notifications aloud; answering and hanging up calls | Optional |
| Alarms and reminders | Timers and reminders on time | Optional |
| Internet | AI providers and the services in section 5 | Needed for online features |

## 7. How long information is kept

| Information | How long |
|---|---|
| Conversations | The last 100; older ones are removed automatically. You can delete one or all |
| Memories, notes, meetings, meals, photos, documents, known faces, location reminders | Until you delete them or uninstall the app |
| "What Ubuntu Vision did" log | The last 500 actions, and nothing older than 30 days; older entries are removed automatically. You can clear it at any time |
| SOS recordings | Until you use "Delete all my data" or uninstall the app (**Owner to confirm**: they are not yet deleted automatically, and there is no button for deleting them one by one) |
| Camera frames | Not stored (kept in memory only for a few moments; "where are my keys" looks back over recent views held in memory) |
| API keys and settings | Until you change them, use "Delete all my data" or uninstall the app |
| Your weather area (location rounded to about 1 km) | Saved the first time you ask for the daily briefing, so the morning weather warning can check the forecast with the app closed. Until "Delete all my data" or uninstall; turn the warning off in Settings → Phone tools & alerts |
| Information held by AI providers | Under each provider's own retention policy |

**Delete all my data** (Settings → Safety & privacy) and uninstalling the app both delete everything it stored on the
phone. Android backups of the app's data are turned off
(`allowBackup="false"`), so app data is not copied to your Google backup. A backup file you make yourself with
**Back up my data** is yours: it stays wherever you saved it until you delete it, and nothing in the app deletes it.

## 8. Your rights under POPIA

You have the right to:

- **Access**: see what the app holds about you. It is all on your phone, in the app's screens (History, What Ubuntu Vision did, Memory,
  Meetings, Meals, Photos, Your documents, Known faces, Settings).
- **Correction**: edit or replace it (for example edit a meal, change the emergency contact, ask the assistant to
  forget a memory).
- **Deletion**: delete conversations (one or all), memories (one or all), notes, meetings, meals, photos,
  documents and known faces in the app one by one; or delete everything at once with **Delete all my data**
  (Settings → Safety & privacy), or by uninstalling. Delete all my data removes conversations, the "What Ubuntu Vision did" log, memories, known
  faces, notes, meetings, meals, photos, documents, SOS recordings, timers and reminders (their alarms are
  cancelled), location reminders, daily summary choices, the emergency contact, trip sharing, API keys and
  OpenClaw tokens (and the phone's encryption key that protected them) and all settings. It asks for your
  fingerprint, face or phone PIN first, can't be undone, and the app then starts again as if new. You can keep
  the downloaded language, voice and offline-brain packs (they hold none of your information) or remove them too.
  It does not remove events the app added to your phone's own calendar, texts already sent, or information held
  by AI providers (see below).
- **A copy of your information (data portability)**: **Back up my data** (Settings → Safety & privacy) saves
  conversations, memories, known faces, notes, meetings, meals, photos, documents, SOS recordings, timers and
  reminders, location reminders, daily summary choices, the emergency contact and settings in one file. Your API
  keys are left out unless you switch on "Include my API keys". Downloaded packs are never included. The file is
  encrypted on the phone (AES-256-GCM, with a key made from a passphrase you choose using PBKDF2) before it is
  written, and you choose where it goes with Android's file picker (for example Downloads, Google Drive or a USB
  stick). The app sends it nowhere itself; if you save it to a cloud drive, that service stores it under its own
  terms, but it cannot read it without your passphrase. We cannot recover a forgotten passphrase. **Restore from a
  backup** brings the file back on this phone or a new one, after your fingerprint, face or phone PIN: it replaces
  the data the app holds with the backup's (it asks first) and keeps the downloaded packs. The app asks for your
  fingerprint, face or phone PIN before making a backup too.
- **Objection**: refuse or withdraw permissions at any time in Android Settings, turn off features, or stop
  using the app.
- **Withdraw consent**: for example, remove a known face, turn off location reminders or remove your API key.
- **Information held by AI providers**: ask the provider directly, using the contact details in their privacy
  policy, because we cannot access it.
- **Complain to the Information Regulator** (South Africa):
  - Website: <https://inforegulator.org.za>
  - Complaints: complaints.IR@justice.gov.za
  - General enquiries: enquiries@inforegulator.org.za
  - (**Owner to confirm** these contact details on the Regulator's website before publishing.)

To ask us anything about your information, email tlhogikgatshe@gmail.com. We will reply within a reasonable time and in
any case within the period POPIA and PAIA allow.

## 9. Security

- API keys are encrypted on the phone with AES-GCM using a key kept in the **Android Keystore**.
- Optional **app lock** with your fingerprint, face or phone PIN, on launch and after a minute away. The app never
  receives your fingerprint or face; Android only tells it whether the check passed.
- App data is in Android's private app storage, which other apps cannot read.
- Network traffic is HTTPS only; plain HTTP is allowed only for a local OpenClaw server on your own network.
- App logs leave out keys, tokens, phone numbers and message text.
- **Privacy pause** ("stop looking") cuts the camera off completely until you resume.
- Faces are blurred when you share a photo from the app.

No system is perfectly secure. Anyone who can unlock your phone (and the app, if app lock is off) can see what
the app stores. Keep your phone locked. If we learn of a security problem that affects your information, we will
fix it and, where POPIA section 22 requires, tell you and the Information Regulator.

## 10. Children

Ubuntu Vision is not made for children and is meant for adults (18+). The AI providers it connects to have their own
age limits. We do not knowingly process information about children. If you believe a child's information is in
the app, it is on that phone and can be deleted there; contact us if you need help. (**Owner to confirm** the age
rating and audience chosen in the Play Console.)

## 11. Changes to this policy

We will update this policy when the app changes how it handles information, and change the effective date at the
top. Important changes will be shown in the app or the store listing.

## 12. Contact

Letlhogonolo Kgatshe · tlhogikgatshe@gmail.com · [ADDRESS]
