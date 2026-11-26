# Changelog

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
- **Theme**: light, dark or follow phone, with a choice of 20 accent colours (OpenVision teal by default).
- Voices: the interpreter uses every installed text-to-speech engine.

### Changed
- **Settings** is a menu with four pages: AI & voice, Accessibility & display, Phone tools & alerts,
  Safety & privacy. Sections are collapsible, with ▶ Test buttons for voices.
- **Welcome screen**: teal buttons, smaller type, tighter spacing (both buttons fit without scrolling).
- **Interpreter**: a three-step start card (with "Show to them"), readable "You speak / They speak" labels
  with coloured dots, and the status line only while it's running.
- Removed the unused WebRTC "Live" streaming code and library (replaced by Share view).
- **Offline models** section tidied: one status line (languages offline, storage used), the recommended
  NLLB pack first, small packs folded under More packs, coverage and voices folded away. The translator
  uses whichever NLLB pack is installed.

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
