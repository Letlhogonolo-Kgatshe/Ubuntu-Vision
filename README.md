# OpenVision for Android

An Android port of [OpenVision](https://github.com/rayl15/OpenVision) (MIT, iOS) for Meta Ray-Ban / Oakley Meta glasses.
It is built on the Android sample from [VisionClaw](https://github.com/Intent-Lab/VisionClaw) (commit `675a0bf`), which already
handled the glasses camera, mic and Gemini Live on Android.

## Phase 1 (this version)

- Glasses camera + mic via Meta's Wearables Device Access Toolkit (or your phone's camera in **Phone mode**)
- **Gemini Live**: real-time voice + vision (~1 frame per second from the camera)
- **AI backend** choice, like OpenVision:
  - *Gemini Live*: voice + vision only, no extra setup
  - *OpenClaw*: Gemini Live plus OpenClaw's tools (messages, web search, lists...), needs an OpenClaw gateway
- **Voice** choice (Gemini's built-in voices)
- **Voice orb** showing listening / working / speaking
- **Conversation history** saved on the phone (new conversation after 5 minutes of silence, last 100 kept)

## Phase 2

- **OpenAI** (API key; any OpenAI-compatible server via Base URL), **Grok** (xAI API key) and **Hermes**
  (your Hermes Agent API server) backends. These are turn-based: the phone's speech recognition hears you,
  the reply is spoken with the phone's text-to-speech. Tap the orb while it talks to interrupt.
- **Vision on demand**: when you ask about what you see ("what is this?", "read this"), the current camera
  frame is sent with your question.
- **Web search** tool for OpenAI and Grok: Tavily if you add a key, otherwise free DuckDuckGo.
- **Custom instructions** and **Test connection** in Settings.

Not ported: ChatGPT / SuperGrok subscription sign-in and Hermes username-and-password mode (they rely on
unofficial or other apps' sign-in flows), and OpenAI Realtime live video.

## Phase 3

- **Phone tools** the AI can call (Gemini Live, OpenClaw, OpenAI, Grok): `set_timer`, `start_pomodoro`,
  `create_reminder` (alert notification at the time; without a time it's saved as a note), `calendar`
  (today / next 7 days / add to your phone's calendar), `note` (save / search / list / delete, tagged with
  place and time) and `copy_to_clipboard`. Allow them once with **Settings > Allow phone tools**.
- **"Ok Vision" wake word** for OpenAI / Grok / Hermes: start a sentence with it; follow-ups within 20 s
  don't need it; "stop" or "goodbye" ends the follow-up window. The phrase is editable and can be turned off.
- Fixed: Android 11+ needs `<queries>` to find the speech recogniser and TTS engine.

Limits: Android has no public Reminders app API, so reminders are notifications; saying "Ok Vision stop"
while it's talking isn't supported (tap the orb instead), because the mic is paused while it speaks.

Planned later: face recognition, meeting notes, and on-device models.

## Setup

1. **GitHub token**: Meta's SDK downloads from GitHub Packages. Put a classic token with `read:packages` in
   `local.properties`:
   ```properties
   github_token=YOUR_TOKEN
   ```
2. **Java**: build with JDK 17 (Android Studio: Settings > Build Tools > Gradle > Gradle JDK = 17).
   The JDK 25 bundled with new Android Studio versions is too new for this Gradle/Kotlin.
3. **Gemini key**: get one at https://aistudio.google.com/apikey and paste it into the app's
   **Settings > Gemini API > API Key** (or into `Secrets.kt`, which git ignores).
4. **Glasses**: enable **Developer Mode** in the Meta AI app, then connect from this app.

Run on your phone with **Run** (Shift+F10).

## License

OpenVision is MIT licensed (see `LICENSE-OpenVision`). The glasses code comes from Meta's sample via VisionClaw and
is covered by Meta's Wearables Developer Terms.

## South African languages

- **Settings > Languages**: translate between all 11 written official languages. Offline with the NLLB-200
  pack (English, Afrikaans, isiZulu, isiXhosa, Sepedi, Sesotho, Setswana, siSwati, Xitsonga, any direction);
  small OPUS-MT packs (en<->af, en<->xh); Tshivenda and isiNdebele online (Gemini / OpenAI / Grok).
  SA Sign Language is listed as not supported yet (needs a camera model).
- **Live interpreter** (Languages > "Live interpreter", or "Ok Vision, help me talk to this person in
  isiZulu"): you speak, the other person hears/reads the translation; their reply comes back to you.
  Their side plays on the phone's loudspeaker; tap the full-screen icon to show them big text (readable
  from across a table). Tap **Me / Them** to switch who is speaking; type when speech isn't available.
- Voices: on a Galaxy S21 only English has a text-to-speech voice (Samsung and Google engines), so
  translations into SA languages are shown on screen. Speech recognition accepts isiZulu and the others
  through Google (online).

## Long-term memory

- "Remember that my sister is Thandi" / "What do you remember about my car?" / "Forget where I parked":
  a `memory` tool for Gemini Live, OpenClaw, OpenAI and Grok.
- After each conversation, your online AI picks out lasting facts (people, places, plans, preferences);
  a newer fact with the same key replaces the old one, and plans expire after their day. Turn this off
  in Settings > Memory to keep only what you ask it to remember.
- Relevant facts are added to every backend's instructions, so switching AI doesn't lose context.
- Settings > Memory: view by category, edit, delete, add, or forget everything. Stored only on the phone.

## Look and do

Point the camera at something and tap **Scan** (or say "save this card", "add this to my calendar",
"connect to this Wi-Fi", "keep this receipt"): a business card opens a filled-in new contact (tap Save), a
poster or invite becomes a calendar event, a Wi-Fi card opens Android's "save network?" dialog, and a
receipt or anything else is saved as a note. Uses your online AI's vision on the current camera frame.
