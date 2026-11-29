# Layout & spacing to-do (updated 29 Nov 2026)

Checked on a Galaxy S21 (1080 × 2400, Android 15). Designs to match: `docs/mockups/` (rendered from the
"Ubuntu Vision app mockup" canvas).

## Done (summary)
- Back gesture goes back instead of closing the app; one spacing scale (8 / 12 / 16 / 24 dp); light / dark /
  follow phone; nine colour pairs (accent + tile colour) instead of fixed green-grey tiles
- Welcome tour on first run (replay from Settings); Home (v2: stat chips, calories arc, Glasses and Timer cards, tip, My Day);
  floating tab bar (Home, Plan, Languages, More) with the round talk button; each tab an equal share
- Camera: live preview, status pill with Stop looking, captions that follow the newest words, Try-saying chips,
  Scan / Read / Photo / End dock, glasses placeholder and "Reconnecting…", tool cards, swipe to switch camera
- History, Memories, Languages, Interpreter, Settings restyled (big titles, round back buttons, cards); language
  pickers are rounded pills (4 visible, chosen one filled); Settings split into pages from one menu
- Plan: month calendar plus the day in a pull-up sheet, add sheet, hold to delete with confirmation
- Timer (typed minutes, recent timers), Meals and meal detail
- Debug button: debug builds only, and only with Developer options on; draggable
- Offline & data page (approved mockup v4): Data saver choices and one card per download; the Languages tab links to it
- Data saver pills fit (On mobile data on one line, chosen one filled); interpreter Speak switch beside Start in Listen
- Timer without the For you presets; Your instructions as one collapsed card; Web search switch; Tavily key for every AI
- Settings pages in the v2 style (28 Nov): small-caps labels over cards, always open; the theme as a segmented
  control. Not yet checked on the phone
- New screens in the same style: Grocery trolley, Meals week chart, Device health tile on Home, welcome tour, and the
  restyled mock glasses kit (debug builds)
- Consistency fixes (29 Nov, approved canvas page "Consistency fixes"): one type scale (Title 22, Body 15, Small 12)
  in `ui/TypeScale.kt`; 48 dp talk button centred in the tab bar; every secondary button a 40 dp soft filled pill
  (`PillButton`, `ui/Buttons.kt`), one 48 dp main action per screen; Interpreter Start and Me / Them 40 dp; Trolley
  buttons 40 dp on one line; plain grey 40 dp search field (`SearchField`) in Settings and What can I say?; section
  labels Small bold capitals; Offline pack icons in coloured circles. Not yet checked on the phone

## Still to check or fix
- [ ] **Offline & data cards**: long pack names ("NLLB-200 SA edition") next to the buttons, and the cards at large text
- [ ] **Plan sheet on small phones**: the 330 dp peek height may cover the last calendar week; check at 720 px
      and with large fonts
- [ ] **Large text (200 %) and TalkBack** on Home, Plan, Meals, Timer and the tab bar
- [ ] **Consistency fixes on the phone**: the five-slot tab bar at large text (labels stay 12 sp, the talk button
      "Talk to Ubuntu Vision" in the middle), 40 dp pills wrapping at 200 %, the grey search field and tonal pills in
      the dark theme and high contrast, Interpreter Start / Speak and Me / Them rows, Trolley buttons on one line
- [ ] **Light theme** on the new screens (Home arc glow, Timer display, Plan sheet, Meals, Offline & data)
- [ ] **Home**: the stat chips and arc on a short screen; the tip card on top of My Day when space is tight
- [ ] **Meeting detail** with a long title and many transcript lines
