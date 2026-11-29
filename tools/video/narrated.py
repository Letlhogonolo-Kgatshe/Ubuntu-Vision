"""Ubuntu Vision behind the scenes, narrated by Sarah: varied transitions and camera moves, music ducked under the voice.
usage: narrated.py <out.mp4>"""
import json, os, subprocess, sys, wave
import numpy as np
from PIL import Image, ImageDraw

V = os.path.dirname(os.path.abspath(__file__))
FF = r"C:\Users\tlhog\AppData\Local\Microsoft\WinGet\Packages\Gyan.FFmpeg_Microsoft.Winget.Source_8wekyb3d8bbwe\ffmpeg-9.1-full_build\bin\ffmpeg.exe"
SONG = r"C:\Users\tlhog\Music\Singles\Behind the Bars (Slow Jam).mp3"
outp = sys.argv[1]
plan = json.load(open(os.path.join(V, "bts_plan.json")))
lines = {str(l["id"]): l["text"] for l in json.load(open(os.path.join(V, "narration.json"), encoding="utf-8"))}
durs = json.load(open(os.path.join(V, "voice", "durations.json")))
beats = json.load(open(os.path.join(V, "bars_full.json")))["beats"]
CL = os.path.join(V, "clips_narr"); os.makedirs(CL, exist_ok=True)
FPS, XF, LEAD = 30, 0.7, 0.55

def run(args):
    r = subprocess.run([FF, "-v", "error", "-y"] + args, capture_output=True, text=True)
    if r.returncode: raise SystemExit(r.stderr[-2500:])

# ---- timing: each scene ends on the first beat after its line (plus a breath) ----
CHAPTERS = {5, 14, 23, 35, 42, 54}
SONG_END = 487.0
def timing(pad):
    cuts, starts, t = [], [], 0.0
    for p in plan:
        n = p["n"]; d = durs[str(n)]
        want = t + LEAD + (0.9 if n == 1 else 0) + d + (pad + 0.6 if n in CHAPTERS else pad)
        want = max(want, t + (4.2 if n in CHAPTERS else 4.6))
        if p["clip"]: want = max(want, t + 9.0)
        end = next((b for b in beats if b >= want), want)
        starts.append(t); cuts.append(end); t = end
    return cuts, starts
# the biggest breathing room between lines that still ends with the song
pad = 2.5
while True:
    cuts, starts = timing(pad)
    if cuts[-1] + 2.5 <= SONG_END or pad <= 0.4: break
    pad -= 0.05
print(f"breathing room after each line: {pad:.2f} s")
total = cuts[-1] + 2.5   # hold the end card while the music fades
cuts[-1] = total
print(f"{len(plan)} scenes, {total:.1f} s ({total / 60:.1f} min); song is {beats[-1]:.0f}+ s")

# ---- transitions and camera moves, by kind of scene ----
KIND = {}
for p in plan:
    n = p["n"]
    KIND[n] = "chapter" if n in CHAPTERS else "clip" if p["clip"] else "x"
BOARDS = {19, 20, 21, 24, 25, 26, 32, 33, 40, 41, 49, 55}
QUOTES = {3, 4, 8, 11, 12, 13, 16, 17, 22, 28, 29, 30, 31, 39, 43, 44, 47, 48}
BEFORE = {51, 52}
def transition(n):  # transition INTO scene n
    if n in CHAPTERS: return "circleopen"
    if n in (2, 60): return "fadeblack"
    if n in BOARDS: return ["slideleft", "wipeleft", "smoothup", "slideup"][n % 4]
    if n in QUOTES: return ["smoothleft", "smoothright"][n % 2]
    if n in BEFORE: return "hblur"
    if KIND.get(n) == "clip": return "zoomin"
    return ["dissolve", "radial", "smoothup", "wiperight", "circlecrop"][n % 5]
def move(n, frames):
    z = f"(0.04*on/{frames})"
    m = n % 4
    if n in CHAPTERS or n in (1, 60): return f"1.06-{z}", "iw/2-(iw/zoom/2)", "ih/2-(ih/zoom/2)"          # slow pull back
    if m == 0: return f"1+{z}", "iw/2-(iw/zoom/2)", "ih/2-(ih/zoom/2)"                                 # push in
    if m == 1: return "1.06", f"(iw-iw/zoom)*on/{frames}", "ih/2-(ih/zoom/2)"                           # pan right
    if m == 2: return "1.06", f"(iw-iw/zoom)*(1-on/{frames})", "ih/2-(ih/zoom/2)"                       # pan left
    return f"1+{z}", "iw/2-(iw/zoom/2)", f"(ih-ih/zoom)*0.35"                                           # push in, high

