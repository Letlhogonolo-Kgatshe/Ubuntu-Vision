# Meta glasses SDK: 0.4 → 0.9 (on hold until you have glasses)

The app uses Meta's Wearables Device Access Toolkit (DAT) **0.4.0** on Android. VisionClaw moved its iPhone
app to **0.9**. The upgrade is on hold because it can only be tested with real glasses.

## What you'd gain

- **Works with newer glasses firmware.** VisionClaw switched back to 0.9 because, in its words,
  "0.4 can't stream from 0.9 devices". If your glasses arrive with current firmware, **0.4 may connect but
  fail to stream**. This is the main reason to upgrade.
- **Sharper video.** VisionClaw's 0.9 work streams compressed **HEVC** video, which fits the top
  resolution tier (up to 720×1280), and uses the **Wi-Fi transport** instead of only Bluetooth.
  Better frames help reading text, faces and Look and do.
- **Meta Ray-Ban Display support** (added in 0.4.0's line and improved after), including the display APIs.
- **Better connection handling**: clearer device-state and compatibility callbacks, fixes for streams that
  didn't stop or start cleanly, and registration persistence fixes.

## What it costs

- **API changes**: VisionClaw had to change registration, permission and streaming code across several
  builds (0.4 → 0.9 → back to 0.4 → 0.9). Expect the same in `WearablesViewModel` / `StreamViewModel`.
- **Video decoding**: if the stream is HEVC, the app needs a hardware decoder path for frames
  (VisionClaw iOS did this; Android would use `MediaCodec`).
- **Can't be verified without glasses**: Phone mode keeps working either way.

## Other things worth knowing

- **Developer Mode** must be on in the Meta AI app, or connecting fails with "Error opening link".
- **Camera frame rate**: VisionClaw settled on high resolution at about 5 fps for AI use; more fps costs
  battery and bandwidth for little gain.
- **Audio**: for the glasses' mic and speakers, select the glasses' Bluetooth (HFP) device at the start of
  a session (planned as PROGRESS item 2).
- **Battery**: streaming video drains the glasses quickly; the app's "Send video to the AI" switch helps.
- **Ray-Ban Meta vs Display**: only the Display model has a screen; everything in Ubuntu Vision works on both,
  with audio-only output on the regular Ray-Ban / Oakley Meta.

**When the glasses arrive**: test 0.4 first. If streaming fails or is poor, do the 0.9 upgrade (about a day,
mostly following VisionClaw's changes).
