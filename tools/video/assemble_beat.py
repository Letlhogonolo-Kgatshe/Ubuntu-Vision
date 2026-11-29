"""Beat-synced Ubuntu Vision video: every slide change lands on a downbeat of the song.
usage: assemble_beat.py <beats.json> <out.mp4>"""
import json, os, subprocess, sys
from PIL import Image, ImageDraw

V = os.path.dirname(os.path.abspath(__file__))
FF = r"C:\Users\tlhog\AppData\Local\Microsoft\WinGet\Packages\Gyan.FFmpeg_Microsoft.Winget.Source_8wekyb3d8bbwe\ffmpeg-9.1-full_build\bin\ffmpeg.exe"
bj = json.load(open(sys.argv[1])); outp = sys.argv[2]
tag = os.path.splitext(os.path.basename(sys.argv[1]))[0]
CL = os.path.join(V, "clips_" + tag); os.makedirs(CL, exist_ok=True)
order = json.load(open(os.path.join(V, "order.json")))
FPS = 30
beat = bj["beat"]; bar = 4 * beat
XF = min(0.8, beat)                       # crossfade: about one beat
first_down = bj["first_downbeat"]
if first_down < 1.5: first_down += bar    # give the title a moment

def run(args):
    r = subprocess.run([FF, "-v", "error", "-y"] + args, capture_output=True, text=True)
    if r.returncode: raise SystemExit(r.stderr[-2500:])

# how long each slide wants to be (seconds), then snapped to whole beats in groups that fit the tempo
WANT = {1: 0, 2: 7.5, 3: 7.5, 4: 5, 5: 5, 6: 5, 7: 5, 8: 7.5, 9: 10, 10: 7.5, 11: 7.5, 12: 7.5,
        13: 5, 14: 7.5, 15: 7.5, 16: 5, 17: 7.5, 18: 5}
group = 4 if beat < 0.8 else 2            # fast songs: whole bars; slow songs: half bars
avail = bj["available"] - 1.0
cuts = [first_down]                        # the title runs until the first downbeat (plus a bar)
cuts[0] = first_down + bar
for o in order[1:]:
    beats_n = max(group, round(WANT[o["n"]] / beat / group) * group)
    cuts.append(cuts[-1] + beats_n * beat)
# fit the song: shrink the longest slides by a group of beats until the end card fits
while cuts[-1] > avail:
    i = max(range(1, len(cuts)), key=lambda k: cuts[k] - cuts[k - 1])
    d = group * beat
    for k in range(i, len(cuts)): cuts[k] -= d
starts = [0.0] + cuts[:-1]
total = cuts[-1]
print(f"{tag}: {bj['bpm']:.1f} bpm, {len(cuts)} slides, {total:.1f} s, cuts on downbeats")

clips = []
for o, a, b in zip(order, starts, cuts):
    n = o["n"]
    last = n == order[-1]["n"]
    dur = (b - a) + (0 if last else XF)   # each clip overlaps the next one by the crossfade
    src = os.path.join(V, "slides", f"{n:02d}.png"); out = os.path.join(CL, f"{n:02d}.mp4")
    frames = int(round(dur * FPS))
    if o["clip"]:
        ph_h = 860; scr_h = ph_h - 36; scr_w = int(1080 * scr_h / 2250)
        mask = Image.new("L", (scr_w, scr_h), 0); ImageDraw.Draw(mask).rounded_rectangle((0, 0, scr_w, scr_h), 42, fill=255)
        mask.save(os.path.join(V, "mask.png"))
        bg = Image.open(src).convert("RGBA"); d = ImageDraw.Draw(bg); fx, fy = 1300, 110
        d.rounded_rectangle((fx + 8, fy + 16, fx + scr_w + 44, fy + ph_h + 16), 58, fill=(0, 0, 0, 40))
        d.rounded_rectangle((fx, fy, fx + scr_w + 36, fy + ph_h), 58, fill=(20, 22, 28))
        bg.convert("RGB").save(os.path.join(V, "clipbg.png"))
        ss = max(0.0, 12.1 - dur)
        run(["-loop", "1", "-i", os.path.join(V, "clipbg.png"), "-ss", f"{ss:.2f}", "-i", os.path.join(V, "tour_raw.mp4"),
             "-loop", "1", "-i", os.path.join(V, "mask.png"), "-filter_complex",
             f"[1:v]crop=1080:2250:0:110,scale={scr_w}:{scr_h},colorlevels=rimax=0.745:gimax=0.745:bimax=0.745,fps={FPS},format=rgba,tpad=stop_mode=clone:stop_duration=3[s];"
             f"[2:v]format=gray,scale={scr_w}:{scr_h}[m];[s][m]alphamerge[sm];[0:v][sm]overlay={fx + 18}:{fy + 18},format=yuv420p[v]",
             "-map", "[v]", "-frames:v", str(frames), "-r", str(FPS), "-c:v", "libx264", "-preset", "medium", "-crf", "18", out])
    else:
        run(["-loop", "1", "-i", src, "-filter_complex",
             f"[0:v]scale=3840:2160,zoompan=z='1+0.035*on/{frames}':x='iw/2-(iw/zoom/2)':y='ih/2-(ih/zoom/2)':d={frames}:s=1920x1080:fps={FPS},format=yuv420p[v]",
             "-map", "[v]", "-frames:v", str(frames), "-c:v", "libx264", "-preset", "medium", "-crf", "18", out])
    clips.append(out)

inputs, fc, prev = [], [], "[0:v]"
for c in clips: inputs += ["-i", c]
for i in range(1, len(clips)):
    off = cuts[i - 1] - XF / 2            # the fade is centred on the downbeat
    # each clip starts XF early except the first; offsets are in output time
    off = cuts[i - 1]
    fc.append(f"{prev}[{i}:v]xfade=transition=fade:duration={XF:.3f}:offset={off:.3f}[x{i}]"); prev = f"[x{i}]"
fc.append(f"{prev}fade=t=in:st=0:d=0.8,fade=t=out:st={total - 2:.2f}:d=2,format=yuv420p[vout]")
ai = len(clips)
inputs += ["-ss", f"{bj['start']:.3f}", "-t", f"{total:.3f}", "-i", bj["song"]]
fc.append(f"[{ai}:a]afade=t=in:st=0:d=0.6,afade=t=out:st={total - 3:.2f}:d=3,aresample=48000[aout]")
run(inputs + ["-filter_complex", ";".join(fc), "-map", "[vout]", "-map", "[aout]", "-t", f"{total:.3f}",
              "-c:v", "libx264", "-preset", "slow", "-crf", "20", "-pix_fmt", "yuv420p", "-c:a", "aac", "-b:a", "192k",
              "-movflags", "+faststart", outp])
json.dump({"cuts": cuts, "total": total}, open(os.path.join(V, tag + "_cuts.json"), "w"))
print("done", outp)
