# Ubuntu Vision videos

> Newer videos: [video 3, *Ubuntu Vision today*](v3/README.md) · [video 4, *behind the scenes, the full story*](v4/README.md) (replaces this one) · [promo edits](promo/README.md)

| Video | In one line |
|---|---|
| [See it working](https://youtu.be/pHWRcvuoYXY) (2 min 41 s, [details](v2/README.md)) | The problem it solves and the AI at work on a real phone: reading, counting money, translating, even offline. |
| [Behind the scenes](https://youtu.be/2vl9s5Ke0tI) (8 min) | How the app came together in four days, from the first error message to version 0.12. |

## Behind the scenes (29 Nov 2026)

How the app came together in four days, from the first error message on 25 November to version 0.12: the owner's
own requests, the mockups, the releases and the small details that made it usable. Narrated by Sarah, one of the
app's own voices, over *Behind the Bars (Slow Jam)*.

[![Ubuntu Vision: behind the scenes](poster.jpg)](https://youtu.be/2vl9s5Ke0tI)

- **Watch on YouTube:** https://youtu.be/2vl9s5Ke0tI
- **Watch here:** [`ubuntu-vision-behind-the-scenes.mp4`](https://github.com/Letlhogonolo-Kgatshe/Ubuntu-Vision/releases/download/videos/ubuntu-vision-behind-the-scenes.mp4) (8 min 5 s, 1920 × 1080,
  compressed; a download on the [Videos release](https://github.com/Letlhogonolo-Kgatshe/Ubuntu-Vision/releases/tag/videos), kept out of the repo so it stays small)
- **Subtitles:** [`ubuntu-vision-behind-the-scenes.srt`](ubuntu-vision-behind-the-scenes.srt) (upload them with the video
  on YouTube for captions)
- **Script:** [`script.md`](script.md)
- **YouTube upload details** (title, description, tags, settings) and **thumbnail**: [`YOUTUBE.md`](YOUTUBE.md), [`thumbnail.jpg`](thumbnail.jpg)

**Chapters** (for the YouTube description):

```
0:00 Ubuntu Vision: behind the scenes
0:11 It started with an error message
0:40 Chapter 1: The foundation
2:06 Chapter 2: Making it real
3:17 Chapter 3: A new look
4:55 Chapter 4: Safety and trust
5:47 Chapter 5: The little details
7:13 Chapter 6: Today
```

## How the videos are made

Everything is scripted in [`tools/video/`](../../tools/video/), so a new version takes minutes:

| Step | Script | What it does |
|---|---|---|
| 1 | `history.py` | Collects the owner's own messages from the project's chat history, oldest first (kept out of the repo) |
| 2 | `bts.py` | Draws every scene (1920 × 1080): chapter cards, quote cards, mockup boards, diagrams, before and after |
| 3 | `sarah.py` | Reads `narration.json` aloud with the app's Kokoro voice (Sarah, voice 3), using the same text rules as the app |
| 4 | `beatmap.py` | Finds every beat and bar of the song, so cuts land on the music |
| 5 | `narrated.py` | Times each scene to Sarah's line, adds the camera moves and transitions, builds the video and subtitles |
| 6 | `remix.py` | Mixes the music under Sarah: always audible, swelling up in every pause |
| 7 | `thumbnail.py` | The YouTube thumbnail (1280 × 720) from the icon and two 0.12 screens |

The shorter beat-synced cuts (no narration) come from `slides.py` and `assemble_beat.py`. Needs Python 3 with
Pillow, numpy and onnxruntime, ffmpeg, and the Kokoro voice pack from the app (`files/voices/kokoro-en`).
