"""Ubuntu Vision, video 2: the problem, the app working on a real phone, how it came to be, and what's next.
Draws every scene (1920 x 1080), puts the phone recordings in a phone frame, times each scene to its spoken line,
and writes the video (no music yet) plus subtitles. Then run remix.py to add the music under the voice.

usage: v2.py <out.mp4>
needs: v2_voice.py run first (v2_voice/*.wav + durations.json); phone recordings in v2work/rec/ (see docs/video/v2/README.md)"""
import json, os, re, subprocess, sys, wave
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont
import s21   # the Galaxy S21 style phone frame, used for every phone in the video

V = os.path.dirname(os.path.abspath(__file__))
R = os.path.dirname(os.path.dirname(V))
FF = r"C:\Users\tlhog\AppData\Local\Microsoft\WinGet\Packages\Gyan.FFmpeg_Microsoft.Winget.Source_8wekyb3d8bbwe\ffmpeg-9.1-full_build\bin\ffmpeg.exe"
REC = os.path.join(V, "v2work", "rec")
MOCK = os.path.join(R, "docs", "mockups")
SHOTS = os.path.join(R, "docs", "video", "v2", "shots")
ICON = os.path.join(R, "docs", "store", "icon-512.png")
SC = os.path.join(V, "v2_scenes"); CL = os.path.join(V, "v2_clips")
for d in (SC, CL): os.makedirs(d, exist_ok=True)
W, H, FPS, XF, LEAD, PAD = 1920, 1080, 30, 0.6, 0.6, 1.9
BRIGHT = "colorlevels=rimax=0.745:gimax=0.745:bimax=0.745"   # the phone's recordings come out dimmer

F = r"C:\Windows\Fonts"
def font(n, s): return ImageFont.truetype(os.path.join(F, n), s)
BOLD, SEMI, REG = "segoeuib.ttf", "seguisb.ttf", "segoeui.ttf"
INK, MUTED, BLUE, BG = (17, 24, 39), (71, 85, 105), (43, 108, 176), (246, 248, 251)
ORANGE, TEAL = (234, 120, 70), (15, 118, 110)

def run(args):
    # -nostdin: ffmpeg otherwise listens for key presses, which can block it when it runs in the background
    r = subprocess.run([FF, "-nostdin", "-v", "error", "-y"] + args, capture_output=True, text=True, stdin=subprocess.DEVNULL)
    if r.returncode: raise SystemExit(r.stderr[-2500:])

# ---------- drawing ----------
def background(dark=False):
    im = Image.new("RGB", (W, H), (11, 18, 32) if dark else BG); g = ImageDraw.Draw(im)
    a, b = ((60, 40, 30), (12, 60, 70)) if dark else ((214, 228, 245), (220, 240, 234))
    g.ellipse((1250, -350, 2350, 650), fill=a); g.ellipse((-400, 700, 600, 1500), fill=b)
    return im.filter(ImageFilter.GaussianBlur(170))

def wrap(d, text, f, width):
    out = []
    for para in text.split("\n"):
        cur = ""
        for w in para.split(" "):
            t = (cur + " " + w).strip()
            if d.textlength(t, font=f) <= width: cur = t
            else: out.append(cur); cur = w
        out.append(cur)
    return out

def text(d, xy, s, f, fill, width, gap=12, center=False):
    x, y = xy
    for line in wrap(d, s, f, width):
        d.text((x, y), line, font=f, fill=fill, anchor="ma" if center else None); y += f.size + gap
    return y

def icon(size):
    ic = Image.open(ICON).convert("RGBA").resize((size, size), Image.LANCZOS)
    m = Image.new("L", (size, size), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, size - 1, size - 1), size // 4, fill=255)
    ic.putalpha(m); return ic

def phone(src, screen_h):
    return s21.still(src, screen_h)

def kicker(d, xy, s, dark=False):
    d.text(xy, s.upper(), font=font(BOLD, 30), fill=(253, 186, 116) if dark else BLUE)

def card(kicker_s, title, sub=None, pills=None, dark=False):
    im = background(dark); d = ImageDraw.Draw(im)
    fg = (255, 255, 255) if dark else INK; mu = (203, 213, 225) if dark else MUTED
    kicker(d, (160, 330), kicker_s, dark)
    y = text(d, (160, 390), title, font(BOLD, 84), fg, 1600, 14)
    if sub: y = text(d, (160, y + 30), sub, font(REG, 44), mu, 1550, 12)
    if pills:
        x, y = 160, y + 60
        for i, p in enumerate(pills):
            f = font(SEMI, 40); w = d.textlength(p, font=f) + 80
            col = [BLUE, ORANGE, TEAL][i % 3]
            d.rounded_rectangle((x, y, x + w, y + 84), 42, fill=col); d.text((x + w / 2, y + 42), p, font=f, fill=(255, 255, 255), anchor="mm")
            x += w + 28
    return im

