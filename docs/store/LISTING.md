# Google Play store listing (draft)

> Draft for the owner (28 Nov 2026), version 0.10.0. Counts are checked against Play's limits. Only describe what
> the app really does; Play rejects listings with claims the app can't back up, and keyword stuffing.

## App name (max 30 characters)

**OpenVision: AI for your glasses** (31, too long) → use one of:

- `OpenVision` (10): the current name, matches `android:label`
- `OpenVision AI Assistant` (23)

**Pending:** the owner chose **Ubuntu Vision** (27 Nov 2026), but "Ubuntu" is a registered trademark of Canonical
(Linux). Check Play, the CIPC trade mark register (South Africa) and WIPO before using it, and ideally ask
Canonical. Don't publish under the new name until that's settled; changing a Play name later is easy, the
package id `com.openvision.android` stays. Also check that "OpenVision" itself isn't taken on Play by another
developer (the upstream iOS project is called OpenVision too).

## Short description (max 80 characters)

Options (character counts included):

1. `Voice and vision AI for Meta glasses or your phone, made for South Africa` (73)
2. `See, read, translate and get things done hands-free, in SA's languages` (70)

## Full description (max 4000 characters; this draft is about 3,060)

```
OpenVision is a voice-and-vision AI assistant for Ray-Ban Meta and Oakley Meta glasses, or just your phone's camera. It sees what you see, talks with you, and gets things done hands-free. It's built for South Africa: our languages, our Rand, our paperwork.

YOUR AI, YOUR KEY
Choose Google Gemini Live (real-time voice and vision), OpenAI or Claude, and connect it with your own API key. There's no OpenVision account and no OpenVision server: the app talks straight to the AI you choose.

SEE AND READ
• "What am I looking at?" describes the scene
• "Read this page" reads a letter, menu or label word for word
• "Explain this letter" makes a bill, SARS letter, school form or lease simple, in your language
• "Count my money" adds up Rand notes and coins
• "Where did I leave my keys?" looks back over what the camera saw recently

SOUTH AFRICAN LANGUAGES
• Translate between South Africa's official written languages
• Offline translation between English, Afrikaans, isiZulu, isiXhosa, Sepedi, Sesotho, Setswana, siSwati and Xitsonga (optional download)
• Live interpreter for face-to-face conversations, with a big-text view the other person can read
• Listen mode: follow a lecture, speaker or radio in your language

EVERYDAY HELP
• Timers, reminders, calendar, notes and a daily briefing (weather, your plan, the markets)
• "Remind me to buy bread when I get to the shop" location reminders
• Meal diary from a photo or a barcode
• Meeting notes with a summary, decisions and action items
• Memory: "Remember that my sister is Thandi"
• Reads notifications aloud from the apps you choose, and answers or ends calls by voice

SAFETY
• SOS: say "help" for a 5-second countdown you can cancel, then a text with your location to your emergency contact
• Share my trip: your emergency contact gets your location during a taxi or e-hailing ride, with check-ins

ACCESSIBILITY
• Assistive mode for blind and low-vision users: hazards first, clock-position directions, exact text reading
• Live captions, sounds and vibration cues
• Large text, light and dark themes, and a choice of colours

PRIVACY
• Conversations, notes, memories, meals, photos and documents stay on your phone
• Known faces are remembered on the phone only, and only with the person's agreement
• "Stop looking" switches the camera off completely until you say "you can look again"
• Optional app lock with your fingerprint or face; API keys are encrypted on the phone
• When you use the assistant, what you say and what the camera sees go to the AI service you choose. See the privacy policy for details

GOOD TO KNOW
• You need your own API key from Google, OpenAI or Anthropic. A free Gemini key is enough to start; the AI provider may charge for heavy use
• Online features use mobile data. Offline translation and natural voices are optional downloads, best over Wi-Fi
• Glasses support uses Meta's Wearables Device Access Toolkit. The app also works fully with the phone's camera
• OpenVision is an independent app and is not made or endorsed by Meta, Google, OpenAI or Anthropic
```

**Owner to confirm before using:** that glasses work (not yet tested on real glasses: say so or drop the glasses
lines until tested), that Tshivenda / isiNdebele online translation is reliable enough to mention, and that
Meta's terms allow naming Ray-Ban Meta / Oakley Meta in a third-party listing (use "works with" wording and no
Meta logos).

