# Feature roadmap

Only what's still open. Finished features are in [`CHANGELOG.md`](CHANGELOG.md) (0.7.0 and 0.8.0); the to-do
list with checkboxes is [`TODO_NEXT.md`](TODO_NEXT.md). Most of the projects these ideas came from have no
licence file, so we take *ideas* and write our own code (OpenVision is MIT; Tupo Vision says MIT).

**Status:** 🧪 built, can only be tested with the glasses · ⏸ on hold (owner's decision) · 🌐 needs a server or
paid service · ⬜ not done yet (reason given) · ✋ not recommended

## Waiting for the glasses
| Feature | Status | Notes |
|---|---|---|
| Glasses mic/speaker routing (Bluetooth HFP) | 🧪 | `AudioRouting` picks the glasses' headset profile in glasses mode |
| Auto-reconnect and "put your glasses on" | 🧪 | Up to 3 retries with "Reconnecting…" |
| Temple tap to pause/resume | ⬜ | DAT SDK 0.4 for Android has no tap event; check with the glasses and SDK 0.9 |
| Instant replay (record the last minutes of video) | ⬜ | Needs recording the glasses stream |
| Sharper glasses frames (`VideoQuality.HIGH`, ~5 fps high resolution) | ⬜ | Check battery and Bluetooth bandwidth |
| DAT SDK 0.4 → 0.9 | ⬜ | First fix to try if streaming fails on new firmware ([`docs/GLASSES_SDK_0.9.md`](docs/GLASSES_SDK_0.9.md)) |

## Open, phone only
| Feature | Status | Notes |
|---|---|---|
| On-device AI (Gemma via MediaPipe) | ⬜ | Needs the owner to download a 0.5–1.5 GB model and accept Google's Gemma licence |
| Natural Kokoro voices | ⏸ | Until the owner picks a voice approach ([`docs/VOICES.md`](docs/VOICES.md)) |
| Starting a WhatsApp call by voice | ⬜ | WhatsApp has no public way; answering and hanging up already work |

## New ideas from the owner's other apps
Mock up first, then build after approval. Details in `TODO_NEXT.md` §5.

| Idea | From | Size | Why here |
|---|---|---|---|
| Scam check ("is this a scam?") on messages, emails and letters | Cyber Aware Chatbot | S–M | SARS, bank and courier phishing are common |
| Weather alerts (rain, heat) | Entice Feed | S | Open-Meteo is already used by the briefing |
| Smart suggestions from habits | Smart-X | M | Home suggests what you usually do now |
| "What OpenVision did" activity log | Cyber Aware Chatbot | S | Transparency for every tool the assistant ran |
| App lock, encrypted keys, delete/export all data | Collective, HustleHub+, Ascend | M | Security and POPIA |

## Needs a server or a paid service
- 🌐 Connected apps (Gmail, Slack, Notion) through MCP: needs the gateway and OAuth apps
- 🌐 Live web browsing with a live-view card: paid service
- 🌐 Control your computer / TV / smart home: needs a home server (OpenClaw covers some)
- 🌐 Send coding tasks to Claude Code: needs a computer running the agent

## Not recommended
- ✋ Replacing the Meta AI app / speaking the glasses' private protocol
- ✋ Phone agent that taps through other apps
- ✋ Medical features (stroke / heart-rate detection)
