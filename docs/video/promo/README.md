# Ubuntu Vision promo edits (30 November 2026)

Two short, music-only edits on the app's best features that invite people to try it, cut on the beat like the owner's
`Ubuntu-Vision-Lisboa.mp4`: the song (*Lisboa (Intro)* by DandyLisbon, the owner's own copy) starts at 38.0 s, in the
riser, so the beat drop lands 2.5 s in, as the title settles. At 95.7 bpm one bar is 2.508 s, and every cut falls on
a bar.

| Edit | Length | Pace | Files (private, not in the repo) |
|---|---|---|---|
| **A, "See it work"** | 53 s | two bars a shot: sees, reads, speaks your language, interprets, counts in rand, just ask, made in South Africa, try it | `C:\Users\tlhog\Videos\Ubuntu-Vision-promo\ubuntu-vision-promo-a.mp4` |
| **B, "Made for Mzansi"** | 33 s | one bar a shot: sees, reads, translates, interprets, counts, listens, the motto, be one of the first | `...\ubuntu-vision-promo-b.mp4` |

Both end with the invitation: free, `github.com/Letlhogonolo-Kgatshe/Ubuntu-Vision`, just say "Ok Vision".

Also from the same music: `C:\Users\tlhog\Videos\Ubuntu-Vision-v3\ubuntu-vision-v3-lisboa-drop.mp4`, video 3 with a
2.5 s title over the riser so the drop hits as the story starts (subtitles shifted to match), and
`ubuntu-vision-v3-lisboa.mp4`, video 3 with *Lisboa* from the song's start.

**Music rights:** *Lisboa* is a commercial release, so YouTube, Instagram or TikTok may claim it (ads on the video, or
blocked in some countries). The free-library versions of video 3 and 4 don't have that risk.

## How to make them again

`python tools/video/make_promos.py` writes `promo-a.json`, `promo-b.json` and `v3-drop.json` here. Build each with the
narrated-video skill's `build.py` (silent scenes, so no voice step), then put the music on directly (the skill's
`remix.py` sets the music relative to a voice, so it can't be used for music-only edits):

```
ffmpeg -ss 38.0 -to 141.4 -i lisboa.mp3 a.wav; ffmpeg -ss 40.5 -i lisboa.mp3 b.wav
ffmpeg -i a.wav -i b.wav -filter_complex "[0][1]acrossfade=d=2.5" lisboa_drop_loop.wav
ffmpeg -i promo-a.mp4 -i lisboa_drop_loop.wav -filter_complex "[1:a]atrim=0:DUR,afade=t=out:st=DUR-3:d=3,loudnorm=I=-14:TP=-1.5[a]" -map 0:v -map "[a]" -c:v copy -c:a aac -aac_coder fast out.mp4
```