## Category and tags

- **Category:** Tools (alternatives: Productivity, Lifestyle). Don't choose Medical or Health.
- **Tags:** AI assistant, Translator, Accessibility, Productivity (pick from Play's list).
- **Contact details** (required, shown publicly): tlhogikgatshe@gmail.com, optional website, optional phone.
- **Privacy policy URL** (required): https://github.com/Letlhogonolo-Kgatshe/OpenVisionAndroid/blob/master/docs/store/PRIVACY_POLICY.md (live once the repository is public and the policy is on master)

## Content rating (IARC questionnaire) notes

Answer honestly; expected result is about **PEGI 12 / Teen** because of the open-ended AI chat. Points to answer:

- **User-generated content / communication:** users don't talk to each other in the app, but the AI can generate
  open-ended text. Play's **Generative AI policy** applies: the app must let users report offensive AI output.
  **Not built yet**: add an in-app "Report this answer" (for example, long-press a reply) before submitting.
- **Shares location:** yes (SOS / share my trip sends location by SMS to a contact the user chose).
- **Unrestricted internet:** web search results are summarised; no browser.
- **Violence, sex, gambling, drugs:** none in the app itself.
- **Target audience** (App content → Target audience): **18+** recommended (AI providers' own age limits; SMS and
  location features). Then the Families policy doesn't apply.

## Graphics needed

| Asset | Size / format | Count | Status |
|---|---|---|---|
| App icon | 512 × 512 PNG, 32-bit, max 1 MB | 1 | Have a launcher icon; new "Ubuntu Vision" icon still being designed (TODO_NEXT §13) |
| Feature graphic | 1024 × 500 PNG or JPEG, no alpha | 1 | **Missing**. Keep text short; no Meta logos |
| Phone screenshots | PNG/JPEG, 16:9 or 9:16, each side 320–3840 px (e.g. 1080 × 2400 from the S21) | 2 minimum, up to 8; **4+ at 1080 px or more** to be eligible for Play's promotion spots | **Missing**: use `docs/mockups/5-app-on-s21/` style shots, status bar cropped, no personal data, no real API keys or phone numbers |
| 7" and 10" tablet screenshots | same rules | optional | Skip (portrait phone app) |
| Promo video | YouTube URL | optional | Nice to have: a short demo of the camera + voice |

Suggested screenshots (in order): Home · camera with an answer card ("What am I looking at?") · Read a page ·
Interpreter big-text view · Languages (offline packs) · Plan / Timer · Meals · Safety & privacy settings.

## Play policy declarations the app will trigger (**must be answered before review**)

| Item | Why | Risk |
|---|---|---|
| **SMS permission (`SEND_SMS`)** | SOS and share my trip | **High.** SMS is a restricted permission; only apps whose core function needs it are allowed, via the Permissions Declaration Form. Emergency / safety use may qualify, but an assistant whose main purpose is something else may be refused. Fallback: open the phone's SMS app with the text filled in (no permission needed, one extra tap) |
| **Background location** | Location reminders when the app is closed | **High.** Needs a declaration and a short video showing the in-app disclosure and the feature. Requires a prominent in-app disclosure before the permission prompt (**check the app has one**) |
| **Foreground service type `connectedDevice`** | Streaming from the glasses | Declaration with a description and video |
| **Exact alarms (`SCHEDULE_EXACT_ALARM`)** | Timers and reminders | Play allows it for alarm / timer / calendar apps; explain it. Consider `USE_EXACT_ALARM` rules |
| **Notification listener** | Read notifications aloud, call control | Explain in the listing and policy (done) |
| **Generative AI** | Chat and image answers | In-app reporting of offensive output required (not built) |
| **Target API level** | `targetSdk = 34` today | **Play requires a recent target for new apps** (35 since Aug 2025; check the current rule, likely 36 by now). Raise `targetSdk` and test (edge-to-edge, foreground service changes) |
| **Licences** | NLLB-200 is CC-BY-NC 4.0 | Fine for a free app with no ads or in-app purchases; any paid version or ads would break it. Credits screen must list it (LICENSES.md) |
| **Meta SDK** | `APPLICATION_ID = 0` (developer mode) | Needs a registered app ID from Meta's Wearables Developer Center, and Meta's distribution terms must allow a Play release |

## What's still missing before submission

See the checklist in [`README.md`](README.md).
