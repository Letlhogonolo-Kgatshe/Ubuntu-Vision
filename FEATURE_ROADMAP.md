# Feature roadmap (updated 28 Nov 2026)

Only what's still open. Finished features are in [`CHANGELOG.md`](CHANGELOG.md) (latest release 0.12.0, plus
"Unreleased"); the to-do list with checkboxes is [`TODO_NEXT.md`](TODO_NEXT.md). Most of the projects these ideas came
from have no licence file, so we take *ideas* and write our own code (OpenVision is MIT; Tupo Vision says MIT).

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
| Battery % for the glasses and case | ⬜ | DAT SDK 0.4 doesn't report it |
| DAT SDK 0.4 → 0.9 | ⬜ | First fix to try if streaming fails on new firmware ([`docs/GLASSES_SDK_0.9.md`](docs/GLASSES_SDK_0.9.md)) |
| "Call my helper" | ⏸ | On hold until the glasses arrive |

## Open, phone only
| Feature | Status | Notes |
|---|---|---|
| Offline brain follow-ups (tools offline, offline "what am I looking at", offline Wikipedia) | ⬜ | The offline brain itself shipped in 0.11.0; follow-ups in TODO_NEXT §5 |
| One translation model for all ten languages (NLLB-200 SA edition + Tshivenda) | ⬜ | Owner's plan, TODO_NEXT §8 |
| Starting a WhatsApp call by voice | ⬜ | WhatsApp has no public way; answering and hanging up already work |

## New ideas
Mock up first, then build after approval. (Built 28 Nov: Device health tile, Grocery trolley screen, Meals week chart,
welcome tour, web search in Gemini Live; see CHANGELOG.) Design directions A, B and C are on the app tour canvas; A is
the one on hold.

| Idea | From | Size | Why here |
|---|---|---|---|
| Smart suggestions from habits | Smart-X | M | Home suggests what you usually do now (Home mockup option C) |

## Needs a server or a paid service
- 🌐 Connected apps (Gmail, Slack, Notion) through MCP: needs the gateway and OAuth apps
- 🌐 Live web browsing with a live-view card: paid service
- 🌐 Control your computer / TV / smart home: needs a home server (OpenClaw covers some)
- 🌐 Send coding tasks to Claude Code: needs a computer running the agent

## Not recommended
- ✋ Replacing the Meta AI app / speaking the glasses' private protocol
- ✋ Phone agent that taps through other apps
- ✋ Medical features (stroke / heart-rate detection)
