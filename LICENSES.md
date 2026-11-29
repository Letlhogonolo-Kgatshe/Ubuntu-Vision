# Licences

What each part of Ubuntu Vision for Android is licensed under. People and projects are credited in
[`CREDITS.md`](CREDITS.md).

| Part | Where it's used | Licence / terms |
|---|---|---|
| **This project's own code** (everything not listed below) | the app, `sa-translate` | **All rights reserved** by Letlhogonolo Kgatshe until the owner picks an open-source licence |
| Meta **Camera Access** sample (base of the app, via VisionClaw) | glasses connection, streaming, sample screens | [Meta Wearables Developer Terms](https://wearables.developer.meta.com/terms) and Acceptable Use Policy |
| Meta **Wearables Device Access Toolkit** (DAT SDK) | `com.meta.wearable.dat.*` libraries | Meta Wearables Developer Terms |
| **VisionClaw** Android sample (`675a0bf`) | Gemini Live client, audio, OpenClaw bridge, phone camera mode | its repository's terms (no licence file at that commit: used as a base with credit) |
| **OpenVision** (iOS) | ported features and prompts | MIT, see [`LICENSE-OpenVision`](LICENSE-OpenVision) |
| **NLLB-200** distilled 600M (and the trimmed "SA edition") | offline translation | CC-BY-NC 4.0: personal / non-commercial use only |
| **OPUS-MT** models (incl. `opus-mt-ve-en`) | offline Tshivenda → English | CC-BY 4.0 |
| **ONNX Runtime** | runs the translation models | MIT |
| **MobileNetV3** image embedder (`mobilenet_v3_small.tflite`) | known faces | Apache 2.0 (Google MediaPipe) |
| **ML Kit** Face Detection and Barcode Scanning | faces, meal barcodes | Google ML Kit terms |
| **MediaPipe Tasks** | image embeddings | Apache 2.0 |
| **Anthropic Java SDK** | Claude backend | MIT |
| **Open Food Facts** data | barcode lookups for meals | Open Database License (ODbL); product data © Open Food Facts contributors |
| OkHttp, Gson, Jetpack Compose, CameraX, JUnit | throughout | Apache 2.0 (JUnit: EPL 2.0) |

Projects used only for **ideas** (no code copied), credited in `CREDITS.md` and `FEATURE_ROADMAP.md`:
Visor, CJ, Avenkin, Tupo Vision, smart-glasses-ai-agent, Facto, GlassCast, meta-g-link-direct, FirstSight,
WHOOP, Oura, BitePal, Opal and Structured (UI inspiration only).

## Publishing

- The GitHub repositories are **private** (owner's decision). Keep them private unless the licences above
  allow publishing and the owner decides to.
- Because NLLB-200 is **non-commercial**, the app can't be sold or used commercially with it bundled or
  downloaded; swap in a commercially licensed model first if that changes.
