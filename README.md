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

Planned later: OpenAI / Grok / Hermes backends, "Ok Vision" wake word, native tools (timers, reminders,
calendar, notes), face recognition, meeting notes, and on-device models.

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
