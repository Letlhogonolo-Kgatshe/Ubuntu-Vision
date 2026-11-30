# Ubuntu Vision, video 3: Ubuntu Vision today

For people new to the app: the problem, the AI at work on a real phone, what changed since video 2 (a lighter app, and
things handed to the online AI), and what's next. It replaces [video 2](../v2/README.md) as the "see it working"
video. 2 min 43 s.

![Thumbnail](thumbnail.jpg)

- **Script:** [`script.md`](script.md); **scenes:** [`scenes.json`](scenes.json) (one entry per spoken line)
- **Video and subtitles** (private, not in the repo): `C:\Users\tlhog\Videos\Ubuntu-Vision-v3\ubuntu-vision-v3.mp4` + `.srt`
- **Upload details:** [`YOUTUBE.md`](YOUTUBE.md)
- **Voice:** Leah (`en-ZA-LeahNeural`, Microsoft neural voice) at +25 %
- **Music:** *Bright Step* from the huashu-motion free library (released for any use; no copyright claims expected)

## What's on screen

| Part | Shots |
|---|---|
| The problem | Stock footage from video 2's opening (Pexels licence), then drawn cards |
| The AI at work | New recordings on the Galaxy S21, 30 Nov 2026: the owner asking "what's in front of me?" live (a Canon camera and headphones), the Interpreter (English and Setswana, typed), a 10-minute timer, a fresh month's shop in the Trolley (15 items, R1,379.85 of R2,500), What can I say?. Reading reuses video 2's recording; "Count my money" is a drawn card until a recording with real notes is made |
| Lighter and simpler | Cards: 159 MB to 90 MB, what moved to the online AI, updates without reinstalling |
| Made here, next | The five home screen directions (mockups), the motto, credits, end card |

Recording notes: sample data only. The timer was cancelled afterwards; the Interpreter conversation was cleared; the
owner asked for the old trolley to be emptied and a typical South African monthly shop added. The camera recording was
made before the caption fix, so its reply label still reads "OPENVISION" (the app now says "UBUNTU VISION"; the
thumbnail shows the fixed label).

## How to make it again

With the `narrated-video` skill's scripts (`~/.claude/skills/narrated-video/scripts`):

```
python voice.py docs/video/v3/scenes.json --voice en-ZA-LeahNeural --rate +25%
python build.py docs/video/v3/scenes.json out/v3.mp4
python remix.py out/v3.mp4 out/ubuntu-vision-v3.mp4 --music bright-step.mp3 --voice out/v3_voice.wav
python thumbnail.py --title "Ubuntu Vision today" --subtitle "It sees, reads and speaks for you" --image camera.png --logo docs/store/icon-512.png --dark --out docs/video/v3/thumbnail.jpg
```

`scenes.json` points at the recordings and work folders on this PC; change those paths to rebuild elsewhere.
