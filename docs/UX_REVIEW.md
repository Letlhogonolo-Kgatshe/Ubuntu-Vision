# UX / UI review (26 Nov 2026)

Ubuntu Vision 0.7.0 (debug build), Galaxy S21, Android 15, 1080×2400 at 480 dpi. Design mockup of the fixes:
the "Ubuntu Vision UI improvements" canvas (redesigned screens above, today's screenshots below).

## Scores

| Tool (repo) | What it checks | Coverage | Score |
|---|---|---|---|
| **Google Accessibility Test Framework 3.1.2** ([google/Accessibility-Test-Framework-for-Android](https://github.com/google/Accessibility-Test-Framework-for-Android)): the engine behind Accessibility Scanner, run on the phone (`AccessibilityAuditTest`) | Touch targets, labels, contrast (from screenshots), duplicate labels, traversal | 14 screens, 583 elements | **97.4** |
| **Deque axe-android** ([dequelabs/axe-android](https://github.com/dequelabs/axe-android)), run on uiautomator dumps + screenshots | Names of controls, edit-text labels, WCAG touch size, colour contrast | 17 screens, 632 checks | **97.1** (raw 91.5) |
| **Android Lint** (Android Gradle Plugin) | Accessibility, usability, icon and i18n rules | Whole app | **91** |
| **Heuristic review** (Nielsen's 10 heuristics, by Claude from the screenshots) | Status, consistency, recognition, minimalism, help… | 17 screens | **68** |
| OwlEyes ([franklinbill/owleyes](https://github.com/franklinbill/owleyes)) | Display glitches in screenshots (CNN) | Not run: the repo's code is broken and its trained model isn't published | n/a |
| **Average (4 tools)** | | | **88.4** |

How each score is worked out:
- ATF: elements with no error or warning ÷ all elements checked.
- axe: passing checks ÷ applicable checks. The raw score counts 37 failures that ATF, which reads the live accessibility tree, showed to be artefacts of the uiautomator dump: rows half-hidden at the screen edge, and Compose text-field labels the dump doesn't include.
- Lint: 100, minus 5 per accessibility/usability error and 3 per warning.
- Heuristics: 10 heuristics, each scored out of 10.

**Reading it:** the app is in good shape for screen readers and touch (no target-size problems at all). The gap is
in design: what state things are in, discoverability of voice commands, and visual noise.

## Findings and fixes, most important first

### Accessibility (automated, confirmed)
1. **Switches, radio buttons and checkboxes are read as just "Checked / Not checked"** (ATF, axe; Settings pages,
   AI backend list, notification app list). The control isn't joined to its label. Fix: make the whole row the
   control: `Modifier.toggleable(value, role = Role.Switch, onValueChange = …)` (or `selectable(…, role =
   Role.RadioButton)`) on the Row, and pass `onCheckedChange = null` / `onClick = null` to the inner
   Switch/RadioButton/Checkbox. Also gives a bigger tap area.
2. **Green "Installed" text fails contrast**: 2.56:1 on light, 2.85:1 on dark (needs 4.5:1). Fix: a status
   chip (dark green #14532D with #BBF7D0 text), or the theme's primary colour.
3. **Identical labels**: every "Forget" (known faces) and "Delete" button sounds the same; "Translate" heading
   and button share a name. Fix: `contentDescription = "Forget ${face.name}"`; rename the heading "Try it".
4. **Disabled "Translate" button** is 2.26:1. Allowed for disabled controls, but explain why it's disabled
   ("Type something to translate").

### Visibility of status (heuristics)
5. **Permission buttons don't show their state**: "Allow phone tools" and "Allow precise location" look the same
   granted or not. Show "✓ Allowed" or an "Allow" button (mockup: Phone tools & alerts).
6. **Camera screen gives no sign of what's happening**: a black preview while the camera starts, and nothing says
   which AI is active or whether data saver / privacy pause is on. Add a loading state and a status chip.
7. **Icon-only buttons on the camera screen** (Scan, Photo) have no visible label. Add short labels (mockup: Camera).

### Consistency and minimalism
8. **Repeated headers**: section "Read notifications aloud" then a switch "Read notifications aloud"; same for
   Phone tools. One level is enough now that Settings has pages.
9. **Long paragraphs** (location privacy, voices, notification help). Fold them into a "How your data is stored"
   row that expands.
10. **Interpreter layout**: the middle half is empty before you start, the coloured labels compete, and the typed
   box takes permanent space. One language bar with a swap button, a segmented mode switch, one big mic, and
   "type instead" behind a keyboard button (mockup: Interpreter).
11. **Status colours are hard-coded** (green #16A34A, amber, blue): move them into the theme so they pass in both
   light and dark mode.

### Recognition rather than recall
12. **Voice commands are undiscoverable**: features like "read this page", "stop looking" or "remind me when I get
   to…" are only in hints spread over Settings. Add a "What can I say?" sheet from the camera screen and the
   welcome screen, and a 3-step first-run tour (key, permissions, try "What am I looking at?").

### Lint
13. Launcher icon: no monochrome layer (Android 13 themed icons), full-bleed JPG, and a bitmap in a densityless
   folder. Make an adaptive vector icon with a monochrome layer.
14. Lint errors fixed with this review: `uses-feature camera required=false`, suspicious indentation in the
   interpreter, and an explicit lint suppression on the tile's pre-Android-14 code path.

## How to re-run

```powershell
# Google ATF on the phone (never uninstalls the app, so your data stays)
.\gradlew :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb install -r -t app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk
adb shell am instrument -w -e class com.meta.wearable.dat.externalsampleapps.cameraaccess.AccessibilityAuditTest com.openvision.android.test/androidx.test.runner.AndroidJUnitRunner
adb exec-out cat /sdcard/Android/data/com.openvision.android/files/atf_results.tsv > atf_results.tsv
# Lint
.\gradlew :app:lintDebug   # report: app\build\reports\lint-results-debug.html
```

Don't use `connectedDebugAndroidTest` for this: it uninstalls the app afterwards and deletes its data (language
packs, faces, settings).