SCREEN_H = 900                     # screen height of the phone in the recording scenes
PHONE_XY = (1150, 0)              # where its frame goes (y is set to centre it)

def clip_bg(kicker_s, title, sub):
    """Words on the left; the phone (frame and recording) is laid on the right by ffmpeg."""
    im = background(); d = ImageDraw.Draw(im)
    kicker(d, (160, 340), kicker_s)
    y = text(d, (160, 395), title, font(BOLD, 80), INK, 820, 10)
    text(d, (160, y + 28), sub, font(REG, 40), MUTED, 800, 10)
    return im

def bar_segments(rec, ss, ln):
    """The colour just below the phone's status bar over time, so the drawn status bar can match it:
    [(from s, to s, rgb)] in scene time."""
    raw = subprocess.run([FF, "-v", "error", "-ss", str(ss), "-t", str(ln), "-i", rec, "-vf",
                          f"fps=5,crop=1080:6:0:116,scale=40:1,{BRIGHT}", "-f", "rawvideo", "-pix_fmt", "rgb24", "-"],
                         capture_output=True).stdout
    px = np.frombuffer(raw, dtype=np.uint8).reshape(-1, 40, 3)
    cols = [tuple(int(v) for v in np.median(f[4:36], axis=0)) for f in px]
    segs = []
    for k, c in enumerate(cols):
        if segs and sum(abs(a - b) for a, b in zip(segs[-1][2], c)) < 30: segs[-1][1] = (k + 1) / 5
        else: segs.append([k / 5, (k + 1) / 5, c])
    out = []
    for a, b, c in segs:                       # drop flickers during animations
        if out and b - a < 0.4: out[-1][1] = b
        else: out.append([a, b, c])
    out[0][0] = 0; out[-1][1] = 999
    return out

