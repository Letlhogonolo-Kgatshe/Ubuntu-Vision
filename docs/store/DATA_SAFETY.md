# Google Play Data safety answers

> **Draft for the owner (28 Nov 2026)**, based on the code of version 0.10.0. Play Console → App content → Data
> safety. Google's rules: "collected" means **sent off the phone by the app, including by libraries inside it**;
> data that only stays on the phone is not collected. "Shared" means sent to a third party. Answers must match
> the privacy policy ([`PRIVACY_POLICY.md`](PRIVACY_POLICY.md)). Where a choice is a judgement call, the safer
> (more disclosing) answer is recommended; Google penalises under-declaring, not over-declaring.

## Why so much is "collected" when the developer receives nothing

Ubuntu Vision has no server. But the app itself sends your speech, text and camera images to Gemini, OpenAI or
Anthropic, your location (rounded) to Open-Meteo, search words to DuckDuckGo/Tavily, and barcodes to Open Food
Facts. Google counts all of that as data the app collects. Data that never leaves the phone (known faces, SOS
recordings, notes, meals, documents, calendar, notifications) is **not** declared.

## Section 1: Data collection and security

| Question | Answer | Reasoning |
|---|---|---|
| Does your app collect or share any of the required user data types? | **Yes** | Audio, images, messages/text and location leave the phone (see section 2) |
| Is all of the user data collected by your app encrypted in transit? | **Yes, with one note** | Every internet connection is HTTPS (network security config blocks cleartext). The exceptions are on the user's own network: a local OpenClaw server (`.local`, `.lan`, `.home.arpa`, localhost) and the opt-in "Share view" MJPEG stream on the Wi-Fi. Neither goes over the internet. SMS for SOS is not internet traffic. **Owner to confirm** you are comfortable answering Yes; if unsure, answer Yes and explain in the privacy policy (done, section 5) |
| Do you provide a way for users to request that their data is deleted? | **Yes** | Delete inside the app one by one (history, the "What Ubuntu Vision did" log, memories, notes, meetings, meals, photos, documents, faces), or everything at once with **Delete all my data** (Settings → Safety & privacy: deletes all app data on the phone and the Keystore key, after the phone's fingerprint / face / PIN check; downloaded packs optional), or by uninstalling. There is no account, so no web deletion form is needed. Data held by AI providers must be deleted with the provider; say so in the policy (done) |
| Data portability (not a Play question; for the policy) | Backup file the user keeps | **Back up my data** (Settings → Safety & privacy) writes one file encrypted on the phone (PBKDF2 + AES-256-GCM, passphrase chosen by the user, API keys only if opted in), saved where the user picks with Android's file picker; **Restore from a backup** reads it back. Both ask for the phone's fingerprint / face / PIN. The app makes no network call for this, so it is not "collected" or "shared": the developer never receives the file. If the user saves it to a cloud drive, that is the user's own transfer |
| Account creation | **No accounts** (users don't sign in to the app) | The app has no login; API keys are not an account with the developer |
| Independent security review | **No** | Not done (MASA). Don't tick it |
| Committed to Play Families Policy | **No** | Not a children's app |

## Section 2: Data types

For each type: collected? shared? processed ephemerally? required or optional? purposes.

Purposes Google offers: App functionality · Analytics · Developer communications · Advertising or marketing ·
Fraud prevention, security and compliance · Personalization · Account management. **Only "App functionality"
applies** to everything below (plus "Personalization" where noted). Never tick Analytics or Advertising unless a
library is found that does it.

### Location
| Type | Collected | Shared | Ephemeral | Required? | Purpose | Reasoning |
|---|---|---|---|---|---|---|
| Approximate location | **Yes** | **Yes** | Yes | Optional | App functionality | Daily briefing sends latitude/longitude rounded to 2 decimals (~1 km) to Open-Meteo for the weather; the same rounded area is saved on the phone and sent again each morning (about 06:30, app closed) for the weather warning. Open-Meteo is a third party, so shared |
| Precise location | **Yes** | **Yes** | No | Optional | App functionality | SOS and "share my trip" text a Google Maps link with 5-decimal coordinates to the emergency contact by SMS. Google's guidance treats data sent at the user's specific request to someone they choose as possibly exempt from "sharing"; declaring it is the safer answer. Also: place names for location reminders go to the Android Geocoder. Location reminders themselves stay on the phone |

### Personal info
| Type | Collected | Reasoning |
|---|---|---|
| Name, email, address, phone number, IDs | **No** | The emergency contact's number stays on the phone and is only used by the SMS service. Text the user speaks may contain such details, but that is covered under "Messages → Other in-app messages" |
| Race/ethnicity, political, religious, sexual orientation | **No** | Not requested. (Free text to the AI may mention anything; that's covered under messages) |

### Financial info, Health and fitness, Contacts, Calendar, Web browsing, App activity, Device IDs
| Type | Collected | Reasoning |
|---|---|---|
| Financial info | **No** | Count money and grocery totals read banknotes / price labels from camera images (declared under Photos); no payment or account data |
| Health info / Fitness info | **Owner to decide; recommended Yes for "Health info", optional, App functionality, shared** | Meal descriptions and meal photos go to the AI provider to estimate calories, and meal logs could be read as health data. The data itself stays on the phone; only the request text/photo leaves it. Declaring is the safer answer |
| Contacts | **No** | "Save this card" opens Android's own Add contact screen; the app has no contacts permission and sends no contacts |
| Calendar events | **Yes, shared, optional, App functionality** | When the user asks "what's on my calendar", event titles and times are read and sent to the AI provider in the tool result |
| Web browsing history | **No** | |
| App interactions, in-app search history | **Yes for "In-app search history"**, shared, optional, App functionality | Web search and fact-check send search words to DuckDuckGo or Tavily; markets in the daily briefing are a web search. The "What Ubuntu Vision did" activity log (which tools ran, when, outcome) stays on the phone and is never sent, so it is not "collected" |
| Crash logs, diagnostics | **No** (**Owner to confirm**, see "Libraries" below) | The app has no crash reporting or analytics of its own |
| Device or other IDs | **No** | Not read or sent |

### Messages
| Type | Collected | Shared | Ephemeral | Required? | Purpose | Reasoning |
|---|---|---|---|---|---|---|
| Emails | No | | | | | |
| SMS or MMS | **No** | | | | | The app sends SMS (SOS, share trip) but does not read or upload messages. Notification text is read aloud on the phone only |
| Other in-app messages | **Yes** | **Yes** | No | Required for the assistant | App functionality, Personalization | Everything typed or spoken to the assistant, memories added as context, document passages, and meeting transcripts for summaries go to the chosen AI provider. Providers keep data under their own policies, so not ephemeral. "Personalization" because memories and custom instructions tailor answers |

### Photos and videos
| Type | Collected | Shared | Ephemeral | Required? | Purpose | Reasoning |
|---|---|---|---|---|---|---|
| Photos | **Yes** | **Yes** | No | Optional | App functionality | Camera frames and stills go to the AI provider to describe the scene, read pages, count money, scan meals. Optional: the assistant works voice-only and "Video to AI" can be switched off |
| Videos | **Yes** | **Yes** | No | Optional | App functionality | Gemini Live receives a continuous stream of frames (about 1 per second, or 1 every 3 s with data saver) while the camera is on |

### Audio files
| Type | Collected | Shared | Ephemeral | Required? | Purpose | Reasoning |
|---|---|---|---|---|---|---|
| Voice or sound recordings | **Yes** | **Yes** | No | Required for Gemini Live voice | App functionality | Gemini Live streams the microphone to Google. The OpenAI / Claude backends send text only (the phone's speech recogniser makes the text; **Owner to confirm** whether the phone's recogniser is Google's online service, which is Google's own processing, not the app's). SOS recordings stay on the phone and are not declared |
| Music, other audio | No | | | | | |

### Files and docs
| Type | Collected | Reasoning |
|---|---|---|
| Files and docs | **Yes, shared, optional, App functionality** | Imported documents stay on the phone, but passages matching a question go to the AI provider, and "explain this letter" sends the page image/text |

### Biometric (if offered by the form)
Face data (known faces) **stays on the phone** and is matched on the phone (MediaPipe / ML Kit). Not collected.
Don't declare it, but keep the privacy policy's section on faces.

## Section 3: Libraries to check before submitting (**Owner to confirm**)

Play requires declaring data collected by libraries too. Check these in their own Data safety guidance:

- **Google ML Kit via Play services** (text recognition, face detection, barcodes): Google's "Data disclosure"
  page for ML Kit says the APIs may send device info and usage/performance metrics to Google. If so, declare
  "App info and performance → Diagnostics" (collected, not shared because Google acts as a service provider,
  App functionality / Analytics as Google lists it). Read
  <https://developers.google.com/ml-kit/android-data-disclosure> and copy its answers.
- **Meta Wearables Device Access Toolkit** (`mwdat`): check Meta's developer docs for what the SDK sends to Meta.
  Note: the manifest still has `APPLICATION_ID = 0` (developer mode); a Play release needs an app registered in
  Meta's Wearables Developer Center and Meta's terms may restrict public distribution.
- **Anthropic Java SDK, OkHttp, sherpa-onnx, ONNX Runtime, MediaPipe, LiteRT**: no telemetry expected; confirm.
- Run a release build through Play Console's pre-launch report, which also lists detected SDKs.

## Section 4: Text for the "Data safety" summary

Google builds the summary from the answers, but this line is useful for the listing and policy:

> Ubuntu Vision has no account and no server. Your conversations, photos and notes stay on your phone. When you use the
> assistant, what you say and what the camera sees go directly to the AI service you choose (Gemini, OpenAI or
> Claude) with your own key.
