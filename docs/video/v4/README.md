# Ubuntu Vision, video 4: behind the scenes, the full story

For people who want to know how the app was made: the iterations, the decisions and the reasons, from the first error
message on 25 November to 30 November 2026. It replaces [video 1](../README.md) (the first behind-the-scenes video)
with plain words, the story since then, and the ideas that were turned down. About 9 minutes.

![Thumbnail](thumbnail.jpg)

- **Script:** [`script.md`](script.md); **scenes:** [`scenes.json`](scenes.json), written by `tools/video/make_v4.py`
  from the script and a shot list
- **Video and subtitles** (private, not in the repo): `C:\Users\tlhog\Videos\Ubuntu-Vision-v4\ubuntu-vision-v4.mp4` + `.srt`
- **Upload details:** [`YOUTUBE.md`](YOUTUBE.md)
- **Voice:** Leah (`en-ZA-LeahNeural`) at +25 %
- **Music:** *Gentle Story*, *Wide Horizon* and *Gentle Story* again, joined with 6 s cross-fades (huashu-motion
  free library, released for any use)

## What's on screen

- Chapters 1 to 5 (the first night to safety and trust) reuse the slides of video 1, which already show the owner's
  requests, the mockups and the app on the phone in the order they happened. Each slide was found by where the
  picture changes, and is used without its fades.
- Chapters 6 to 9 (feedback, going public, taking things away, today) are new: cards with the numbers and the owner's
  words, and the recordings made for video 3 on 30 November (Interpreter, What can I say?, translating into Setswana,
  Home).
- Ideas taken from explainroo and huashu-motion (both on GitHub): one palette and the app's eye carried through
  every card, the owner's requests shown as quotes, and decisions turned down shown next to those taken.

## How to make it again

```
python tools/video/make_v4.py            # script.md + shot list -> scenes.json
python voice.py docs/video/v4/scenes.json --voice en-ZA-LeahNeural --rate +25%
python build.py docs/video/v4/scenes.json out/v4.mp4
ffmpeg -i gentle-story.mp3 -i wide-horizon.mp3 -i gentle-story.mp3 -filter_complex "[0][1]acrossfade=d=6[a];[a][2]acrossfade=d=6" v4-music.wav
python remix.py out/v4.mp4 out/ubuntu-vision-v4.mp4 --music v4-music.wav --voice out/v4_voice.wav
```
