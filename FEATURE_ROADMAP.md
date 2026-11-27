# Feature roadmap: ideas from VisionClaw and other glasses projects

Researched 26 Nov 2026, worked through 27 Nov 2026. Most of these repos have **no license file**, so we take
*ideas* and write our own code; we don't copy theirs. (Exceptions: OpenVision is MIT; Tupo Vision says MIT.)

**Status:** ✅ done · 🧪 built, can only be tested with the glasses · ⏸ on hold (owner's decision) ·
🌐 needs a server or paid service · ✋ not recommended · ⬜ not done (reason given)

## Tier 1: high value, works on the phone alone

| # | Feature | Status | Notes |
|---|---|---|---|
| 1 | Glasses mic/speaker routing (Bluetooth HFP); phone mode on the loudspeaker | ✅ phone / 🧪 glasses | `AudioRouting`: loudspeaker in phone mode unless headphones are in; glasses' headset profile in glasses mode |
| 2 | Auto-reconnect when the glasses feed drops; "put your glasses on" placeholder | 🧪 | Up to 3 retries with "Reconnecting…"; clear message instead of a black screen |
| 3 | Long-term memory | ✅ | Memories screen, auto-learn, every backend |
| 4 | Look and do | ✅ | Contact, event, Wi-Fi, note |
| 5 | Live translation mode | ✅ | Interpreter Take turns / Listen |
| 6 | Assistive mode | ✅ | Plus `count_money` for Rand |
| 7 | Captions, haptics, earcons | ✅ | |
| 8 | Temple tap to pause/resume | ⬜ 🧪 | The DAT SDK 0.4 for Android exposes no tap event; revisit with the glasses and a newer SDK |
| 9 | Slim release build | ✅ | R8, arm64 |
| 10 | Notifications read out, with an allow-list | ✅ | |
| 11 | Claude backend | ✅ | Anthropic Java SDK |

## Tier 2: bigger, still no server

| Feature | Status | Notes |
|---|---|---|
| SOS with countdown and location SMS | ✅ | Now also records a minute of audio on the phone; panic phrases in SA languages |
| Photo & video capture with a gallery, instant replay | ✅ photos / ⬜ video | Photos gallery under More. Video replay needs recording the glasses stream: do with the glasses |
| Stream to OBS / a browser | ✅ | Share view |
| Fact-check | ✅ | |
| Cards on screen while it talks | ✅ | `ToolCards` on the camera screen |
| Location nudges | ✅ | |
| Quick Settings tile / shortcut | ✅ | |
| Glasses / phone camera toggle with a swipe | ✅ | Swipe sideways on the camera screen |
| On-device AI (Gemma via MediaPipe) | ⬜ | Needs a 0.5–1.5 GB model the owner downloads after accepting Google's Gemma licence; ready to build once it's on the phone |

## Tier 3: needs a server or a paid service

| Feature | Status |
|---|---|
| Connected apps (Gmail, Slack, Notion) through MCP | 🌐 needs the gateway and OAuth apps |
| Live web browsing with a live-view card | 🌐 paid service |
| Control your computer / TV / smart home | 🌐 needs a home server (OpenClaw covers some) |
| Send coding tasks to Claude Code | 🌐 needs a computer running the agent |

## Not recommended

- ✋ Replacing the Meta AI app / speaking the glasses' private protocol
- ✋ Phone agent that taps through other apps
- ✋ Medical features (stroke / heart-rate detection)

## South Africa-first features

- [x] **Speak any official language, in any mix**: every backend understands code-switching and answers in the
      language used most. *(The UCT model idea for weak languages isn't needed while Gemini/Claude handle it.)*
- [x] **Data-saver mode**
- [x] **Safety mode / SOS**: panic phrases in SA languages, SMS with location, a minute of audio recorded;
      **share my trip** (`share_trip`) with 10-minute check-ins and a text if you don't answer
- [x] **Rand banknote and coin recognition** (`count_money`)
- [x] **Help with paperwork** (`explain_document`): bills, SARS letters, school forms, leases, in your language
- [x] **Visible consent and privacy**: recording state on the camera screen, a note when a face is saved,
      faces pixelated in shared photos (on by default)
- [x] **Grocery running total** (`grocery_total`): price labels, remove by voice, budget warnings

## Everyday features

- [x] **Conversation focus and hearing boost** (`hearing_boost`, into headphones or glasses only)
- [x] **Hands-free calls**: answer, decline, hang up WhatsApp and phone calls by voice (`call_control`).
      ⬜ *Starting* a WhatsApp video call by voice: WhatsApp has no public way to do it
- [x] **Where did I leave my keys?** (`find_object`, opt-in, pictures kept in memory only)
- [x] **Daily briefing**: weather, calendar, reminders, calories, JSE / S&P 500 / rand (`daily_briefing`)

## OpenVision features to port

- [ ] ⬜ **AI on the phone itself** (see On-device AI above)
- [ ] ⏸ **Natural Kokoro voices**: on hold until the owner picks a voice approach (see `docs/VOICES.md`)
- [x] **Search your own documents**: import PDFs or text, ask by voice (`search_documents`)
- [x] **A polished interface**: new Home, tabs, Plan, Meals, Timer (see `docs/mockups/`)

## Better UI

- [x] Redesign the whole UI (mockups in `docs/mockups/`)
- [x] Settings split into clear pages, masked keys, labelled rows, key status
- [x] Languages page with a proper picker (rounded pills)
- [x] Debug button can be dragged out of the way and stays put

## Licences

- [x] `LICENSES.md` states the licence of every part
- [x] GitHub repositories are private

## New ideas from the owner's other apps (added 27 Nov 2026)

Details and checkboxes are in [`TODO_NEXT.md`](TODO_NEXT.md) §5. Mock up first, then build after approval.

| Idea | From | Size | Why here |
|---|---|---|---|
| Scam check ("is this a scam?") on messages, emails and letters | Cyber Aware Chatbot | S–M | SARS, bank and courier phishing are common; the camera and notifications already reach the text |
| Medication helper: read the box, dose reminders, clash warnings | Salimboji | M | Builds on read_page, reminders and memory |
| Money help: terms in your language, rand rate, budget/debt calculators | SAFE | S | Voice version of SAFE's tools; information, not advice |
| Weather alerts (rain, heat) | Entice Feed | S | Open-Meteo is already used by the briefing |
| Smart suggestions from habits | Smart-X | M | Home suggests what you usually do now |
| "What OpenVision did" activity log | Cyber Aware Chatbot | S | Transparency for every tool the assistant ran |
| App UI in Afrikaans, Setswana, then more | Collective | M | The assistant speaks SA languages; the screens should too |
| App lock, encrypted keys, delete/export all data | Collective, HustleHub+, Ascend | M | Security and POPIA |
| Streaks, badges, weekly charts | Penny Wise, Collective | S–M | For Meals and the grocery budget |

## Also noted from VisionClaw's history

- iOS moved to DAT SDK 0.9 because 0.4 "can't stream from 0.9 devices". Android is still on 0.4.0. If streaming
  fails on new glasses firmware, upgrading the SDK is the first fix to try (🧪 when the glasses arrive).
- They request higher resolution at ~5 fps from the glasses for sharper frames (TODO_NEXT: glasses camera quality).
