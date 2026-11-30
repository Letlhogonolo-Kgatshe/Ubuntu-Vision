# Ubuntu Vision design mockups

Every design version, as images. Folders 1 to 4 are rendered from the design canvas (390 × 844 phone frames);
folder 5 is the real app on the Galaxy S21 at each step (status bar cropped). Each folder has an
`-overview.png` contact sheet next to it.

**File names say what each image is:** `mockup-…` is a design from the canvas (`mockup-dark-…` / `mockup-light-…`
for the full-app themes), `s21-screenshot-…` is the real app on the Galaxy S21, `CHOSEN` marks the direction the
owner picked, and `-overview-…` is the contact sheet of a whole folder. When re-rendering boards, rename the new
PNGs the same way.

| Version | Folder | What it is |
|---|---|---|
| 1 · Directions | [`1-directions/`](1-directions/) | Five ideas for the camera home screen. **1 Calm glass** and **4 Glanceable home** were chosen. |
| 2 · Full app, dark | [`2-full-app-dark/`](2-full-app-dark/) | Every screen designed from those two: Welcome, Pair, Home, Camera, Interpreter, Languages, Offline models, History, Memories, Settings and its four pages. |
| 3 · Full app, light | [`3-full-app-light/`](3-full-app-light/) | The same screens in the light theme (the camera stays dark). |
| 4 · v2 ideas | [`4-v2-ideas/`](4-v2-ideas/) | New Home (WHOOP + Oura), Meals and a scanned meal (BitePal), Timer (Opal), Plan (Structured), Appearance with colour pairs. |
| 5 · On the S21 | [`5-app-on-s21/`](5-app-on-s21/) | Screenshots of each build as it was made, in order. |
| 6 · Natural voices | [`6-natural-voices/`](6-natural-voices/) | For approval: an *Assistant voice* row in AI & voice, and a page to pick Kokoro's Sarah, Adam or Michael, hear a sample, set the speed and manage the 103 MB offline pack. |
| 7 · From testing | [`7-from-testing/`](7-from-testing/) | For approval: a quick voice chip and sheet on the camera screen, a "What can I say?" list, choosing what the daily summary includes, and Offline & data (Data saver plus the optional packs). |
| 8 · New Home | [`8-new-home/`](8-new-home/) | For approval: three Home designs that put the glasses and South Africa first instead of calories (A glasses first, B Mzansi today, C hands-free), six app icon ideas, and an Accessibility page inspired by AccessiWay (one-tap profiles, text steps, colour and motion). |
| 9 · Home without the tiles | [`9-home-v6/`](9-home-v6/) | For approval: what replaces the Read / Translate / Count R / Safety tiles on Home. A your day (weather, Next up, later today), B pick up where you left off (last question and answer, recent saved things), C right now (one-tap suggestions with a reason). |
| 10 · The app on 28 Nov | [`10-app-0.11/`](10-app-0.11/) | Screenshots of `develop` on the S21 (status bar cropped, emergency number hidden): Home (option B), Settings, What can I say?, Phone tools & alerts, Daily summary, Accessibility, Safety & privacy, Languages. |
| 11 · The app on 29 Nov (0.12) | [`11-app-0.12/`](11-app-0.12/) | Screenshots of 0.12 on the S21 (status bar cropped): Home, Plan, Languages, More (grouped, colour icons), Your things and help, the theme switch, Offline & data, Grocery trolley, What can I say?. |
| 12 · The app 0.13 (29 Nov) | [`12-app-0.13/`](12-app-0.13/) | Screenshots of 0.13 on the S21 (status bar cropped) after the consistency fixes: Home with the centred talk button, Plan, Languages, More with the grey search, Offline & data, Accessibility, Grocery trolley with soft pills, What can I say?. |
| 13 · Gemini Live screen (30 Nov) | [`13-gemini-live-screen/`](13-gemini-live-screen/) | The camera screen fixes: today (Stop looking wraps, pills run off), A clean top bar, B pause in the bottom bar, **C one status bar (CHOSEN)**, C paused with a one-line message, and the voice speed as six chips (with the warm warning in the bar), **a slider (CHOSEN)** or a segmented row. Then the built screens on the S21: the status bar with pill actions, paused, the voice sheet and Assistant voice sliders. |
| 14 · The app 0.15 (1 Dec) | [`14-app-0.15/`](14-app-0.15/) | Screenshots of 0.15 plus `develop` on the S21 (dark theme, status bar cropped): Home, the camera screen with one status bar and pill actions, the voice sheet with natural voices and the speed slider, Languages translating offline (NLLB), the Interpreter with a typed line, Plan, Grocery trolley (a monthly shop), Offline & data with the three packs, More, What can I say?. Used in the main README. |

## What changed in each version

**Before (0.7.0):** a "registered" screen with two start buttons; History, Languages and Memories hidden inside
Settings; one long Settings menu; 20 single accent colours with fixed green-grey tiles.

**1 → 2 (full app):**
- Home becomes a dashboard: glasses card, one big *Start talking*, camera choice, Today, quick actions.
- Bottom tabs (Home, History, Languages, Settings) replace digging through Settings.
- Camera: a status pill with *Stop looking*, captions that follow the newest words, *Try saying* chips, and a
  Scan / Read / Photo / End dock.
- Settings becomes a tab with four pages; every screen gets the same big titles, round back buttons and cards.
- A Welcome screen on first run only.

**2 → 3:** a light version of every screen from the same design (one theme switch).

**3 → v2:**
- Home in the WHOOP / Oura style: today pill, round stat chips, a calories arc, Glasses and Timer cards,
  a daily tip, *My Day*.
- A floating pill tab bar (Home, Plan, Languages, More) with a round ✦ button to talk.
- New: **Meals** (scan a plate or a barcode, calories and macros), **Timer** (digital display, presets),
  **Plan** (calendar timeline), **Appearance** colour pairs (accent on top, tile colour below).

**Built since (on the S21, folder 5):** accent-tinted tiles, only the two needed language packs, Interpreter
*Take turns / Listen* switch, then typed timer minutes, an aligned tab bar, rounded language pills, Plan as a full
month with the day in a pull-up sheet, and deleting timers, meals and app-added events with a confirmation.

The live, clickable canvas is the "Ubuntu Vision app mockup" design artifact in the owner's Claude account.
Regenerate the images with `tools/render_mockups.md`; `tools/render_boards.py` names them as above.
