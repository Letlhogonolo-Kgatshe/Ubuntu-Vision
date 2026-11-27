# sa-translate

Offline translation between South Africa's official languages, for Android, as a small library module.
It powers the translator and live interpreter in [OpenVisionAndroid](https://github.com/Letlhogonolo-Kgatshe/OpenVisionAndroid).

| Engine | Languages | Size |
|---|---|---|
| **NLLB-200** (Meta, distilled 600M, int8 ONNX) | English, Afrikaans, isiZulu, isiXhosa, Sepedi, Sesotho, Setswana, siSwati, Xitsonga: any direction | ~870 MB |
| **NLLB-200, SA edition** (the same model trimmed to the word pieces these languages use; `tools/nllb_prune.py`) | Same nine, any direction; 95.1% identical output to the full model on FLORES-200, 98.96 chrF | ~525 MB |
| **OPUS-MT** (Helsinki-NLP, int8 ONNX) | en↔af, en↔xh, **ve→en** (Tshivenda, converted here) | ~105–125 MB each |
| **Online fallback** (supplied by the host app) | Everything else, incl. isiNdebele and English → Tshivenda | none |

Routing, best first: NLLB direct → OPUS-MT direct → offline through English (mixing engines per leg, e.g.
OPUS-MT ve→en then NLLB en→zu) → online.

## Layout

```
satranslate/        Android library (package za.openvision.satranslate)
  Languages.kt      the 12 official languages, NLLB codes, aliases
  Tokenizers.kt     tokenizer.json readers: BPE (NLLB) and Unigram (OPUS-MT)
  Seq2SeqModel.kt   greedy encoder/decoder on ONNX Runtime
  TranslationPacks  download / delete / sideload model packs
  Translator.kt     routing + pluggable OnlineTranslator
tools/
  convert_opus.py   export any Helsinki-NLP OPUS-MT model to the layout above (ONNX int8 + Unigram tokenizer.json)
  test_opus.py      greedy-decode check of a converted model
```

## Using it in an app

The module uses the host's Gradle version catalog (`libs.onnxruntime.android`, `libs.okhttp`, `libs.gson`,
`libs.kotlinx.coroutines.android`, plugins `android.library` and `jetbrains.kotlin.android`).

```kotlin
// settings.gradle.kts
include(":satranslate")
project(":satranslate").projectDir = file("sa-translate/satranslate")
```

```kotlin
TranslationPacks.init(context)                    // once, e.g. in Application/Activity onCreate
Translator.online = object : OnlineTranslator { … } // optional online fallback
val r = Translator.translate("Sawubona", SaLanguages.byCode("zu"), SaLanguages.byCode("en"))
```

OpenVisionAndroid includes this repo with `git subtree` (prefix `sa-translate/`), so its CI needs no extra
access. Sync changes with:

```powershell
git subtree pull --prefix sa-translate https://github.com/Letlhogonolo-Kgatshe/sa-translate.git main --squash
git subtree push --prefix sa-translate https://github.com/Letlhogonolo-Kgatshe/sa-translate.git main
```

## Converting a model

```powershell
python -m venv .venv; .venv\Scripts\pip install torch --index-url https://download.pytorch.org/whl/cpu
.venv\Scripts\pip install "transformers<5" "optimum[onnxruntime]" sentencepiece
.venv\Scripts\python tools\convert_opus.py Helsinki-NLP/opus-mt-ve-en models\opus-mt-ve-en
```

Converted files are not committed (they're large). Until they're hosted, put them on a phone with
`adb push models\<pack>\<files> /sdcard/Android/data/com.openvision.android/files/translate-import/` (OPUS-MT Tshivenda is no longer an app pack)
(flat: `encoder_model_quantized.onnx`, `decoder_model_quantized.onnx`, `tokenizer.json`), or run `tools/sideload.ps1 -Pack nllb-sa -From <folder>`; the app imports
them on start.

## Licences

Code: same as OpenVisionAndroid. Models keep their own licences: NLLB-200 CC-BY-NC 4.0 (non-commercial),
OPUS-MT CC-BY 4.0 (credit Helsinki-NLP / Tatoeba Challenge).
