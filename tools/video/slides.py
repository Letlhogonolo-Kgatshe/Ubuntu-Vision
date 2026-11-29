"""Renders the OpenVision presentation slides (1920x1080 PNG) from screenshots, mockups and project facts."""
import os, json
from PIL import Image, ImageDraw, ImageFont, ImageFilter

V = os.path.dirname(os.path.abspath(__file__))
REPO = r"C:\Users\tlhog\AndroidStudioProjects\OpenVisionAndroid"
MOCK = os.path.join(REPO, "docs", "mockups")
CAP = os.path.join(V, "cap")
OUT = os.path.join(V, "slides"); os.makedirs(OUT, exist_ok=True)
W, H = 1920, 1080
F = r"C:\Windows\Fonts"
def font(name, size): return ImageFont.truetype(os.path.join(F, name), size)
BOLD, SEMI, REG, LIGHT, MONO = "segoeuib.ttf", "seguisb.ttf", "segoeui.ttf", "segoeuil.ttf", "consola.ttf"

INK = (17, 24, 39); MUTED = (75, 85, 99); BLUE = (43, 108, 176); TILE = (214, 228, 245); BG = (246, 248, 251)
HUES = {"blue": (37, 99, 235), "purple": (124, 58, 237), "amber": (180, 83, 9), "red": (220, 38, 38),
        "teal": (15, 118, 110), "green": (21, 128, 61)}

def background(dark=False):
    base = (11, 18, 32) if dark else BG
    im = Image.new("RGB", (W, H), base); g = ImageDraw.Draw(im)
    if dark:
        g.ellipse((1250, -350, 2350, 650), fill=(30, 64, 120)); g.ellipse((-400, 650, 600, 1500), fill=(12, 60, 60))
    else:
        g.ellipse((1250, -350, 2350, 650), fill=(214, 228, 245)); g.ellipse((-400, 700, 600, 1500), fill=(220, 240, 234))
    return im.filter(ImageFilter.GaussianBlur(170))

def wrap(d, text, fnt, width):
    lines = []
    for para in text.split("\n"):
        words, cur = para.split(" "), ""
        for w in words:
            t = (cur + " " + w).strip()
            if d.textlength(t, font=fnt) <= width: cur = t
            else: lines.append(cur); cur = w
        lines.append(cur)
    return lines

def text_block(d, xy, text, fnt, fill, width, gap=10):
    x, y = xy
    for line in wrap(d, text, fnt, width):
        d.text((x, y), line, font=fnt, fill=fill); y += fnt.size + gap
    return y

def phone(path, height=860, crop_top=110):
    """A screenshot in a rounded phone frame, status bar cropped (hides notifications and music)."""
    s = Image.open(path).convert("RGB")
    s = s.crop((0, crop_top, s.width, s.height - 40))
    h = height - 36; w = int(s.width * h / s.height)
    s = s.resize((w, h), Image.LANCZOS)
    fw, fh = w + 36, height
    frame = Image.new("RGBA", (fw + 60, fh + 60), (0, 0, 0, 0))
    sh = Image.new("RGBA", frame.size, (0, 0, 0, 0)); ImageDraw.Draw(sh).rounded_rectangle((30, 42, 30 + fw, 42 + fh), 58, fill=(0, 0, 0, 90))
    frame = Image.alpha_composite(frame, sh.filter(ImageFilter.GaussianBlur(18)))
    fd = ImageDraw.Draw(frame)
    fd.rounded_rectangle((30, 30, 30 + fw, 30 + fh), 58, fill=(20, 22, 28))
    mask = Image.new("L", (w, h), 0); ImageDraw.Draw(mask).rounded_rectangle((0, 0, w, h), 42, fill=255)
    frame.paste(s, (48, 48), mask)
    return frame

def header(d, kicker, title, dark=False, x=110, y=90, width=1700):
    if kicker:
        d.text((x, y), kicker.upper(), font=font(BOLD, 26), fill=(147, 197, 253) if dark else BLUE); y += 50
    y = text_block(d, (x, y), title, font(BOLD, 64), (255, 255, 255) if dark else INK, width, 6)
    return y

