# Credits

**OpenVision for Android** is built and maintained by **Letlhogonolo Kgatshe**, with code written together with
**Claude** (Anthropic's AI assistant; credited as `Co-Authored-By: Claude` on each commit).

It stands on the work of these projects and their contributors:

## OpenVision (iOS): features and design ported to Android
<https://github.com/rayl15/OpenVision> · MIT License (see `LICENSE-OpenVision`)

- **rayl15**: author
- **raphaelbarreiros**: contributor

Ported ideas and logic: AI backend choice, cloud chat + web search, phone tools, wake word, meeting notes
(prompts and summary format), face recognition approach, conversation history.

## VisionClaw: the Android base of this app
<https://github.com/Intent-Lab/VisionClaw> (Android sample at commit `675a0bf`)

- **Xiaoan (Sean) Liu** (sseanliu): author
- **yyyug**: contributor

Used: glasses connection and streaming, phone camera mode, Gemini Live client, audio capture/playback,
OpenClaw bridge, settings screen. Later VisionClaw work informed `FEATURE_ROADMAP.md`.

## Meta Wearables Device Access Toolkit and the Camera Access sample
<https://github.com/meta/meta-wearables-dat-android> · Meta Wearables Developer Terms

- **Meta Platforms, Inc.**: SDK and the original Camera Access sample app that VisionClaw builds on

## Models and libraries

- **MobileNetV3 image embedder** (`app/src/main/assets/mobilenet_v3_small.tflite`) from Google MediaPipe
- **ML Kit Face Detection** and **MediaPipe Tasks** (Google)
- OkHttp, Gson, Jetpack Compose, CameraX

## Ideas (no code used)

Feature ideas came from other open-source glasses projects listed in `FEATURE_ROADMAP.md` (Visor, Avenkin /
OpenGlasses, Tupo Vision, GemGlasses, CJ, Facto, GlassCast and others). Most have no license file, so no code
was copied from them.