clips = []
for p, a, b in zip(plan, starts, cuts):
    n = p["n"]; last = n == plan[-1]["n"]
    dur = (b - a) + (0 if last else XF); frames = int(round(dur * FPS))
    src = os.path.join(V, "bts", f"{n:02d}.png"); out = os.path.join(CL, f"{n:02d}.mp4")
    if p["clip"]:
        ph_h = 860; scr_h = ph_h - 36; scr_w = int(1080 * scr_h / 2250)
        mask = Image.new("L", (scr_w, scr_h), 0); ImageDraw.Draw(mask).rounded_rectangle((0, 0, scr_w, scr_h), 42, fill=255)
        mask.save(os.path.join(V, "mask.png"))
        bg = Image.open(src).convert("RGBA"); d = ImageDraw.Draw(bg); fx, fy = 1300, 110
        d.rounded_rectangle((fx + 8, fy + 16, fx + scr_w + 44, fy + ph_h + 16), 58, fill=(0, 0, 0, 40))
        d.rounded_rectangle((fx, fy, fx + scr_w + 36, fy + ph_h), 58, fill=(20, 22, 28))
        bg.convert("RGB").save(os.path.join(V, "clipbg.png"))
        run(["-loop", "1", "-i", os.path.join(V, "clipbg.png"), "-ss", f"{max(0.0, 12.1 - dur):.2f}", "-i", os.path.join(V, "tour_raw.mp4"),
             "-loop", "1", "-i", os.path.join(V, "mask.png"), "-filter_complex",
             f"[1:v]crop=1080:2250:0:110,scale={scr_w}:{scr_h},colorlevels=rimax=0.745:gimax=0.745:bimax=0.745,fps={FPS},format=rgba,tpad=stop_mode=clone:stop_duration=6[s];"
             f"[2:v]format=gray,scale={scr_w}:{scr_h}[m];[s][m]alphamerge[sm];[0:v][sm]overlay={fx + 18}:{fy + 18},format=yuv420p[v]",
             "-map", "[v]", "-frames:v", str(frames), "-r", str(FPS), "-c:v", "libx264", "-preset", "medium", "-crf", "18", out])
    else:
        zz, xx, yy = move(n, frames)
        run(["-loop", "1", "-i", src, "-filter_complex",
             f"[0:v]scale=3840:2160,zoompan=z='{zz}':x='{xx}':y='{yy}':d={frames}:s=1920x1080:fps={FPS},format=yuv420p[v]",
             "-map", "[v]", "-frames:v", str(frames), "-c:v", "libx264", "-preset", "medium", "-crf", "18", out])
    clips.append(out)
    print("scene", n, f"{dur:.1f}s", transition(n) if n > 1 else "")

# ---- Sarah's track: each line starts just after its scene's transition ----
sr = 48000
voice = np.zeros(int(total * sr) + sr, dtype=np.float32)
srt = []
def ts(x): h = int(x // 3600); m = int(x % 3600 // 60); s = x % 60; return f"{h:02d}:{m:02d}:{int(s):02d},{int((s % 1) * 1000):03d}"
for p, a in zip(plan, starts):
    n = p["n"]
    w = wave.open(os.path.join(V, "voice", f"{n}.wav")); x = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).astype(np.float32) / 32768
    x = np.interp(np.arange(0, len(x), 24000 / sr), np.arange(len(x)), x).astype(np.float32)   # 24 -> 48 kHz
    st = int((a + LEAD + (0.9 if n == 1 else 0)) * sr)
    voice[st:st + len(x)] += x[: len(voice) - st]
    srt.append(f"{len(srt) + 1}\n{ts(st / sr)} --> {ts(st / sr + len(x) / sr)}\n{lines[str(n)]}\n")
with wave.open(os.path.join(V, "sarah_track.wav"), "wb") as w:
    w.setnchannels(1); w.setsampwidth(2); w.setframerate(sr); w.writeframes((np.clip(voice, -1, 1) * 32767).astype(np.int16).tobytes())
open(os.path.splitext(outp)[0] + ".srt", "w", encoding="utf-8").write("\n".join(srt))

# ---- put it together ----
inputs, fc, prev = [], [], "[0:v]"
for c in clips: inputs += ["-i", c]
for i in range(1, len(clips)):
    n = plan[i]["n"]
    fc.append(f"{prev}[{i}:v]xfade=transition={transition(n)}:duration={XF}:offset={cuts[i - 1]:.3f}[x{i}]"); prev = f"[x{i}]"
fc.append(f"{prev}fade=t=in:st=0:d=1.2,fade=t=out:st={total - 2.5:.2f}:d=2.5,format=yuv420p[vout]")
vi = len(clips); mi = vi + 1
inputs += ["-i", os.path.join(V, "sarah_track.wav"), "-i", SONG]
song_len = min(total, 490.0)
fc.append(f"[{vi}:a]aformat=channel_layouts=stereo,volume=1.6,asplit=2[vo][sc]")
fc.append(f"[{mi}:a]atrim=0:{song_len:.2f},asetpts=PTS-STARTPTS,aformat=channel_layouts=stereo,volume=0.32,"
          f"afade=t=in:st=0:d=3,afade=t=out:st={song_len - 5:.2f}:d=5[mu]")
fc.append("[mu][sc]sidechaincompress=threshold=0.03:ratio=6:attack=30:release=600:makeup=1[duck]")
fc.append("[vo][duck]amix=inputs=2:duration=longest:normalize=0,alimiter=limit=0.95[aout]")
run(inputs + ["-filter_complex", ";".join(fc), "-map", "[vout]", "-map", "[aout]", "-t", f"{total:.3f}",
              "-c:v", "libx264", "-preset", "slow", "-crf", "20", "-pix_fmt", "yuv420p", "-c:a", "aac", "-b:a", "192k",
              "-movflags", "+faststart", outp])
print("done", outp, f"{total:.1f}s")