def bullets(d, x, y, items, width, size=34, dark=False):
    for it in items:
        hue = None
        if isinstance(it, tuple): hue, it = it
        c = HUES.get(hue, BLUE)
        d.ellipse((x, y + 14, x + 16, y + 30), fill=c)
        y = text_block(d, (x + 36, y), it, font(REG, size), (226, 232, 240) if dark else MUTED, width - 36, 6) + 18
    return y

def fit(path, box_w, box_h, radius=24):
    im = Image.open(path).convert("RGB")
    r = min(box_w / im.width, box_h / im.height)
    im = im.resize((int(im.width * r), int(im.height * r)), Image.LANCZOS)
    m = Image.new("L", im.size, 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, *im.size), radius, fill=255)
    return im, m

def icon(size):
    ic = Image.open(os.path.join(os.path.dirname(V), "icon-512-square.png")).convert("RGBA").resize((size, size), Image.LANCZOS)
    m = Image.new("L", (size, size), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, size - 1, size - 1), int(size * 0.225), fill=255)
    ic.putalpha(m); return ic

def save(im, n): im.convert("RGB").save(os.path.join(OUT, f"{n:02d}.png"))

slides = []

# 1 Title
def s_title(n):
    im = background(True); d = ImageDraw.Draw(im)
    ic = icon(170); im.paste(ic, (112, 110), ic)
    d.text((110, 300), "Ubuntu Vision", font=font(BOLD, 140), fill=(255, 255, 255))
    text_block(d, (116, 500), "An AI assistant for smart glasses and the phone,\nbuilt for South Africa", font(LIGHT, 54), (203, 213, 225), 1100, 12)
    d.text((116, 720), "Android · Kotlin and Jetpack Compose · version 0.11 and beyond", font=font(REG, 32), fill=(148, 163, 184))
    p = phone(os.path.join(CAP, "home.png"), 900); im.paste(p, (1340, 70), p)
    save(im, n)
slides.append(s_title)

# 2 Who it's for
def s_who(n):
    im = background(); d = ImageDraw.Draw(im)
    y = header(d, "The idea", "See, read, remember and talk, hands free", width=1150)
    bullets(d, 110, y + 30, [
        ("blue", "Describes what the camera sees and reads letters, labels and menus word for word"),
        ("purple", "Speaks and translates all 11 official South African languages, even offline"),
        ("green", "Counts rand notes and coins, keeps a running trolley total, logs meals"),
        ("red", "SOS by voice with a 5-second countdown, and \u201cshare my trip\u201d for taxi rides"),
        ("teal", "Built first for blind and low-vision people, older adults and busy everyday life"),
    ], 1050)
    p = phone(os.path.join(CAP, "commands.png"), 860); im.paste(p, (1350, 110), p)
    save(im, n)
slides.append(s_who)

