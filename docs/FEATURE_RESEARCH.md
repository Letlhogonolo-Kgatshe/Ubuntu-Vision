# Feature research: what smart-glasses users want (R7)

Checked 26 Nov 2026. Reddit threads didn't surface in search, so the user voice below comes from the AppleVis
"what do you want from Meta Ray-Bans" thread, Meta's community forum, accessibility reviews (AFB, Consumer
Reports), tech reviews, and open-source projects built on Meta's DAT SDK (VisionClaw, OpenGlasses, Matcha,
xg.glass). ✅ = OpenVision already has it.

## Most used / most asked for
| Feature | Source | OpenVision |
|---|---|---|
| "What am I looking at?" / describe the scene | Consumer Reports blind tester's go-to; Meta accessibility page | ✅ Gemini Live vision, Claude/OpenAI with frame |
| Read text: signs, labels, menus | AppleVis, Meta forum | ✅ (assistive mode reads exactly) |
| Meeting recording + transcription | Tom's Guide wish list | ✅ Meetings |
| Reminders that use location | Gizmodo review | ✅ Location reminders |
| Call a sighted helper (Be My Eyes) | Meta / Be My Eyes; AFB review | ⬜ idea 4 below |

## Unique to OpenVision (keep leading on these)
- All 12 South African official languages: offline NLLB/OPUS-MT, live interpreter, one-way live translation.
- Pick any brain: Gemini Live, OpenAI, Claude, or your own OpenClaw gateway.
- Look and do (business card → contact, poster → calendar, Wi-Fi card → join).

## Niche / underrated / hidden gems
| Idea | Why | Effort |
|---|---|---|
| **Continuous scene description** | AppleVis users want what Seleste glasses advertise | ✅ assistive glance checks |
| **Whole-page reader**: "read this page" stitches several frames, reads top to bottom, says when to turn the page | AppleVis: "can't get it to read an entire page" | M |
| **Banknotes and coins (ZAR)** | Meta forum: reading money is hard | ✅ in assistive prompt; could add a dedicated check |
| **"Where did I leave my keys?"** visual last-seen log (on-device, opt-in) | Common wish across assistants; nobody does it well | M–L |
| **Faces of friends** (consent-based) | AppleVis top request; Meta's "Name Tag" drew privacy backlash | ✅ on-device, enrol only with consent |

## Friction removers
| Friction | Fix | Status |
|---|---|---|
| Opening the app to ask something | Quick Settings tile + launcher shortcut | ✅ |
| Wake word misfires ("Hey Meta" failures reported) | Custom wake word, follow-ups without it, tones/vibration when heard | ✅ |
| **Mobile data cost (big in South Africa)** | **Data saver**: audio-only until you ask about something you see, lower frame rate, smaller frames | ⬜ idea 1 |
| Privacy worries (recording others; footage sent to contractors) | **Privacy pause**: "stop looking" cuts the camera feed to the AI with a clear indicator; faces stay on the phone | ⬜ idea 2 |
| Glasses drop / reconnect | Auto-reconnect + "put your glasses on" | ⬜ needs glasses |
| Load-shedding / outages | "When is load-shedding today?" via EskomSePush API (needs a free API key) | ⬜ idea 5 |

## Recommended next (in order)
1. **Data saver mode**: Gemini Live sends video only when the question needs it, at 0.5 fps and 512 px; shows MB used per session. *No input needed.*
2. **Privacy pause**: voice "stop looking" / "you can look again", plus a banner while paused. *No input needed.*
3. **Whole-page reader** in assistive mode. *No input needed.*
4. **Call my helper**: video call a chosen trusted contact (WhatsApp / Duo intent) or open Be My Eyes. *Needs: who to call.*
5. **Load-shedding alerts** (EskomSePush). *Needs: your free EskomSePush API key and area.*

Sources: [AppleVis wish-list thread](https://applevis.com/comment/167552) ·
[Meta forum: features for visually impaired users](https://communityforums.atmeta.com/off-topic-15/ray-ban-feature-suggestions-for-visually-impaired-users-157829) ·
[Meta: AI glasses for blind and low vision](https://www.meta.com/ai-glasses/blind-visually-impaired/) ·
[AFB review](https://afb.org/aw/fall2025/meta-glasses-review) ·
[Gizmodo hands-on](https://gizmodo.com/ray-ban-meta-glasses-hands-on-more-assistant-like-just-not-yet-2000503014) ·
[Meta forum: wake-word failures](https://communityforums.atmeta.com/troubleshooting-20/ray-ban-meta-display-hey-meta-wake-word-failure-missing-microphone-adjustment-toggle-180591) ·
[Gadget Review: privacy](https://www.gadgetreview.com/?p=393151) ·
[VisionClaw](https://github.com/sseanliu/VisionClaw) · [OpenGlasses](https://github.com/straff2002/OpenGlasses) ·
[Matcha](https://github.com/Intent-Lab/Matcha) · [Meta DAT Android](https://github.com/facebook/meta-wearables-dat-android)
