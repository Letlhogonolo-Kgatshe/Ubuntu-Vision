# Navigation map

Every place you can go in the app, what opens it, and where Back takes you (the Back gesture and the on-screen back
arrow always do the same thing). Updated 29 Nov 2026 with the Settings back-navigation fixes.

Rules that hold everywhere:

- **Back goes one step back**, to the screen you came from, at the spot you left it (Settings pages keep their scroll
  position while they're in the history).
- **Tabs:** Back on Plan, Languages or More goes to Home; Back on Home leaves the app.
- **Tapping the tab you're on** shows that tab's first screen. On More, that closes any Settings page or screen opened
  from it and scrolls the menu to the top.
- Settings pages slide in from the right going forward, and back out to the right going back.

## Tab bar (always at the bottom, except on the camera)

| Tap | Opens | Back |
|---|---|---|
| Home | Home | leaves the app |
| Plan | Plan | Home |
| Languages | Languages | Home |
| More | Settings menu | Home |
| More, while on More | Settings menu, at the top | Home |
| Talk button (sparkles) | Camera with the assistant listening (glasses camera when connected) | the tab you were on |

## Home

| Tap | Opens | Back |
|---|---|---|
| Your glasses (not paired) | Meta's pairing flow | Home |
| Ask with the phone camera | Camera with the assistant | Home |
| Continue (last question) | Camera with the assistant | Home |
| Hear it again | reads the last answer aloud (stays on Home) | |
| A recent item (note, timer, meal…) | that screen over Home | Home |
| Today strip | Timer when one is running, otherwise the Plan tab | Home / Home |
| Device health tile | a short explanation (OK closes it) | |

## Plan

| Tap | Opens | Back |
|---|---|---|
| Month arrows, a day | changes the month or day (stays on Plan) | |
| + then Calendar event | your phone's calendar app with the day filled in | Plan |
| + then Timer | Timer | Plan |
| + then Meal | Meals | Plan |
| A timeline item with somewhere to go | Timer or a meal | Plan |
| Hold a timeline item | asks before deleting it | |
| Meals, then a meal | Meal detail | Meals, then Plan |

## Languages

| Tap | Opens | Back |
|---|---|---|
| Translate | the translation below (stays on Languages) | |
| Live interpreter | Interpreter | Languages |
| Interpreter, Show to them (big text) | the big-text view | Interpreter |
| Manage downloads in Offline & data | Offline & data | Languages |

## More (Settings menu)

| Tap | Opens | Back |
|---|---|---|
| Search, then a result | the page or screen it names (opened on top of the menu) | Settings menu |
| AI & voice | AI & voice | Settings menu |
| AI & voice, Assistant voice | Assistant voice | AI & voice |
| Assistant voice, Manage downloads | Offline & data | Assistant voice |
| Accessibility & display | Accessibility | Settings menu |
| Phone tools & alerts | Phone tools & alerts | Settings menu |
| Phone tools & alerts, Daily summary | Daily summary | Phone tools & alerts |
| Safety & privacy | Safety & privacy | Settings menu |
| Safety & privacy, Data saver is in Offline & data | Offline & data | Safety & privacy |
| Offline & data | Offline & data | Settings menu |
| What can I say? | What can I say? (tap a command to try it: opens the camera with the assistant) | Settings menu |
| Replay the welcome tour | the welcome tour (Back steps through it, then closes it) | Settings menu |
| Conversation history (fingerprint if private screens are locked), then a conversation | History, then the conversation | History, then Settings menu |
| What Ubuntu Vision did (fingerprint if locked) | the activity log | Settings menu |
| Memory (fingerprint if locked) | Memory | Settings menu |
| Meetings, then a meeting | Meetings, then the meeting | Meetings, then Settings menu |
| Grocery trolley | Trolley | Settings menu |
| Trolley, Scan an item | the camera | Trolley |
| Photos | Photos | Settings menu |
| Your documents (fingerprint if locked), then a document | Documents, then the document | Documents, then Settings menu |
| Show debug tools (debug builds) | the debug button appears or goes away at once | |
| Reset all settings / Reset (Accessibility) | asks first | |

Dialogs (back up, restore, delete my data, resets, downloads) close with Cancel or Back and leave you where you were.

## Camera

| Tap | Opens | Back |
|---|---|---|
| End | the tab you came from | |
| Scan, Read, Photo | works on the camera view (stays on the camera) | |
| Voice chip (Sarah · 1×) | the quick voice sheet; All settings inside it | closes the sheet |
| Back | ends the session, the tab you came from | |