# 3 Timeline
def s_timeline(n):
    im = background(); d = ImageDraw.Draw(im)
    header(d, "How it was built", "From a Meta sample to a full app in four days")
    steps = [("26 Nov", "Start", "Meta's VisionClaw camera sample: backend choice, Gemini voice, history"),
             ("26 Nov", "0.7", "Phone tools: timers, reminders, calendar, notes, memory"),
             ("27 Nov", "0.8 to 0.10", "Languages offline, interpreter, SOS, meals, natural voices"),
             ("28 Nov", "0.11", "Offline brain (Gemma), new Home, Plan, Timer, Meals, welcome tour"),
             ("29 Nov", "Now", "Renamed Ubuntu Vision, new icon, Settings polished, voice tools combined")]
    x0, x1, yl = 150, 1770, 560
    d.line((x0, yl, x1, yl), fill=(148, 163, 184), width=6)
    step = (x1 - x0) / (len(steps) - 1)
    for i, (date, ver, txt) in enumerate(steps):
        x = int(x0 + i * step)
        d.ellipse((x - 26, yl - 26, x + 26, yl + 26), fill=BLUE if i < len(steps) - 1 else (21, 128, 61), outline=(255, 255, 255), width=6)
        d.text((x, yl - 120), ver, font=font(BOLD, 44), fill=INK, anchor="mm")
        d.text((x, yl - 70), date, font=font(SEMI, 28), fill=MUTED, anchor="mm")
        lines = wrap(d, txt, font(REG, 27), 300)
        for k, l in enumerate(lines): d.text((x, yl + 70 + k * 36), l, font=font(REG, 27), fill=MUTED, anchor="mm")
    d.text((W // 2, 950), "246 commits · 6 releases · every change built, tested and checked on a Galaxy S21",
           font=font(SEMI, 32), fill=BLUE, anchor="mm")
    save(im, n)
slides.append(s_timeline)

# 4-6 Design process boards
def board(kicker, title, paths, note):
    def s(n):
        im = background().convert("RGBA"); d = ImageDraw.Draw(im)
        y = header(d, kicker, title)
        top = y + 40; avail_h = 1000 - top - 60; gap = 36
        ims = [Image.open(p).convert("RGB") for p in paths]
        h = avail_h
        total = sum(int(i.width * h / i.height) for i in ims) + gap * (len(ims) - 1)
        if total > 1760:
            h = int(h * (1760 - gap * (len(ims) - 1)) / (total - gap * (len(ims) - 1))); total = sum(int(i.width * h / i.height) for i in ims) + gap * (len(ims) - 1)
        x = (W - total) // 2
        for i in ims:
            w = int(i.width * h / i.height); r = i.resize((w, h), Image.LANCZOS)
            sh = Image.new("RGBA", (W, H), (0, 0, 0, 0)); ImageDraw.Draw(sh).rounded_rectangle((x, top + 12, x + w, top + h + 12), 28, fill=(0, 0, 0, 70))
            im = Image.alpha_composite(im, sh.filter(ImageFilter.GaussianBlur(14)))
            m = Image.new("L", (w, h), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, w, h), 28, fill=255)
            im.paste(r, (x, top), m); x += w + gap
        d = ImageDraw.Draw(im)
        d.text((W // 2, 1030), note, font=font(REG, 30), fill=MUTED, anchor="mm")
        save(im, n)
    return s
M = lambda *p: os.path.join(MOCK, *p)
slides.append(board("Design, step 1", "Five directions for the Home screen",
    [M("1-directions", f) for f in ["1-mockup-home-calm-glass-camera-first-CHOSEN.png", "2-mockup-home-conversation-first.png", "3-mockup-home-assistive-high-contrast.png", "4-mockup-home-glanceable-dashboard-CHOSEN.png", "5-mockup-home-mzansi-south-african-style.png"]],
    "Mocked up first, then chosen: calm camera-first and a glanceable dashboard"))
slides.append(board("Design, step 2", "Every screen drawn before it was built, dark and light",
    [M("2-full-app-dark", "03-mockup-dark-home-dashboard.png"), M("2-full-app-dark", "04-mockup-dark-camera-live-view.png"), M("2-full-app-dark", "05-mockup-dark-interpreter-two-way-conversation.png"), M("3-full-app-light", "06-mockup-light-languages-translate.png"), M("3-full-app-light", "10-mockup-light-settings-menu.png")],
    "Welcome, pairing, camera, interpreter, languages, history, memories and all of Settings"))
slides.append(board("Design, step 3", "Iterations: new ideas for Home, Meals, Timer, Plan and colours",
    [M("4-v2-ideas", f) for f in ["1-mockup-home-whoop-oura-style-with-calories.png", "2-mockup-meals-today-calories-and-macros.png", "4-mockup-timer-opal-style-digital-display.png", "5-mockup-plan-calendar-timeline-structured-style.png", "6-mockup-appearance-colour-pairs.png"]],
    "Each idea was approved on the canvas before any code changed"))
slides.append(board("On the phone", "Real screenshots from the Galaxy S21, in the order they were built",
    [M("5-app-on-s21", f) for f in ["02-s21-screenshot-home-first-version.png", "03-s21-screenshot-camera-read-tile-and-try-saying-chips.png", "07-s21-screenshot-interpreter-restyled.png", "10-s21-screenshot-home-v2-whoop-style.png", "13-s21-screenshot-meals-v2.png"]],
    "Built, installed and checked on a real phone after every change"))

# Phone feature slides
def feature(kicker, title, items, shots, dark=False):
    def s(n):
        im = background(dark); d = ImageDraw.Draw(im)
        x = W - 70 - len(shots) * 430
        tw = x - 110 - 40
        y = header(d, kicker, title, dark, width=tw)
        bullets(d, 110, y + 30, items, tw, 32, dark)
        x = W - 70 - len(shots) * 430
        for i, sh in enumerate(shots):
            p = phone(os.path.join(CAP, sh), 880)
            im.paste(p, (x + i * 430, 120 + (i % 2) * 20), p)
        save(im, n)
    return s
slides.append(feature("The app today", "Home: your glasses, your last question, your day",
    [("blue", "One big button to ask with the phone camera, or say \u201cOk Vision\u201d"),
     ("teal", "Pick up where you left off: continue or hear the last answer again"),
     ("green", "Device health and your latest note at a glance")], ["home.png"]))
slides.append("CLIP")  # the live tab tour goes here
slides.append(feature("Plan your day", "Plan, timers and a grocery trolley",
    [("amber", "A month calendar with the day in a pull-up sheet"),
     ("amber", "Timers count down on screen and can speak when they end"),
     ("green", "The trolley keeps a running total in rand against a budget")], ["plan.png", "trolley.png"]))
slides.append(feature("Eleven languages", "Translate and interpret, even with no signal",
    [("purple", "NLLB-200 offline translation for South Africa's official languages"),
     ("purple", "A live interpreter: take turns, or listen with captions"),
     ("teal", "9 of 11 languages downloaded on this phone, 524 MB")], ["languages.png"]))
slides.append(feature("Settings", "Grouped, colour-coded and easy to scan",
    [("blue", "Small-caps groups over rounded cards"),
     ("purple", "Accessibility: profiles, text size, contrast, captions and tones"),
     ("red", "Safety and privacy: SOS contact, app lock, known faces, backup"),
     ("teal", "Your things: history, memory, meetings, photos, documents")], ["more.png", "theme.png"]))
slides.append(feature("Works offline", "An offline brain and a data saver for load-shedding days",
    [("teal", "Gemma 4 runs on the phone: short spoken answers with no internet"),
     ("teal", "Natural voices (Sarah, Adam, Michael) work offline"),
     ("amber", "Data saver: lower video quality on mobile data, or always")], ["offline.png"]))

# Under the hood: stats
def s_stats(n):
    im = background(True); d = ImageDraw.Draw(im)
    header(d, "Under the hood", "Five AI choices, one app", True)
    cards = [("25 300", "lines of Kotlin"), ("138", "source files"), ("206", "unit tests, all passing"),
             ("23", "voice tools for the AI"), ("5", "AI backends"), ("11", "languages")]
    for i, (big, small) in enumerate(cards):
        cx = 110 + (i % 3) * 580; cy = 300 + (i // 3) * 250
        d.rounded_rectangle((cx, cy, cx + 540, cy + 210), 30, fill=(30, 41, 59))
        d.text((cx + 40, cy + 30), big, font=font(BOLD, 84), fill=(147, 197, 253))
        d.text((cx + 44, cy + 140), small, font=font(REG, 32), fill=(203, 213, 225))
    d.text((110, 860), "Gemini Live  ·  Claude  ·  OpenAI  ·  Offline brain (Gemma)  ·  OpenClaw gateway",
           font=font(SEMI, 36), fill=(255, 255, 255))
    d.text((110, 920), "Kotlin · Jetpack Compose · Meta Wearables DAT SDK · ML Kit · NLLB-200 · Gemini Live API",
           font=font(REG, 30), fill=(148, 163, 184))
    save(im, n)
slides.append(s_stats)

# Code slide
def s_code(n):
    im = background(True); d = ImageDraw.Draw(im)
    y = header(d, "In the code", "Fewer tools, same behaviour", True, width=760)
    bullets(d, 110, y + 30, [
        ("blue", "31 voice tools combined into 23, so the AI picks the right one more often"),
        ("teal", "Each combined tool routes by kind to the original tool"),
        ("red", "Safety checks still run by the original tool's name"),
    ], 720, 32, True)
    code = '''val TimeTools by lazy {
  CombinedTool("timer_or_reminder",
    "Timers and reminders",
    listOf(
      "timer"    to TimerTool,
      "pomodoro" to PomodoroTool,
      "reminder" to ReminderTool,
      "place"    to LocationNudgeTool))
}

// guards, the log and cards use the
// routed tool's name
val routed = (tool as? CombinedTool)
    ?.routedName(args) ?: name'''
    d.rounded_rectangle((900, 150, 1830, 960), 28, fill=(15, 23, 42))
    for i, c in enumerate([(239, 68, 68), (234, 179, 8), (34, 197, 94)]): d.ellipse((940 + i * 38, 184, 962 + i * 38, 206), fill=c)
    yy = 250
    for line in code.split("\n"):
        col = (148, 163, 184) if line.strip().startswith("//") else (226, 232, 240)
        if '"' in line and not line.strip().startswith("//"): col = (134, 239, 172)
        if line.strip().startswith(("val", "CombinedTool", "listOf", "}")): col = (147, 197, 253)
        d.text((950, yy), line, font=font(MONO, 30), fill=col); yy += 44
    save(im, n)
slides.append(s_code)

# Quality slide
def s_quality(n):
    im = background(); d = ImageDraw.Draw(im)
    y = header(d, "How it's checked", "Built, tested and tried on a real phone, every time", width=1700)
    cols = [("Mockup first", "Every new screen is drawn on the design canvas and approved before it's built.", "blue"),
            ("Build and test", "206 unit tests run with every build; the release code compiles too.", "teal"),
            ("On the S21", "Installed and checked on a Galaxy S21, with screenshots, before each commit.", "green"),
            ("Privacy", "Keys stay on the phone; screenshots hide personal details.", "red")]
    for i, (t, body, hue) in enumerate(cols):
        x = 110 + i * 435
        d.rounded_rectangle((x, 330, x + 400, 830), 30, fill=(255, 255, 255))
        d.rectangle((x, 330, x + 400, 344), fill=HUES[hue])
        d.text((x + 34, 390), t, font=font(BOLD, 40), fill=INK)
        text_block(d, (x + 34, 470), body, font(REG, 30), MUTED, 340, 8)
    save(im, n)
slides.append(s_quality)

# What's next
def s_next(n):
    im = background(); d = ImageDraw.Draw(im)
    y = header(d, "What's next", "From the phone to the glasses and the Play Store", width=1150)
    bullets(d, 110, y + 30, [
        ("blue", "Test with the Meta glasses: audio routing, auto-reconnect, sharper frames"),
        ("teal", "Release signing key, privacy policy online, store listing and screenshots"),
        ("purple", "One translation model for all ten languages, plus Tshivenda"),
        ("amber", "A closed test with real users, then the first public release"),
    ], 1100)
    p = phone(os.path.join(CAP, "more2.png"), 860); im.paste(p, (1350, 110), p)
    save(im, n)
slides.append(s_next)

# End card
def s_end(n):
    im = background(True); d = ImageDraw.Draw(im)
    ic = icon(300); im.paste(ic, (W // 2 - 150, 120), ic)
    d.text((W // 2, 540), "Ubuntu Vision", font=font(BOLD, 130), fill=(255, 255, 255), anchor="mm")
    d.text((W // 2, 665), "Say \u201cOk Vision\u201d", font=font(LIGHT, 60), fill=(147, 197, 253), anchor="mm")
    d.text((W // 2, 780), "Android · MIT licence · made in South Africa", font=font(REG, 34), fill=(148, 163, 184), anchor="mm")
    save(im, n)
slides.append(s_end)

order = []
n = 1
for s in slides:
    if s == "CLIP":
        # background for the live clip
        im = background(); d = ImageDraw.Draw(im)
        y = header(d, "Moving around", "Four tabs and a round talk button", width=1000)
        bullets(d, 110, y + 30, [("blue", "Home, Plan, Languages and More"), ("amber", "The talk button is always one tap away"),
                                 ("teal", "Back always goes back, never closes the app")], 1000)
        im.save(os.path.join(OUT, f"{n:02d}.png")); order.append({"n": n, "clip": True}); n += 1
        continue
    s(n); order.append({"n": n, "clip": False}); n += 1
json.dump(order, open(os.path.join(V, "order.json"), "w"))
print(n - 1, "slides")
