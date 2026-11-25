# Layout & spacing to-do (polish phase)

Found while testing on a Galaxy S21 (1080x2400, Android 15). Fix these in a dedicated layout phase.

## Every screen
- [ ] **Debug (bug) button floats over content** on Home, Settings, History and the camera screen: it covers
      text ("Needs an xA…", "Works with Ge…") and the Proactive Notifications switch. Move it into a menu
      or hide it unless a developer toggle is on.
- [ ] Use one spacing scale (e.g. 8 / 16 / 24 dp) and one section-header style everywhere.

## Home
- [x] ~~Settings gear didn't respond (covered by the scrolling column)~~ fixed.
- [ ] Still shows Meta's sample texts ("Video Capture", "Open-Ear Audio", "Enjoy On-the-Go") and a very
      large glasses icon. Replace with OpenVision branding and a short "what you can say" list.
- [ ] Gear icon is small and grey; give it a 48 dp target and a label or better contrast.

## Camera (stream) screen
- [ ] Two AI buttons: the voice orb and the sparkle button in the bottom row do the same thing. Keep one.
- [ ] "Live" (WebRTC) button is a VisionClaw leftover; remove it or move it to Settings.
- [ ] Orb sits low over the camera image and error toasts cover it; give the bottom area a scrim and
      lay the orb + controls out as one block.
- [ ] Meeting banner and orb positions: check they don't overlap the controls row on small screens.

## Settings
- [ ] **API keys are shown in plain text.** Mask them (with a show/hide eye).
- [ ] Proactive Notifications switch is cut off at the right edge (text column needs `weight(1f)`).
- [ ] WebRTC "Signaling URL" still shows the placeholder `wss://YOUR_SIGNALING_SERVER` (value saved by an
      earlier build); hide this section with the WebRTC feature.
- [ ] Meetings and History icons in the top bar have no labels (the calendar-like icon is ambiguous).
      Use a list of rows ("Meetings", "History") or labelled icons.
- [ ] Large gaps between sections; system prompt box uses a big monospace font.
- [ ] "Reset to Defaults" is an unaligned red text button; make it a proper destructive button at the end.
- [ ] Long page: consider grouping into sub-screens (AI backend, Voice, Tools, Privacy) like OpenVision.

## History / Meetings
- [ ] Empty-state text is centred low and partly covered by the debug button.
- [ ] Meeting detail: check long titles in the top bar and the transcript time column alignment.
