# On-device AI: Gemma 4 E2B on the Galaxy S21

Measured 27 Nov 2026 to decide whether Ubuntu Vision can answer offline (follow-ups: TODO_NEXT §5). **Verdict: go.** The S21 runs
Gemma 4 E2B fast enough for spoken replies on both CPU and GPU, with no heat warnings.

## Setup
- **Phone:** Galaxy S21 (SM-G991B), Exynos 2100 with a Mali-G78 GPU, 7.4 GB RAM (about 2.5 GB free while idle),
  plugged in over USB.
- **Model:** [`gemma-4-E2B-it.litertlm`](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm),
  2,588 MB, Apache 2.0, SHA-256 `181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c`.
- **Runtime:** LiteRT-LM `litertlm-android` 0.19.1. 0.20.0 uses Java 25 class files, which this project's AGP 8.6
  can't dex. Context was capped at 2048 tokens.
- **Test:** [`GemmaBenchmarkTest`](../app/src/androidTest/java/com/meta/wearable/dat/externalsampleapps/cameraaccess/GemmaBenchmarkTest.kt).
  Each run sends three prompts, each in a new conversation: a short question, a ~580-token "summarise my notes"
  prompt, then another short question.
  - Speed is counted in streamed chunks per second, which is roughly tokens per second.
  - Memory is the process's resident memory (`VmRSS` / `VmHWM`).
  - Heat is `PowerManager.currentThermalStatus` plus the battery temperature.

## Results

| | CPU (4 threads) | GPU (Mali-G78, OpenCL) |
|---|---|---|
| Model load, first time | 7.4 s | 41.5 s (one-time GPU compile) |
| Model load, later | 1.0 s | 4.2 s (uses the cache) |
| First word, short question | 0.65–1.7 s | 0.4–0.9 s |
| First word, 580-token prompt | 3.0 s | 1.5 s |
| Reply speed | **14.3–14.5 chunks/s** | **16.2–16.8 chunks/s** |
| Peak memory (RSS) | 1.8 GB | 2.5–2.6 GB |
| Thermal status | 0 (none) throughout | 0 (none) throughout |
| Battery temperature | 26.5 → 28.1 °C | 28.1 → 30.1 °C |

For comparison, Google's numbers for the S26 Ultra are 46.9 tokens/s on CPU (1.7 GB) and 52.1 tokens/s on GPU
(0.7 GB). The S21 is about **3× slower**, but 14–17 tokens/s is faster than the text-to-speech engine reads aloud,
so replies won't stall while it speaks.

**Reply quality:** the replies are good and on-topic. The notes summary came back as correct bullet points with a
sensible first task, and the study tips were clear. They are long-winded, so the prompt should ask for short spoken
answers. Sample: *"Pack a waterproof and comfortable raincoat or umbrella, along with sturdy, waterproof shoes…"*

## What this means for the app
- **Default to the GPU** once it has been loaded one time: first words come faster and the reply is about 15%
  quicker. Do the first, slow GPU load in the background straight after the download, with a notice ("Getting the
  offline brain ready…").
- **CPU is a solid fallback.** It uses less memory: 1.8 GB against 2.5 GB, which matters when the camera and the
  translation models are also loaded.
- **Memory is the real limit.** Free RAM was about 2.5 GB, so the app must unload Gemma when it goes to the
  background and never hold the NLLB translator at the same time. E4B (3.65 GB) is unlikely to fit alongside the
  rest of the app; stay on E2B.
- **Heat:** two minutes of back-to-back answering raised the battery temperature by about 4 °C with no throttling.
  Long camera sessions still need the heat guard.
- **Not tested yet:** image and audio input, a run on battery rather than USB power, and long sessions over ten
  minutes.

## Integration notes
- The streaming `Flow` API crashes with the app's kotlinx-coroutines 1.8.1 (`SendChannel.close$default` is missing).
  Either use the `MessageCallback` API, as the test does, or upgrade coroutines.
- The library's Kotlin metadata is newer than the project's Kotlin 2.1, so test compiles use
  `-Xskip-metadata-version-check`. Upgrading Kotlin would remove the flag.
- The GPU needs `<uses-native-library>` entries for `libOpenCL.so` and `libvndksupport.so`, both optional; they are
  in the manifest. The NPU isn't available on Exynos, so the "NPU could not be loaded" warning is expected.

## In the app (29 Nov 2026, LiteRT-LM 0.20)
What the app does with Gemma now, and what 0.19.1 offers for it. None of this has been tried on the S21 yet.
- **Download as a foreground service:** `ModelDownloadService` (type `dataSync`) runs the download with a progress
  notification (size, percent, Pause), so it keeps going when the app is closed. If Android restarts the service
  part-way, it carries on, on Wi-Fi only.
- **Phone tools:** 0.19.1 has tool calling (`OpenApiTool`, `ConversationConfig(tools = …, automaticToolCalling = true)`),
  and `ModelInfo.from(path)` says whether the model supports it (`LlmCapability.supportsFunctionCalling()`). The
  offline brain gets three short tools (timer_or_reminder, notes, calendar read) only when it does. Their
  descriptions are hand-written and short (about 2,000 characters with the prompt line, roughly 500 tokens) because they count against the
  2,048-token context. LiteRT-LM calls `OpenApiTool.execute` on its own thread, which goes through
  `NativeTools.execute` (guards and the activity log). Offline: calendar read only, no deleting notes or memories,
  no place reminders.
- **"What am I looking at":** 0.19.1 takes images (`Content.ImageBytes`, `EngineConfig(visionBackend, maxNumImages)`),
  and `ModelInfo.inputModalities().vision` says whether the model does. When it does, a camera question sends one
  frame, longest side 512 px, as a JPEG; never a stream. The vision part loads on the CPU only at the first camera
  question (the engine reloads once, about 1 to 4 s), then stays until the brain unloads. The question runs in a
  conversation of its own, which is then dropped so the picture's tokens don't fill the context. If the vision part
  won't load, the prompt says it can't see, rather than guessing. To measure on the phone: load time with vision,
  first word after a frame, and peak memory (vision on CPU should add a few hundred MB).
- **Speak sooner:** the first spoken piece of an offline answer ends at the first short phrase (a comma, semicolon,
  colon or dash after 3+ words, or after 10 words), not the whole first sentence, so the natural voice starts sooner.
  Later pieces are whole sentences.
- **Speculative decoding** (LiteRT-LM 0.20): asked for (`SpeculativeDecodingMode.ADAPTIVE`) on the GPU when
  `LlmCapability.hasSpeculativeDecodingSupport()` says the model has it. If the engine won't start with it, the app
  remembers that and starts without it. To measure on the phone: replies per second with it on and off.

## Re-run
1. Push the model: `adb push gemma-4-E2B-it.litertlm /sdcard/Android/data/com.openvision.android/files/`. In Git
   Bash, set `MSYS_NO_PATHCONV=1`.
2. Run one backend at a time:
   `adb shell am instrument -w -e class com.meta.wearable.dat.externalsampleapps.cameraaccess.GemmaBenchmarkTest#cpu com.openvision.android.test/androidx.test.runner.AndroidJUnitRunner`.
   Use `#gpu` for the GPU.
3. Read the results with `adb logcat -s GemmaBench`. Delete the model from the phone afterwards. The test is skipped
   when the model isn't there.
