# Layout & spacing to-do (polish phase)

Found while testing on a Galaxy S21 (1080x2400, Android 15). Polish pass done 26 Nov 2026; checked by
screenshot on the S21.

## Every screen
- [x] Debug (bug) button no longer floats over content: hidden unless Settings > Developer > Show debug tools.
- [x] One spacing scale on Settings (8 / 12 / 16 / 24 dp) and one section-header style.
- [x] **BUG (fixed): back gesture closed the app.** Swiping from the screen edge (or the back button) should go back to the
      previous screen, not exit. Cause: screens switch with state flags (`isSettingsVisible`, `showHistory`,
      `showMeetings`, Languages, streaming…) and there's no `BackHandler`. Fix: a `BackHandler` on each sub-screen
      (History / Meetings / Languages → Settings → previous screen; camera screen → stop stream → device screen),
      or move to Navigation Compose. Only the first screen should exit the app.
      Fixed with a BackHandler per screen; tested on the S21 (Camera → Home, Memory → Settings → Home).
- [x] **Theme: Light / Dark / Follow phone.** A setting (Settings > Appearance) with three choices, default
      "Follow phone" (system dark mode). Proper dark colour scheme for every screen (Settings, History, Meetings,
      Languages, Memory), readable text and controls in both, and the choice remembered across launches.
      Done: OpenVision teal palette in light and dark, plus a choice of 20 accent colours (wallpaper colours removed).

## Home
- [x] Settings gear didn't respond (covered by the scrolling column).
- [x] OpenVision branding and "what you can do" tips instead of Meta's sample texts; normal-size logo.
- [x] Gear: 48 dp touch target, full-contrast colour.
- [x] Welcome screen: theme teal buttons and logo; smaller logo and tip text, theme text colours, tighter spacing so both buttons fit without scrolling (S21).

## Camera (stream) screen
- [x] One AI control: the voice orb (removed the duplicate sparkle button).
- [x] Removed VisionClaw's "Live" (WebRTC) button.
- [x] Orb + Stop/Capture laid out as one block over a dark gradient; the meeting banner takes the orb's place.

## Settings
- [x] API keys and tokens masked, with a show/hide eye.
- [x] Switch rows use weight(1f), so the switch no longer gets pushed off screen.
- [x] WebRTC section removed.
- [x] Languages, Meetings and History are labelled rows at the top instead of unlabelled icons.
- [x] Normal font for the prompt boxes; smaller gaps; backend-specific sections only when relevant.
- [x] "Reset all settings" is a full-width outlined destructive button, with a clearer confirmation.
- [x] Settings split into a menu + four pages: AI & voice, Accessibility & display, Phone tools & alerts, Safety & privacy (Back returns to the menu; checked on the S21).
- [x] **Voice test when changing voices** (done: ▶ Test next to the Gemini voice; ▶ Test phone voice): picking a voice (Gemini voices, the phone's text-to-speech voice and
      language) plays a short sample ("Hi, I'm Puck. This is how I sound.") so you can hear it before saving,
      with a ▶ Test button next to the picker.
- [x] **Collapse some features** (done: tap a header; summary when closed; remembered): make sections collapsible (tap the header to expand/collapse, with a ▸/▾
      arrow), e.g. backend keys, Phone Tools, Known Faces, Memory, Notifications, SOS, Developer. Show a one-line
      summary when collapsed ("Gemini key ✓", "3 faces"), and remember which sections were open.

## History / Meetings / Languages / Interpreter
- [x] Empty states are no longer covered by the debug button.
- [ ] Later: check meeting detail with a long title and many transcript lines on a small phone.
