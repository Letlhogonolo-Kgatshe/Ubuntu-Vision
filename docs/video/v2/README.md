# Ubuntu Vision, video 2: see it working

**Watch on YouTube:** https://youtu.be/pHWRcvuoYXY (the 1.25x cut)

A short video for people who have never seen the app: the problem it solves, the app doing everyday things on a real
phone, a minute on how it came to be, and what's next. It replaces the jargon-heavy first half of the
[behind-the-scenes video](../README.md) with plain words, and uses a more natural voice.

![Thumbnail](thumbnail.jpg)

- **Script:** [`script.md`](script.md) (every spoken line, with what's on screen)
- **Thumbnail:** [`thumbnail.jpg`](thumbnail.jpg) (1280 × 720)
- **Video and subtitles** (private, in `C:\Users\tlhog\Videos\Ubuntu-Vision-v2\`, not in the repo):
  - `ubuntu-vision-v2-1.25x.mp4` + `.srt`: **the chosen cut** (owner, 29 Nov), 2 min 41 s, voice at 1.25 times normal speed
  - `ubuntu-vision-v2-1.5x.mp4` + `.srt`: the same at 1.5 times, 2 min 28 s, made to compare and not chosen
  - `ubuntu-vision-v2.mp4`: the first round (4 min 14 s, slower voice, typing on screen), kept for reference
- **Stock footage** (free [Pexels licence](https://www.pexels.com/license/), in `tools/video/v2work/stock/`, not in the
  repo): [reading a label](https://www.pexels.com/video/a-person-reading-the-label-of-a-plastic-container-8986483/),
  [reading on a phone](https://www.pexels.com/video/person-zooming-in-and-out-while-reading-on-his-mobile-phone-7657525/),
  [blind man](https://www.pexels.com/video/blind-man-against-white-background-10140872/),
  [reading braille](https://www.pexels.com/video/hands-of-blind-person-reading-braille-10140877/)

Round two (owner, 29 Nov): a faster voice, the AI at work rather than typing (the app is just the interface), Zulu not
isiZulu, video 1's credits and end card, always "Ubuntu Vision". With no new phone recordings, the AI scenes use the
recordings and mockups already made; the opening uses the stock footage above. Render a cut with
`V2_VOICE=v2_voice python tools/video/v2.py out.mp4` (1.25x) or `V2_VOICE=v2_voice_150 …` (1.5x), then `remix.py`
with `v2_voice_track.wav` or `v2_voice_150_track.wav`.

Rendering notes (29 Nov): one ffmpeg graph cross-fading all 20 scenes held minutes of frames in memory and stalled on
this PC, so `v2.py` renders each 0.6 s fade as its own short clip and plays the pieces end to end. ffmpeg 9.1's
default AAC coder hangs on the voice track (its long silences), so the voice and the music mix use `-aac_coder fast`.
`remix.py` also brings the mix to YouTube's loudness (−16 LUFS).

## What people said about video 1, and what changed

| Feedback | Video 2 |
|---|---|
| Three people had to watch it twice | One idea per scene, short sentences, the words on screen match what's said, a calm pace |
| The first half was full of jargon | No technical words at all |
| No problem statement | It opens with who it's for and what's hard for them today |
| Mostly about how it was made | Most of the time is the app working; the making-of is about a minute |
| The voice could sound more natural | Microsoft's neural South African English voice (Leah) instead of the on-phone voice |

## How to make it again

Everything is scripted in [`tools/video/`](../../../tools/video/):

| Step | What | Command |
|---|---|---|
| 1 | Record the phone (Galaxy S21, USB) with `adb shell screenrecord`, one task per clip, into `tools/video/v2work/rec/` (`timer`, `plan`, `trolley`, `translate`, `interp`, `wcis`, `settings`, `camera`) | see below |
| 2 | Read the script aloud (needs `pip install edge-tts` and internet) | `python tools/video/v2_voice.py` (or `... en-ZA-LukeNeural -8%`) |
| 3 | Draw the scenes, lay the recordings into a phone, time them to the voice, write the subtitles | `python tools/video/v2.py C:/Users/tlhog/Videos/Ubuntu-Vision-v2/voice-only.mp4` |
| 4 | Add the music: always audible under the voice, swelling in the pauses | `python tools/video/remix.py voice-only.mp4 ubuntu-vision-v2.mp4 -13 -5 v2_voice_track.wav` |
| 5 | Thumbnail | `python tools/video/v2_thumbnail.py` |

Recording notes: sample data only (a bread item added to the trolley and removed again, a calendar event typed but
discarded, a timer cancelled afterwards). The calendar screen shows the phone's account, so `v2.py` blurs that line.
Every phone in the video and the thumbnail sits in the same frame, drawn by [`tools/video/s21.py`](../../../tools/video/s21.py) in the style of the Galaxy S21 the app was tested on (flat 20:9 screen, thin bezels, centred punch-hole, Phantom Gray edge, side keys). The phone's own status bar is cropped off and the frame draws a clean one (9:41, signal, battery) in the colour of the screen below it. The recordings come out a little dim, so `v2.py` brightens them. To check a few scenes quickly: `V2_ONLY=7,15 python tools/video/v2.py x.mp4` (renders those scenes into `tools/video/v2_clips/` and stops).
