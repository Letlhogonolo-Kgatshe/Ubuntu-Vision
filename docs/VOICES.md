# Voices for South African languages: options and recommendation

Problem: on the Galaxy S21, Samsung's and Google's on-phone speech engines only speak **English** of the 11
written official languages, so translations into other SA languages are shown on screen instead of spoken.
Checked 26 Nov 2026.

## Options

| Option | Languages (confirmed) | Offline? | Cost / key | Notes |
|---|---|---|---|---|
| **Qfrency** (SA, from CSIR's speech work) | isiXhosa, isiZulu, Sepedi, isiNdebele, Tshivenda, Sesotho, Setswana, siSwati, Xitsonga (+ Afrikaans, English) | Yes, as an Android speech engine (check current availability) | Paid licence | The **only option found that covers isiNdebele and Tshivenda**. If its Android engine installs as a system voice, Ubuntu Vision uses it with **no code changes**. <http://www.inclusivesolutions.co.za/savoices> |
| **Microsoft Azure Speech** | isiZulu (Thando ♀, Themba ♂), English (SA), Afrikaans | No | Free tier ≈ 0.5 M characters/month, then pay per use; Azure key + region | Good-quality neural voices; easy REST API. Doesn't cover the other SA languages. <https://learn.microsoft.com/en-us/azure/ai-services/speech-service/language-support> |
| **Narakeet** | Sepedi, siSwati, Tshivenda, Xitsonga (Apr 2026), Sesotho, Setswana (Mar 2026) | No | Paid API key | Newest voices for several SA languages. <https://www.narakeet.com/news/2026/04/13/new-south-african-language-voices.html> |
| **SpeechGen / Aisha** | Claim isiZulu, isiXhosa, Sepedi, Sesotho, Setswana, siSwati, Tshivenda, Xitsonga | No | Paid | Vendor claims not verified. <https://speechgen.io/en/tts-zulu/> · <https://aisha.group/en/text-to-speech-voices> |
| **Meta MMS-TTS** (open model) | Xitsonga only (`facebook/mms-tts-tso`) | **Yes** (could run on ONNX like the translation models) | Free (CC-BY-NC) | The other SA languages aren't published on Hugging Face. |
| **Gemini native audio** (already in the app) | Speaks whatever Gemini Live answers in | No | Your Gemini key | Quality in SA languages varies; works today in Gemini Live without extra setup. |

## Free options (checked 26 Nov 2026)

| Option | SA languages | Offline? | How to get it | Notes |
|---|---|---|---|---|
| **sherpa-onnx TTS engine** (open source, Apache 2.0) | **Afrikaans** (`af_ZA-google-nwu`), **Setswana** (`tn_ZA-google-nwu`) | Yes | APKs on <https://k2-fsa.github.io/sherpa/onnx/tts/apk-engine.html> (pick the `arm64-v8a` build) | Neural voices trained on Google/NWU open SA data. Installs as a normal Android speech engine; one APK per language. Best free quality. |
| **eSpeak NG** (open source) | Afrikaans (`af`), Setswana (`tn`) | Yes | Play Store / F-Droid (`com.reecedunn.espeak`) | Robotic but tiny. isiZulu and isiXhosa aren't in eSpeak NG's language list. |
| **Meta MMS-TTS** | Xitsonga only (`facebook/mms-tts-tso`) | Yes, after conversion | Hugging Face | Free for personal use (CC-BY-NC). No other SA language exists (zul, xho, nso, sot, tsn, ssw, ven, nbl all checked: not published). Could be converted to a sherpa-onnx engine here. |
| **Azure Speech free tier** | isiZulu, Afrikaans, English (SA) | No | Azure key | ~0.5 M characters/month free. |

**No free voice exists** for isiXhosa, Sepedi, Sesotho, siSwati, Tshivenda or isiNdebele; those stay on-screen
(or Qfrency, paid). Since 26 Nov the app uses **every** installed speech engine, so any of the free engines
above work with no setup beyond installing them.

## Recommendation

1. **First, try Qfrency's Android engine** (if it's still offered): if it installs as a system speech engine,
   the interpreter and assistant can speak all of isiZulu, isiXhosa, Sepedi, Sesotho, Setswana, siSwati,
   Xitsonga, Tshivenda and isiNdebele with nothing else to set up. The app already prefers an engine that
   has the language.
2. **Otherwise, a two-provider setup**: **Azure** (free tier) for isiZulu, Afrikaans and English, plus
   **Narakeet** for Sepedi, Sesotho, Setswana, siSwati, Xitsonga and Tshivenda. isiNdebele stays on-screen
   only.
3. **Offline extra**: add Meta's MMS Xitsonga voice as a downloadable pack, the same way as NLLB.

Tell me which way you want to go (and add the key in Settings when there's a field for it). Building an
"online voice" setting for Azure/Narakeet is about half a day of work.
