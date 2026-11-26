# Feature roadmap: ideas from VisionClaw and other glasses projects

Researched 26 Nov 2026. Most of these repos have **no license file**, so we take *ideas* and write our own code;
we don't copy theirs. (Exceptions: OpenVision is MIT; Tupo Vision says MIT in its README.)

Legend: **S** small (hours) · **M** medium (a day) · **L** large (several days) · needs = what it depends on

## Tier 1: high value, works on the phone alone (recommended next)

| # | Feature | Idea from | Size | Notes |
|---|---|---|---|---|
| 1 | **Glasses mic/speaker routing (Bluetooth HFP)** at session start; **phone mode plays on the loudspeaker**, not the earpiece | VisionClaw | S | Fixes real audio problems: today the chat backends may use the phone mic, and Gemini's voice can go to the earpiece in phone mode. |
| 2 | **Auto-reconnect** when the glasses feed drops mid-conversation, and a **"put your glasses on / unfold them"** placeholder instead of a black screen | VisionClaw | S–M | |
| 3 | **Long-term memory**: "remember that…", auto-picked facts (people, places, plans), newest fact wins, view/edit/delete in the app, shared by every AI backend | smart-glasses-ai-agent, CJ, Avenkin | M | Local only, injected into prompts. |
| 4 | **Look and do**: business card → contact, poster → calendar event, Wi-Fi card → join, receipt → note | CJ, Avenkin | M | Add a `contacts` tool; calendar and notes already exist. |
| 5 | **Live translation mode**: the other person's words in your ear, yours spoken from the phone | CJ, Avenkin, Visor (Display) | M | Gemini Live can do most of this with a mode + prompt. |
| 6 | **Assistive mode** for blind / low-vision users: read text word for word, name banknotes, describe surroundings, speech-first prompts, audio cues | VisionClaw, CJ, Avenkin | M | |
| 7 | **Live captions** toggle, **haptics** and short **earcons** (start / thinking / done sounds) | VisionClaw | S | |
| 8 | **Temple tap to pause/resume** the assistant | Tupo Vision | S–M | needs: check the DAT SDK exposes the tap event on Android. |
| 9 | **Slim release build**: R8 shrinking, arm64-only (today's debug APK is ~150 MB) | VisionClaw | S | |
| 11 | **Claude backend**: a sixth AI Backend choice with its own Anthropic API key field and model picker (e.g. Haiku for speed, Sonnet for smarts), using Anthropic's own Messages API rather than the OpenAI-compatibility layer. Turn-based like OpenAI/Grok, with photos on request, web search and the phone tools; also used for meeting summaries. | User request | S–M | Workaround until then: OpenAI option with Base URL `https://api.anthropic.com/v1` and an Anthropic key. |
| 10 | **Notifications read out on the glasses** ("Message from Thandi: …"), with an allow-list | Visor | M | needs: Notification access permission. |

## Tier 2: bigger, still no server

| Feature | Idea from | Size | Notes |
|---|---|---|---|
| **SOS**: "Ok Vision, help" → 5 s countdown → text a chosen contact your location | CJ | M | needs: SMS + location permissions; careful testing. |
| **Photo & video capture with a gallery**, instant replay of the last minutes | Visor | M | DAT supports photo capture; video = record the stream. |
| **Stream the glasses to OBS / a browser** on your Wi-Fi (`http://phone-ip:8080`) | GlassCast, meta-g-link-direct | M | |
| **Fact-check**: "check this" on a claim you hear or see → verdict with sources | Facto | M | Uses web search we already have. |
| **Cards on screen** while it talks (search results, notes, lists) | VisionClaw "generative UI" | M | |
| **Location nudges**: shopping list when you're near a shop | CJ | M | needs: background location. |
| **Home-screen widget / Quick Settings tile** to start the assistant | Visor | S–M | |
| **Glasses/phone camera toggle** with a swipe on the camera screen | VisionClaw | S | |
| **On-device AI** (Gemma via MediaPipe) for offline use | OpenVision, Nunchi | L | S21 can run small models slowly; phase 5. |

## Tier 3: needs a server or a paid service

| Feature | Idea from | Notes |
|---|---|---|
| Connected apps (Gmail, Slack, Notion) through MCP | VisionClaw gateway | needs: the gateway + OAuth apps. |
| Live web browsing with a live-view card | VisionClaw (Browser Use Cloud) | paid service. |
| Control your computer / TV / smart home | CJ, smart-glasses-ai-agent | needs: a Mac/home server; OpenClaw covers some of this already. |
| Send coding tasks to Claude Code | CJ, glasscode | needs: a computer running the agent. |

## Not recommended

- **Replacing the Meta AI app / speaking the glasses' private protocol** (Visor, meta-g-link-direct): powerful,
  but unofficial, can break with firmware updates and may break Meta's terms.
- **Phone agent that taps through other apps** (CJ's Uber/Swiggy flows): fragile, breaks when those apps change,
  and needs broad Accessibility access.
- **Medical features** (FirstSight's stroke / heart-rate detection): not safe to ship without clinical validation.

## Reminder: OpenVision features still to port

- [ ] **AI running on the phone itself**, with no internet needed (on-device models, e.g. Gemma via MediaPipe; slow but workable on the S21).
- [ ] **Natural Kokoro voices** instead of the phone's built-in text-to-speech (on-device neural voice).
- [ ] **Search your own imported documents** (manuals, recipes, guides): import files, then ask about them by voice.
- [ ] **A polished interface**: remove the leftover sample-app screens and buttons (see the UI reminder below and `LAYOUT_TODO.md`).

## Reminder: better UI (especially Settings)

- [ ] Redesign the app's UI as a whole: OpenVision branding, consistent spacing, colours and typography (see `LAYOUT_TODO.md` for specific issues found on the S21).
- [ ] **Settings first**: split the long single page into clear sub-screens (AI Backend, Voice & Wake Word, Phone Tools, Known Faces, Meetings & History, Privacy, About), with masked API keys, labelled rows instead of unlabelled icons, and helpful status (e.g. "Gemini key ✓ connected").
- [ ] **Languages page**: a more user-friendly page with a proper language picker from a **drop-down menu** (language names shown in full, e.g. "isiZulu", "Afrikaans", not codes).
- [ ] **Debug (bug) action button must be movable**: let the user drag it out of the way (and remember where it was left), so it stops covering text and controls.

## Reminder: state the licences (before publishing to GitHub)

- [ ] Add a `LICENSES.md` (or a licences section in the README/CREDITS) that states, for each part of the code:
  - **Meta's Camera Access sample** (base of the app, via VisionClaw): Meta Wearables Developer Terms + Acceptable Use Policy
  - **VisionClaw** (Android sample at `675a0bf`): its repo's licence/terms
  - **OpenVision** (ported features): MIT, keep `LICENSE-OpenVision`
  - **MediaPipe `mobilenet_v3_small.tflite`** model and **ML Kit / MediaPipe** libraries: their licences (Apache 2.0 / Google terms)
  - Projects used only for ideas (Visor, CJ, Tupo Vision, etc.): no code copied; credit only
  - **This project's own code**: choose a licence (or "all rights reserved")
- [ ] **Make the GitHub repo PRIVATE** when it's created (decided by the owner). Don't make it public unless the licences above allow it and the owner says so.

## Also noted from VisionClaw's history

- iOS moved to DAT SDK 0.9 because 0.4 "can't stream from 0.9 devices". Android (and this app) is still on
  0.4.0. If your glasses' firmware is new and streaming fails, upgrading the SDK is the fix to try first.
- They request higher resolution at ~5 fps from the glasses for sharper frames.