def board(kicker_s, title, items, ph_h=600):
    im = background().convert("RGBA"); d = ImageDraw.Draw(im)
    kicker(d, (160, 80), kicker_s); text(d, (160, 125), title, font(BOLD, 60), INK, 1600)
    phones = [(phone(p, ph_h), lab) for p, lab in items]
    total = sum(p.width for p, _ in phones) - 10 * (len(phones) - 1)
    x = (W - total) // 2
    for p, lab in phones:
        im.alpha_composite(p, (x, 230))
        if lab: d.text((x + p.width // 2, 230 + p.height - 10), lab, font=font(SEMI, 34), fill=MUTED, anchor="ma")
        x += p.width - 10
    return im.convert("RGB")

def before_after(kicker_s, title, left, right, ph_h=650):
    im = background().convert("RGBA"); d = ImageDraw.Draw(im)
    kicker(d, (160, 80), kicker_s); text(d, (160, 125), title, font(BOLD, 60), INK, 1600)
    for src, lab, cx, col in ((left, "Before", 640, (148, 163, 184)), (right, "After", 1280, (21, 128, 61))):
        p = phone(src, ph_h); x = cx - p.width // 2
        im.alpha_composite(p, (x, 285))
        f = font(BOLD, 34); w = d.textlength(lab, font=f) + 60
        d.rounded_rectangle((cx - w / 2, 225, cx + w / 2, 285), 30, fill=col); d.text((cx, 255), lab, font=f, fill=(255, 255, 255), anchor="mm")
    d.polygon([(925, 660), (995, 700), (925, 740)], fill=(148, 163, 184))
    return im.convert("RGB")

def brand(title, sub, foot=None):
    im = background(dark=True).convert("RGBA"); d = ImageDraw.Draw(im)
    im.alpha_composite(icon(220), (W // 2 - 110, 200))
    d.text((W // 2, 470), title, font=font(BOLD, 110), fill=(255, 255, 255), anchor="ma")
    text(d, (W // 2, 630), sub, font(REG, 46), (203, 213, 225), 1500, 12, center=True)
    if foot: d.text((W // 2, 860), foot, font=font(SEMI, 40), fill=(253, 186, 116), anchor="ma")
    return im.convert("RGB")

def next_card():
    im = background().convert("RGBA"); d = ImageDraw.Draw(im)
    kicker(d, (160, 200), "What's next"); text(d, (160, 255), "Getting it into the right hands", font(BOLD, 80), INK, 1600)
    y = 430
    for col, s in ((BLUE, "Try it with the Meta glasses, as soon as they arrive"),
                   (ORANGE, "Test it with blind and low-vision people, and older adults"),
                   (TEAL, "Let what they tell us shape the next version")):
        d.ellipse((170, y + 18, 200, y + 48), fill=col); text(d, (240, y), s, font(REG, 50), MUTED, 1500); y += 120
    return im.convert("RGB")

M = lambda *p: os.path.join(MOCK, *p)
S = lambda n: os.path.join(SHOTS, n)

# ---------- the scenes: (line id, kind, picture or recording) ----------
# clip: (recording, start s, length s, kicker, title, sub, blur boxes [(x, y, w, h, from s, to s)] in the phone's pixels)
SCENES = [
    (1, "img", lambda: card("The problem", "A price on the shelf you can't read.\nA letter you can't read.")),
    (2, "img", lambda: card("Who it's for", "Everyday tasks shouldn't mean waiting for help",
                            pills=["Blind and low vision", "Older adults"])),
    (3, "img", lambda: card("Living in South Africa", "Most helpers need the internet, and speak mostly English",
                            pills=["Signal comes and goes", "Data is expensive", "11 languages"])),
    (4, "img", lambda: brand("Ubuntu Vision", "A helper on your phone and on Meta smart glasses. It sees, reads and speaks for you, in your language, even with no signal.")),
    (5, "img", lambda: card("Part 1", "See it working", "Real recordings from a Galaxy S21")),
    (6, "clip", ("timer.mp4", 0.6, 15.0, "Timer", "Set a timer", "Say it, or tap it. It tells you when it's done.", [])),
    (7, "clip", ("plan.mp4", 0.8, 15.6, "Plan", "Add it to your calendar", "Tap plus, choose an event, type what's coming up.",
                 [(150, 1090, 900, 250, 5.0, 99), (150, 1360, 900, 170, 5.0, 8.6), (100, 900, 960, 1500, 5.0, 6.6)])),
    (8, "clip", ("trolley.mp4", 0.4, 10.6, "Grocery trolley", "Know your total in rand", "Add an item, and the total goes up as you shop.", [])),
    (9, "clip", ("translate.mp4", 0.4, 13.0, "Translate", "English to isiZulu", "On the phone itself. No signal needed.", [])),
    (10, "clip", ("interp.mp4", 0.3, 16.5, "Interpreter", "Help two people talk", "English one way, isiZulu the other.", [])),
    (11, "clip", ("wcis.mp4", 0.4, 14.0, "What can I say?", "Everything you can ask", "Read a page, explain a letter, count your money.", [])),
    (12, "clip", ("settings.mp4", 0.4, 14.0, "Settings", "Easy to find", "A few clear groups, and a search.", [])),
    (13, "clip", ("camera.mp4", 1.0, 7.6, "Phone camera", "Point it, and ask", "It also works through Meta smart glasses.", [])),
    (14, "img", lambda: card("Part 2", "How it came to be", "Made in South Africa, in just a few days")),
    (15, "img", lambda: board("Drawn first", "Every screen started as a picture",
                              [(M("1-directions", "1-mockup-home-calm-glass-camera-first-CHOSEN.png"), "An early idea"),
                               (M("1-directions", "4-mockup-home-glanceable-dashboard-CHOSEN.png"), "Another idea"),
                               (M("9-home-v6", "02-mockup-home-6B-pick-up-where-you-left-off.png"), "The one that was built")])),
    (16, "img", lambda: before_after("Tried on a real phone", "Settings, before and after",
                                     M("10-app-0.11", "02-s21-screenshot-more-menu.png"),
                                     M("11-app-0.12", "04-s21-screenshot-more-settings-grouped-colour-icons.png"))),
    (17, "img", lambda: before_after("Simpler every time", "The home screen, before and after",
                                     M("5-app-on-s21", "02-s21-screenshot-home-first-version.png"),
                                     M("11-app-0.12", "01-s21-screenshot-home-glasses-pick-up-where-you-left-off-device-health.png"))),
    (18, "img", lambda: brand("Ubuntu", "I am, because we are.")),
    (19, "img", next_card),
    (20, "img", lambda: brand("Ubuntu Vision", "It sees, reads and speaks, in your language.", "Made in South Africa")),
]
SECTION = {5, 14, 19}

lines = {str(l["id"]): l["text"] for l in json.load(open(os.path.join(V, "v2_narration.json"), encoding="utf-8"))}
durs = json.load(open(os.path.join(V, "v2_voice", "durations.json")))

# ---------- timing: each scene lasts its line plus a breath, or the recording if that's longer ----------
starts, cuts, t = [], [], 0.0
for n, kind, what in SCENES:
    d = LEAD + durs[str(n)] + PAD + (0.8 if n in SECTION or n == 4 else 0)
    if kind == "clip": d = max(d, what[2] + 0.3)
    if n == 20: d += 3.0          # hold the end card while the music fades
    starts.append(t); t += d; cuts.append(t)
total = t
print(f"{len(SCENES)} scenes, {total:.1f}s ({total / 60:.1f} min)")

# ---------- render each scene to a clip ----------
ONLY = {int(x) for x in os.environ.get("V2_ONLY", "").split(",") if x}   # e.g. V2_ONLY=7,15 to check a few scenes
clips = []
for (n, kind, what), a, b in zip(SCENES, starts, cuts):
    last = n == SCENES[-1][0]
    dur = (b - a) + (0 if last else XF); frames = int(round(dur * FPS))
    out = os.path.join(CL, f"{n:02d}.mp4"); clips.append(out)
    if ONLY and n not in ONLY: continue
    if os.environ.get("V2_REUSE") and os.path.exists(out): continue   # V2_REUSE=1: keep scenes already rendered
    if kind == "img":
        png = os.path.join(SC, f"{n:02d}.png"); what().save(png)
        z = f"(0.035*on/{frames})"
        zz = f"1.035-{z}" if n % 2 else f"1+{z}"      # alternate a slow pull back and a slow push in
        run(["-loop", "1", "-i", png, "-filter_complex",
             f"[0:v]scale=3840:2160,zoompan=z='{zz}':x='iw/2-(iw/zoom/2)':y='ih/2-(ih/zoom/2)':d={frames}:s=1920x1080:fps={FPS},format=yuv420p[v]",
             "-map", "[v]", "-frames:v", str(frames), "-c:v", "libx264", "-preset", "medium", "-crf", "18", out])
    else:
        src, ss, ln, k, title, sub, blurs = what
        bgp = os.path.join(SC, f"{n:02d}.png"); clip_bg(k, title, sub).save(bgp)
        rec = os.path.join(REC, src)
        frames_in, overlays = [], []
        fx = PHONE_XY[0]
        for i, (t0, t1, col) in enumerate(bar_segments(rec, ss, ln)):
            fr, (cx, cy, cw, chh) = s21.frame(SCREEN_H, col)
            fy = (H - fr.height) // 2 + 8
            fp = os.path.join(SC, f"{n:02d}-frame{i}.png"); fr.save(fp); frames_in += ["-loop", "1", "-i", fp]
            overlays.append((t0, t1))
        pre = "[1:v]"
        chain = []
        for i, (x, y, w, h, t0, t1) in enumerate(blurs):   # hide personal details (times are in the recording)
            chain.append(f"{pre}split[a{i}][b{i}];[b{i}]crop={w}:{h}:{x}:{y},boxblur=28:3[c{i}];"
                         f"[a{i}][c{i}]overlay={x}:{y}:enable='between(t,{t0},{t1})'[p{i}]"); pre = f"[p{i}]"
        # the phone's own status bar is cropped off; the frame draws a clean one
        chain.append(f"{pre}trim=start={ss}:duration={ln},setpts=PTS-STARTPTS,fps={FPS},crop=1080:2290:0:110,scale={cw}:{chh},{BRIGHT},"
                     f"tpad=stop_mode=clone:stop_duration=30[s]")
        chain.append(f"[0:v][s]overlay={fx + cx}:{fy + cy}[v0]")
        for i, (t0, t1) in enumerate(overlays):
            chain.append(f"[v{i}][{i + 2}:v]overlay={fx}:{fy}:enable='between(t,{t0:.2f},{t1:.2f})'[v{i + 1}]")
        chain.append(f"[v{len(overlays)}]format=yuv420p[v]")
        run(["-loop", "1", "-i", bgp, "-i", rec] + frames_in + ["-filter_complex", ";".join(chain),
             "-map", "[v]", "-frames:v", str(frames), "-r", str(FPS), "-c:v", "libx264", "-preset", "medium", "-crf", "18", out])
    print("scene", n, f"{dur:.1f}s")

if ONLY: raise SystemExit("rendered scenes " + ",".join(map(str, sorted(ONLY))) + " only")

# ---------- the voice track and subtitles ----------
sr = 48000
voice = np.zeros(int((total + 1) * sr), dtype=np.float32)
srt = []
def ts(x): h = int(x // 3600); m = int(x % 3600 // 60); s = x % 60; return f"{h:02d}:{m:02d}:{int(s):02d},{int(round((s % 1) * 1000)) % 1000:03d}"
def chunks(s, limit=84):
    """Subtitle-sized pieces: whole sentences, split at a comma when a sentence is too long for two short lines."""
    out = []
    for sent in re.split(r"(?<=[.?!])\s+", s):
        while len(sent) > limit:
            cut = sent.rfind(", ", 0, limit)
            if cut < 20: cut = sent.rfind(" ", 0, limit)
            out.append(sent[:cut + 1].strip()); sent = sent[cut + 1:].strip()
        if sent: out.append(sent)
    return out
for (n, kind, what), a in zip(SCENES, starts):
    w = wave.open(os.path.join(V, "v2_voice", f"{n}.wav")); x = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).astype(np.float32) / 32768
    st = a + LEAD + (0.4 if n in SECTION else 0)
    i0 = int(st * sr); voice[i0:i0 + len(x)] += x[: len(voice) - i0]
    parts = chunks(lines[str(n)]); L = len(x) / sr; tot = sum(len(p) for p in parts); t0 = st
    for p in parts:
        t1 = t0 + L * len(p) / tot
        srt.append(f"{len(srt) + 1}\n{ts(t0)} --> {ts(t1)}\n{p}\n"); t0 = t1
with wave.open(os.path.join(V, "v2_voice_track.wav"), "wb") as w:
    w.setnchannels(1); w.setsampwidth(2); w.setframerate(sr); w.writeframes((np.clip(voice, -1, 1) * 32767).astype(np.int16).tobytes())
open(os.path.splitext(sys.argv[1])[0] + ".srt", "w", encoding="utf-8").write("\n".join(srt))

# ---------- join the scenes: calm cross-fades, a dip to black between parts ----------
# Each scene is cut into its middle and the 0.6 s fade into the next scene is rendered as its own short clip; then
# everything is played end to end. (One xfade graph over all the scenes held minutes of frames in memory and stalled
# on this PC, even in groups.)
def transition(i):
    n = SCENES[i][0]
    return "fadeblack" if n in SECTION else "smoothleft" if SCENES[i][1] == "clip" and SCENES[i - 1][1] == "clip" else "fade"
JN = os.path.join(CL, "join"); os.makedirs(JN, exist_ok=True)
enc = ["-c:v", "libx264", "-preset", "fast", "-crf", "14", "-pix_fmt", "yuv420p", "-r", str(FPS)]
seq, last = [], len(clips) - 1
for k, c in enumerate(clips):
    L = (cuts[k] - starts[k]) + (0 if k == last else XF)
    head = XF if k > 0 else 0.0
    tail = XF if k < last else 0.0
    body = os.path.join(JN, f"body{k:02d}.mp4")
    run(["-i", c, "-vf", f"trim=start={head}:end={L - tail},setpts=PTS-STARTPTS"] + enc + [body]); seq.append(body)
    if k < last:
        tr = os.path.join(JN, f"fade{k:02d}.mp4")
        run(["-i", c, "-i", clips[k + 1], "-filter_complex",
             f"[0:v]trim=start={L - XF}:end={L},setpts=PTS-STARTPTS[a];[1:v]trim=start=0:end={XF},setpts=PTS-STARTPTS[b];"
             f"[a][b]xfade=transition={transition(k + 1)}:duration={XF}:offset=0[v]", "-map", "[v]"] + enc + [tr]); seq.append(tr)
lst = os.path.join(JN, "list.txt")
open(lst, "w").write("".join("file '" + os.path.basename(x) + "'\n" for x in seq))
# Picture first, then the voice copied in beside it. ffmpeg 9.1's default AAC coder hangs on this voice track (long
# stretches of digital silence between lines): it sat at 0.6 s for hours, so the voice uses the fast AAC coder.
picture = os.path.join(JN, "picture.mp4")
run(["-f", "concat", "-safe", "0", "-i", lst,
     "-vf", f"fade=t=in:st=0:d=1.0,fade=t=out:st={total - 2.5:.2f}:d=2.5,format=yuv420p",
     "-t", f"{total:.3f}", "-c:v", "libx264", "-preset", "medium", "-crf", "20", picture])
run(["-i", picture, "-i", os.path.join(V, "v2_voice_track.wav"), "-map", "0:v", "-map", "1:a", "-c:v", "copy",
     "-c:a", "aac", "-aac_coder", "fast", "-b:a", "192k", "-shortest", "-movflags", "+faststart", sys.argv[1]])
print("done", sys.argv[1], f"{total:.1f}s")
