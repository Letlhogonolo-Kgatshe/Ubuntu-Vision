# UI implementation check

A repeatable check that every feature the [README](../README.md) and [CHANGELOG](../CHANGELOG.md) describe is
really in the app, where the docs say. Two parts: an on-phone test that opens every main screen and Settings page,
and a short manual list for what a test can't do (voice, camera, glasses).

Run it before a release, and after any change that moves a screen, a Settings row or a voice tool.

## 1. The on-phone test: `UiCheckTest`

[`app/src/androidTest/.../UiCheckTest.kt`](../app/src/androidTest/java/com/meta/wearable/dat/externalsampleapps/cameraaccess/UiCheckTest.kt)
starts the app and walks through it in one run, checking each screen's key controls by their text or TalkBack
label. It doesn't stop at the first miss: it collects every one and fails once at the end with the whole list.

| Where | What it checks |
|---|---|
| **Home** | Tab bar (Home, Plan, Languages, More), the Talk button, Your glasses, Ask, Pick up where you left off, Device health |
| **Plan** | Previous / next month, Add to this day; the add sheet (Calendar event, Timer, Meal) |
| **Timer** (from Plan) | One minute less / more, the minutes field, Start, Say it out loud |
| **Meals** (from Plan) | Scan a meal, Barcode, Goal, the This week chart |
| **Languages** | Translate, Swap languages, Live interpreter, Offline models, the link to Offline & data, Language coverage |
| **Interpreter** | You speak, They speak, Take turns, Listen (captions) |
| **More** | Search settings, the five Settings pages, Your things and help (every row), Advanced, Reset all settings, the version line |
| **AI & voice** | AI backend with all five choices (Gemini Live, OpenAI, Claude, OpenClaw, Offline brain), Your instructions, Voice |
| **Accessibility & display** | Captions & cues (Live captions, Tones, Vibration), Appearance (Auto / Light / Dark, Colour), Assistive mode |
| **Phone tools & alerts** | Permissions, Alerts (timers, reminders, location reminders, weather warnings), Read notifications aloud, Daily summary |
| **Daily summary** | Add your own, Location for the weather |
| **Safety & privacy** | App lock (both switches), Emergency contact, Known faces, Camera (video to AI, share view, the Data saver link), Back up, Restore, Delete all my data |
| **Offline & data** | Data saver (On mobile data, Always, Never), Offline packs (Natural voices, Offline translator, Offline brain) |
| **What can I say?**, **Grocery trolley**, **Meetings**, **Photos** | Each opens; the trolley's total, Scan an item, Check my change, Add an item |
| **Conversation history**, **What Ubuntu Vision did**, **Memory**, **Your documents** | Each opens (skipped while "Also lock private screens" would ask for a fingerprint) |
| **Welcome tour** | Opens from the replay row's state, step 1 shows, Skip tour closes it |

**Safe on the owner's phone.** It only taps navigation: tabs, menu rows and Back. It never taps Talk, Ask, Start,
Scan, Download, Save, Delete, Allow or a voice command, so it sends no texts, starts neither the assistant nor the
camera, takes no photos, downloads nothing and changes no settings. (Leaving a Settings page saves it, as Back always
does, with the values it already had. Skipping the replayed tour marks it seen, which it already was.) The test is
skipped, not failed, when the app lock is showing or the welcome tour hasn't been finished yet.

### Run it

Never with `connectedDebugAndroidTest` (it uninstalls the app afterwards and wipes its data). Build both APKs,
install them, then run the one class with `am instrument`:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"; .\gradlew assembleDebug assembleDebugAndroidTest
```

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

```powershell
adb install -r app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk
```

```powershell
adb shell am instrument -w -e class com.meta.wearable.dat.externalsampleapps.cameraaccess.UiCheckTest com.openvision.android.test/androidx.test.runner.AndroidJUnitRunner
```

Unlock the phone and the app first. `OK (1 test)` means every control was found. A failure lists each miss as
`[screen] label`. Every check is also logged, so you can see what passed:

```powershell
adb logcat -d -s UiCheck
```

When a screen changes on purpose, update the labels in `UiCheckTest` in the same change.

### Related tests

- `ToolSmokeTest`: runs the voice tools inside the app (grocery, timer, notes, meals and more), never SOS or share_trip.
- `AccessibilityAuditTest`: not pass/fail; runs Google's Accessibility Test Framework on the main screens and writes
  `atf_results.tsv` (see [UX_REVIEW.md](UX_REVIEW.md)).
- `WhatCanISayTest` (unit test): fails when a voice tool exists that isn't on the What can I say? list.

## 2. Manual checklist (what the test can't do)

Tick these by hand on the phone (and the glasses, once they're here). Use your own number for anything that texts.

**Voice and the assistant**
- [ ] Talk button: the assistant starts, listens and answers out loud; captions show if they're on
- [ ] "Ok Vision" wakes it (OpenAI / Claude); a follow-up within 20 seconds works without it
- [ ] Ask Ubuntu Vision Quick Settings tile and the long-press app shortcut start the assistant
- [ ] "Set a 10-minute timer": it shows on the Timer screen and on Home's Next line, and goes off
- [ ] "Remind me to buy bread when I get to …": a location reminder is listed under Phone tools & alerts
- [ ] "Is that true?" / "Is this a scam?": a verdict with a source
- [ ] "Start taking notes" … "stop taking notes": a meeting with summary, decisions and action items
- [ ] "Brief me": the daily summary with weather, markets and figures
- [ ] "How do you say … in isiZulu?" and "Interpret for me in Sesotho"
- [ ] Gemini Live answers with a "Sources" line after a web search

**Camera**
- [ ] Ask with the phone camera: the camera screen opens and the AI describes what it sees
- [ ] "Read this page to me" reads a page word for word
- [ ] "Save this card" makes a contact; a poster makes a calendar event
- [ ] "Stop looking" cuts the camera off; "you can look again" brings it back
- [ ] Data saver chip on mobile data ("Data saver · mobile data")
- [ ] Grocery trolley: Scan an item and Check my change open the camera
- [ ] Meals: Scan a meal and Barcode log a meal
- [ ] Share view: the secret link shows the camera in a browser on the same Wi-Fi

**Safety (never trigger SOS for real; use a test contact who knows)**
- [ ] "Help": the 5-second countdown shows and Cancel stops it
- [ ] Emergency contact shows "Texts allowed" when SMS is allowed

**Glasses (once available)**
- [ ] Connect my glasses (Developer Mode in the Meta AI app), then stream and ask
- [ ] Home's Your glasses card and Device health show the glasses

**Look and feel**
- [ ] Light, dark and Auto theme; a different colour pair
- [ ] Large text (Android font size 150%+): tab labels and Settings rows still fit
- [ ] TalkBack reads each tab, row and button sensibly
