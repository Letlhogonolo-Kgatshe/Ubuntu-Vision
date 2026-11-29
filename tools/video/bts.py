"""Ubuntu Vision: behind the scenes. Renders every scene (1920x1080) and writes the scene plan (bars per scene)."""
import json, os
from PIL import Image, ImageDraw, ImageFont, ImageFilter

V = os.path.dirname(os.path.abspath(__file__))
SC = os.path.join(os.path.dirname(os.path.dirname(V)), "scratch")
REPO = r"C:\Users\tlhog\AndroidStudioProjects\OpenVisionAndroid"
MOCK = os.path.join(REPO, "docs", "mockups")
CAP = os.path.join(V, "cap")
OUT = os.path.join(V, "bts"); os.makedirs(OUT, exist_ok=True)
W, H = 1920, 1080
F = r"C:\Windows\Fonts"
def font(name, size): return ImageFont.truetype(os.path.join(F, name), size)
BOLD, SEMI, REG, LIGHT, MONO, ITAL = "segoeuib.ttf", "seguisb.ttf", "segoeui.ttf", "segoeuil.ttf", "consola.ttf", "segoeuii.ttf"
INK = (17, 24, 39); MUTED = (75, 85, 99); BLUE = (43, 108, 176); BG = (246, 248, 251)
HUE = {"blue": (37, 99, 235), "purple": (124, 58, 237), "amber": (180, 83, 9), "red": (220, 38, 38),
       "teal": (15, 118, 110), "green": (21, 128, 61), "orange": (234, 120, 70)}
LIGHTHUE = {"blue": (219, 234, 254), "purple": (237, 233, 254), "amber": (254, 243, 199), "red": (254, 226, 226),
            "teal": (204, 251, 241), "green": (220, 252, 231), "orange": (255, 237, 213)}

def M(*p): return os.path.join(MOCK, *p)
def S(n): return os.path.join(SC, n + ".png")
def C(n): return os.path.join(CAP, n + ".png")

def background(dark=False, tint=None):
    base = (11, 18, 32) if dark else BG
    im = Image.new("RGB", (W, H), base); g = ImageDraw.Draw(im)
    a = (30, 64, 120) if dark else (214, 228, 245); b = (12, 60, 60) if dark else (220, 240, 234)
    if tint: a = LIGHTHUE[tint] if not dark else tuple(int(c * 0.35) for c in HUE[tint])
    g.ellipse((1250, -350, 2350, 650), fill=a); g.ellipse((-400, 700, 600, 1500), fill=b)
    return im.filter(ImageFilter.GaussianBlur(170))

def wrap(d, text, fnt, width):
    lines = []
    for para in text.split("\n"):
        cur = ""
        for w in para.split(" "):
            t = (cur + " " + w).strip()
            if d.textlength(t, font=fnt) <= width: cur = t
            else: lines.append(cur); cur = w
        lines.append(cur)
    return lines

def text_block(d, xy, text, fnt, fill, width, gap=10, anchor=None):
    x, y = xy
    for line in wrap(d, text, fnt, width):
        if anchor == "c": d.text((x, y), line, font=fnt, fill=fill, anchor="ma")
        else: d.text((x, y), line, font=fnt, fill=fill)
        y += fnt.size + gap
    return y

def header(d, kicker, title, dark=False, x=110, y=90, width=1700, size=60):
    if kicker:
        y = text_block(d, (x, y), kicker.upper(), font(BOLD, 26), (147, 197, 253) if dark else BLUE, width, 6) + 14
    return text_block(d, (x, y), title, font(BOLD, size), (255, 255, 255) if dark else INK, width, 6)

def bullets(d, x, y, items, width, size=32, dark=False):
    for hue, it in items:
        d.ellipse((x, y + 13, x + 16, y + 29), fill=HUE.get(hue, BLUE))
        y = text_block(d, (x + 36, y), it, font(REG, size), (226, 232, 240) if dark else MUTED, width - 36, 6) + 16
    return y

def phone(path, height=860, crop_top=110, crop=None):
    s = Image.open(path).convert("RGB")
    s = s.crop(crop) if crop else s.crop((0, crop_top, s.width, s.height - 40))
    h = height - 36; w = int(s.width * h / s.height)
    s = s.resize((w, h), Image.LANCZOS)
    fw, fh = w + 36, height
    fr = Image.new("RGBA", (fw + 60, fh + 60), (0, 0, 0, 0))
    sh = Image.new("RGBA", fr.size, (0, 0, 0, 0)); ImageDraw.Draw(sh).rounded_rectangle((30, 42, 30 + fw, 42 + fh), 58, fill=(0, 0, 0, 90))
    fr = Image.alpha_composite(fr, sh.filter(ImageFilter.GaussianBlur(18)))
    ImageDraw.Draw(fr).rounded_rectangle((30, 30, 30 + fw, 30 + fh), 58, fill=(20, 22, 28))
    m = Image.new("L", (w, h), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, w, h), 42, fill=255)
    fr.paste(s, (48, 48), m)
    return fr

def paste_row(im, paths, top, h, gap=36, maxw=1760, kind="img", crop_top=110):
    """A row of images (mockups) or phones, centred."""
    ims = []
    for p in paths:
        if kind == "phone": ims.append(phone(p, h, crop_top))
        else: ims.append(Image.open(p).convert("RGB"))
    if kind == "img":
        total = sum(int(i.width * h / i.height) for i in ims) + gap * (len(ims) - 1)
        if total > maxw:
            h = int(h * (maxw - gap * (len(ims) - 1)) / (total - gap * (len(ims) - 1)))
            total = sum(int(i.width * h / i.height) for i in ims) + gap * (len(ims) - 1)
        x = (W - total) // 2
        for i in ims:
            w = int(i.width * h / i.height); r = i.resize((w, h), Image.LANCZOS)
            sh = Image.new("RGBA", (W, H), (0, 0, 0, 0)); ImageDraw.Draw(sh).rounded_rectangle((x, top + 12, x + w, top + h + 12), 26, fill=(0, 0, 0, 70))
            im = Image.alpha_composite(im.convert("RGBA"), sh.filter(ImageFilter.GaussianBlur(14)))
            m = Image.new("L", (w, h), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, w, h), 26, fill=255)
            im.paste(r, (x, top), m); x += w + gap
        return im
    total = sum(i.width for i in ims) - 60 * (len(ims) - 1) + gap * (len(ims) - 1)
    if total > maxw:
        return paste_row(im, paths, top, int(h * maxw / total) - 10, gap, maxw, kind, crop_top)
    x = (W - total) // 2 - 30
    im = im.convert("RGBA")
    for i in ims:
        im.paste(i, (x, top - 30), i); x += i.width - 60 + gap
    return im

def icon(size):
    ic = Image.open(os.path.join(os.path.dirname(V), "icon-512-square.png")).convert("RGBA").resize((size, size), Image.LANCZOS)
    m = Image.new("L", (size, size), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, size - 1, size - 1), int(size * 0.225), fill=255)
    ic.putalpha(m); return ic

scenes = []  # (bars, render function)
def scene(bars):
    def deco(fn): scenes.append((bars, fn)); return fn
    return deco

def save(im, n): im.convert("RGB").save(os.path.join(OUT, f"{n:02d}.png"))

# ---------- generic scene makers ----------
def chapter(num, title, when, hue, line):
    def r(n):
        im = background(True, hue); d = ImageDraw.Draw(im)
        d.text((110, 300), f"CHAPTER {num}", font=font(BOLD, 34), fill=HUE[hue])
        d.text((106, 350), title, font=font(BOLD, 110), fill=(255, 255, 255))
        d.text((112, 500), when, font=font(SEMI, 40), fill=(148, 163, 184))
        text_block(d, (112, 600), line, font(LIGHT, 44), (203, 213, 225), 1300, 10)
        d.rectangle((110, 280, 230, 288), fill=HUE[hue])
        save(im, n)
    return r

def quote(when, text, after, hue="blue", shot=None, mock=None, crop_top=110):
    """The owner's words (lightly tidied) and what came of them, with an optional screen."""
    def r(n):
        im = background(tint=hue).convert("RGBA"); d = ImageDraw.Draw(im)
        tw = 1100 if (shot or mock) else 1700
        big = not (shot or mock)
        qf = font(SEMI, 76 if big else 54)
        top = 120
        if big:
            hq = len(wrap(d, text, qf, tw - 80)) * (qf.size + 14) + 60 + len(wrap(d, after, font(REG, 38), tw)) * 48
            top = max(110, (H - hq) // 2 - 80)
        d.text((110, top), "THE OWNER, " + when.upper(), font=font(BOLD, 26), fill=HUE[hue])
        d.text((96, top + 30), "\u201c", font=font(BOLD, 160), fill=HUE[hue])
        y = text_block(d, (190, top + 80), text, qf, INK, tw - 80, 14)
        d.rectangle((110, y + 30, 170, y + 36), fill=HUE[hue])
        text_block(d, (110, y + 70), after, font(REG, 38 if big else 34), MUTED, tw, 10)
        if shot:
            p = phone(shot, 880, crop_top); im.paste(p, (W - p.width - 60, 110), p)
        if mock:
            img = Image.open(mock).convert("RGB"); h = 860; w = int(img.width * h / img.height)
            if w > 620: w = 620; h = int(img.height * w / img.width)
            img = img.resize((w, h), Image.LANCZOS)
            m = Image.new("L", (w, h), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, w, h), 26, fill=255)
            im.paste(img, (W - w - 110, (H - h) // 2), m)
        save(im, n)
    return r

def board(kicker, title, paths, note, kind="img", h=None, crop_top=110):
    def r(n):
        im = background().convert("RGBA"); d = ImageDraw.Draw(im)
        y = header(d, kicker, title)
        top = y + 40
        im = paste_row(im, paths, top, h or (1000 - top - 60), kind=kind, crop_top=crop_top)
        ImageDraw.Draw(im).text((W // 2, 1032), note, font=font(REG, 30), fill=MUTED, anchor="mm")
        save(im, n)
    return r

def cards(kicker, title, items, dark=False, cols=None):
    def r(n):
        im = background(dark); d = ImageDraw.Draw(im)
        y = header(d, kicker, title, dark)
        k = cols or len(items); cw = (1700 - (k - 1) * 30) // k
        rows = (len(items) + k - 1) // k; ch = min(520, (960 - y - 40 - (rows - 1) * 30) // rows)
        for i, (t, body, hue) in enumerate(items):
            x = 110 + (i % k) * (cw + 30); yy = y + 50 + (i // k) * (ch + 30)
            d.rounded_rectangle((x, yy, x + cw, yy + ch), 28, fill=(30, 41, 59) if dark else (255, 255, 255))
            d.rounded_rectangle((x, yy, x + cw, yy + 12), 6, fill=HUE[hue])
            ty = text_block(d, (x + 30, yy + 40), t, font(BOLD, 36), (255, 255, 255) if dark else INK, cw - 60, 6)
            text_block(d, (x + 30, ty + 14), body, font(REG, 28), (203, 213, 225) if dark else MUTED, cw - 60, 8)
        save(im, n)
    return r

def phones(kicker, title, items, shots, crop_top=110, dark=False):
    def r(n):
        im = background(dark).convert("RGBA"); d = ImageDraw.Draw(im)
        x0 = W - 70 - len(shots) * 430
        y = header(d, kicker, title, dark, width=x0 - 150)
        bullets(d, 110, y + 30, items, x0 - 150, 32, dark)
        for i, s in enumerate(shots):
            p = phone(s, 880, crop_top); im.paste(p, (x0 + i * 430, 110 + (i % 2) * 20), p)
        save(im, n)
    return r

def before_after(kicker, title, left, right, llabel, rlabel, crop_l=None, crop_r=None, phone_h=820):
    def r(n):
        im = background().convert("RGBA"); d = ImageDraw.Draw(im)
        header(d, kicker, title, width=760)
        for i, (p, lab, cr) in enumerate([(left, llabel, crop_l), (right, rlabel, crop_r)]):
            ph = phone(p, phone_h, crop=cr) if cr else phone(p, phone_h)
            x = 960 + i * 470
            im.paste(ph, (x - 40, 170), ph)
            d.rounded_rectangle((x, 100, x + 140, 146), 23, fill=(220, 38, 38) if i == 0 else (21, 128, 61))
            d.text((x + 70, 123), lab, font=font(BOLD, 26), fill=(255, 255, 255), anchor="mm")
        save(im, n)
    return r

# ---------- the story ----------
@scene(2)
def s_title(n):
    im = background(True); d = ImageDraw.Draw(im)
    ic = icon(220); im.paste(ic, (W // 2 - 110, 170), ic)
    d.text((W // 2, 500), "Ubuntu Vision", font=font(BOLD, 130), fill=(255, 255, 255), anchor="mm")
    d.text((W // 2, 620), "Behind the scenes", font=font(LIGHT, 64), fill=(147, 197, 253), anchor="mm")
    d.text((W // 2, 730), "How an AI assistant for glasses and phones came together in four days", font=font(REG, 34), fill=(148, 163, 184), anchor="mm")
    save(im, n)

@scene(2)
def s_error(n):
    im = background(True); d = ImageDraw.Draw(im)
    d.text((110, 120), "25 NOVEMBER 2026, 22:01", font=font(BOLD, 28), fill=(147, 197, 253))
    d.text((110, 170), "It started with an error message", font=font(BOLD, 66), fill=(255, 255, 255))
    d.rounded_rectangle((110, 320, 1810, 760), 26, fill=(15, 23, 42))
    for i, c in enumerate([(239, 68, 68), (234, 179, 8), (34, 197, 94)]): d.ellipse((150 + i * 38, 352, 172 + i * 38, 374), fill=c)
    lines = ["> ./gradlew assembleDebug", "", "Value '/Applications/Android Studio.app/Contents/jbr/Contents/Home'",
             "given for org.gradle.java.home Gradle property is invalid", "(Java home supplied is invalid)", "", "BUILD FAILED"]
    for i, l in enumerate(lines):
        d.text((160, 420 + i * 44), l, font=font(MONO, 32), fill=(248, 113, 113) if "FAILED" in l else (226, 232, 240))
    text_block(d, (110, 820), "A Mac path in a Windows project. Fixed in a minute, and the first build of what would become Ubuntu Vision ran.", font(REG, 34), (203, 213, 225), 1700)
    save(im, n)

scene(2)(quote("25 Nov, 22:10", "People had some cool add-ons for their Meta Gen 3 glasses. Where did they find them? What is worth adding?",
               "The search turned up VisionClaw, Meta's camera sample for Android, and OpenVision, an iOS assistant for the glasses.", "blue"))
scene(2)(quote("25 Nov, 22:16", "Can you adapt OpenVision for Android so I have the same features?",
               "That one line became the plan: rebuild the iOS assistant on Android, in Kotlin, on top of Meta's sample.", "blue"))

# Chapter 1
scene(2)(chapter(1, "The foundation", "25 to 26 November", "blue", "A camera sample becomes a voice assistant with a memory, five AI choices and eleven languages."))

@scene(2)
def s_lineage(n):
    im = background(); d = ImageDraw.Draw(im)
    header(d, "Where it came from", "Three projects, one app")
    boxes = [("VisionClaw", "Meta's Android camera sample: glasses stream and Gemini", "blue"),
             ("OpenVision", "The iOS assistant: the feature list to match", "purple"),
             ("Ubuntu Vision", "Android, rebuilt and extended for South Africa", "orange")]
    for i, (t, b, h) in enumerate(boxes):
        x = 110 + i * 600; y = 400
        d.rounded_rectangle((x, y, x + 500, y + 300), 30, fill=(255, 255, 255))
        d.rounded_rectangle((x, y, x + 500, y + 14), 7, fill=HUE[h])
        d.text((x + 36, y + 50), t, font=font(BOLD, 48), fill=INK)
        text_block(d, (x + 36, y + 130), b, font(REG, 30), MUTED, 430, 8)
        if i < 2:
            ax = x + 520; d.line((ax, y + 150, ax + 60, y + 150), fill=(148, 163, 184), width=8)
            d.polygon([(ax + 60, y + 130), (ax + 84, y + 150), (ax + 60, y + 170)], fill=(148, 163, 184))
    ic = icon(110); im.paste(ic, (1710 - 20, 250), ic)
    d.text((W // 2, 830), "Base commit: VisionClaw Android sample at 675a0bf, 26 Nov 01:09", font=font(SEMI, 30), fill=BLUE, anchor="mm")
    save(im, n)

scene(2)(cards("Phases 1 to 4, the first night", "Built in phases, tested on the phone between each",
    [("Phase 1", "Choose your AI, Gemini's voice, a voice orb, conversation history, the new name", "blue"),
     ("Phase 2", "Phone tools: timers, reminders, calendar, notes, clipboard", "teal"),
     ("Phase 3", "Long-term memory shared by every AI", "purple"),
     ("Phase 4", "Translation, the live interpreter and SOS", "red")], cols=4))

scene(2)(quote("26 Nov, 01:23", "Can I add Claude?",
               "Claude joined as its own choice with Anthropic's official SDK. Today there are five: Gemini Live, Claude, OpenAI, the offline brain and an OpenClaw gateway.", "purple"))

@scene(2)
def s_languages(n):
    im = background(tint="purple"); d = ImageDraw.Draw(im)
    y = header(d, "Eleven languages", "\u201cStart with NLLB, and fill the gaps with OPUS-MT\u201d", width=1700, size=54)
    langs = ["English", "isiZulu", "isiXhosa", "Afrikaans", "Sepedi", "Setswana", "Sesotho", "Xitsonga", "siSwati", "Tshivenda", "isiNdebele"]
    for i, l in enumerate(langs):
        x = 110 + (i % 4) * 430; yy = y + 70 + (i // 4) * 130
        d.rounded_rectangle((x, yy, x + 400, yy + 100), 50, fill=(255, 255, 255), outline=HUE["purple"], width=3)
        d.text((x + 200, yy + 50), l, font=font(SEMI, 38), fill=HUE["purple"], anchor="mm")
    text_block(d, (110, 900), "Meta's NLLB-200 runs on the phone, trimmed into an \u201cSA edition\u201d of 524 MB. Tshivenda came from a separate model until it could join.", font(REG, 32), MUTED, 1700)
    save(im, n)

scene(2)(cards("26 Nov, 02:12: \u201cthink creatively from a South African context\u201d", "Ideas from TikTok, X, Reddit and local reviews",
    [("Rand first", "Count notes and coins; a trolley total in rand", "green"),
     ("Patchy signal", "Offline packs and a data saver for rural areas and load-shedding", "teal"),
     ("Safety", "SOS by voice, and share my taxi trip with check-ins", "red"),
     ("Paperwork", "Explain a SARS letter, a bill or a school form simply", "amber")], cols=4))

scene(2)(quote("26 Nov, 02:24", "Add up the total of items as I add them to my physical cart.",
               "The grocery total arrived as a voice tool that night, and as its own Trolley screen two days later, with a budget and \u201cCheck my change\u201d.", "green", shot=S("trolley1")))

scene(2)(quote("26 Nov, 02:30", "Swiping from the edge should go back to the previous screen, not close the app.",
               "A small detail with a big effect: Back now always steps back one screen. The app only closes from Home.", "teal"))

scene(2)(quote("26 Nov, 02:38", "Add a theme for dark and light mode, as well as follow phone.",
               "Light, dark and follow-phone came first; later, nine colour pairs, then one clean three-way switch.", "purple", mock=M("4-v2-ideas", "6-mockup-appearance-colour-pairs.png")))

# Chapter 2
scene(2)(chapter(2, "Making it real", "26 November", "teal", "Branches, releases, a design canvas and the first round of testing on a Galaxy S21."))

@scene(2)
def s_branches(n):
    im = background(); d = ImageDraw.Draw(im)
    header(d, "26 Nov, 05:23: \u201cadd a developer branch so it won't trigger a release every time\u201d", "Develop for work, master for releases", size=52)
    y1, y2 = 470, 700
    d.line((160, y1, 1760, y1), fill=HUE["teal"], width=10); d.line((160, y2, 1760, y2), fill=HUE["blue"], width=10)
    d.text((160, y1 - 70), "develop", font=font(BOLD, 36), fill=HUE["teal"]); d.text((160, y2 + 30), "master", font=font(BOLD, 36), fill=HUE["blue"])
    for i in range(18):
        x = 220 + i * 85; d.ellipse((x - 14, y1 - 14, x + 14, y1 + 14), fill=(255, 255, 255), outline=HUE["teal"], width=6)
    for k, (x, v) in enumerate([(560, "0.7"), (900, "0.8"), (1150, "0.9"), (1400, "0.10"), (1680, "0.11")]):
        d.line((x, y1, x, y2), fill=(148, 163, 184), width=5)
        d.ellipse((x - 22, y2 - 22, x + 22, y2 + 22), fill=HUE["blue"])
        d.text((x, y2 + 60), v, font=font(BOLD, 34), fill=INK, anchor="mm")
    d.text((W // 2, 920), "Every push to develop builds and tests; a release PR to master builds the signed APK.", font=font(REG, 32), fill=MUTED, anchor="mm")
    save(im, n)

scene(2)(quote("26 Nov, 16:13", "Why is the camera quality very bad compared to its actual capability?",
               "Frames were sent small to save data. Now quality follows the connection: full quality on Wi-Fi, lighter on mobile data, your choice in Data saver.", "blue"))

scene(2)(quote("26 Nov, 16:34", "The text box does not move to show the latest text. It just cuts off.",
               "Captions now follow the newest words, the status pill got a Stop looking button, and Try-saying chips show what to ask.", "blue",
               mock=M("5-app-on-s21", "03-s21-screenshot-camera-read-tile-and-try-saying-chips.png")))

@scene(2)
def s_canvas(n):
    im = background(); d = ImageDraw.Draw(im)
    header(d, "26 Nov, 20:35: \u201crefine on canvas first\u201d", "Mockup first, build second", size=56)
    steps = [("Mock up", "Draw it on the design canvas", "purple"), ("Approve", "The owner says yes, or asks for tweaks", "amber"),
             ("Build", "Kotlin and Compose, with tests", "blue"), ("Check", "Install on the S21, screenshot, fix", "green")]
    for i, (t, b, h) in enumerate(steps):
        cx = 260 + i * 470; cy = 560
        d.ellipse((cx - 150, cy - 150, cx + 150, cy + 150), fill=LIGHTHUE[h], outline=HUE[h], width=6)
        d.text((cx, cy - 20), t, font=font(BOLD, 44), fill=HUE[h], anchor="mm")
        text_block(d, (cx, cy + 30), b, font(REG, 24), MUTED, 230, 4, anchor="c")
        if i < 3: d.polygon([(cx + 175, cy - 22), (cx + 215, cy), (cx + 175, cy + 22)], fill=(148, 163, 184))
    d.text((W // 2, 900), "Every new screen since then followed this loop.", font=font(REG, 32), fill=MUTED, anchor="mm")
    save(im, n)

scene(3)(board("Design, round 1", "Five directions for the Home screen",
    [M("1-directions", f) for f in ["1-mockup-home-calm-glass-camera-first-CHOSEN.png", "2-mockup-home-conversation-first.png", "3-mockup-home-assistive-high-contrast.png", "4-mockup-home-glanceable-dashboard-CHOSEN.png", "5-mockup-home-mzansi-south-african-style.png"]],
    "Two were chosen and combined: calm camera-first, and a glanceable dashboard"))
scene(3)(board("Design, round 2", "Every screen drawn before it was built: dark",
    [M("2-full-app-dark", f) for f in ["01-mockup-dark-welcome-first-run.png", "03-mockup-dark-home-dashboard.png", "04-mockup-dark-camera-live-view.png", "05-mockup-dark-interpreter-two-way-conversation.png", "09-mockup-dark-memories.png"]],
    "Welcome, Home, the camera, the interpreter and memories"))
scene(3)(board("Design, round 2", "...and light",
    [M("3-full-app-light", f) for f in ["06-mockup-light-languages-translate.png", "07-mockup-light-offline-language-models.png", "10-mockup-light-settings-menu.png", "11-mockup-light-settings-ai-and-voice.png", "14-mockup-light-settings-safety-and-privacy.png"]],
    "Languages, offline models and every page of Settings"))
scene(2)(quote("26 Nov, 22:02", "Create images for each version and screen. I wish to see the changes in each version. Save them to the repo.",
               "docs/mockups now holds 80 images in ten sets, each file named for what it shows: the design history of the app.", "purple",
               mock=M("5-app-on-s21-overview-real-app-screenshots-in-order.png")))

# Chapter 3
scene(2)(chapter(3, "A new look", "27 November: versions 0.8, 0.9 and 0.10", "purple", "Meals, Timer, Plan, natural voices, an offline brain, and a lot of things taken away."))
scene(3)(board("Version 0.8", "New ideas for Home, Meals, Timer, Plan and colours",
    [M("4-v2-ideas", f) for f in ["1-mockup-home-whoop-oura-style-with-calories.png", "2-mockup-meals-today-calories-and-macros.png", "3-mockup-scanned-meal-detail.png", "4-mockup-timer-opal-style-digital-display.png", "5-mockup-plan-calendar-timeline-structured-style.png"]],
    "Inspired by Whoop, Oura, Opal and Structured, rebuilt for this app"))
scene(3)(board("On the S21", "From the first Home to version 2",
    [M("5-app-on-s21", f) for f in ["01-s21-screenshot-welcome-first-run.png", "02-s21-screenshot-home-first-version.png", "08-s21-screenshot-home-accent-tinted-tiles.png", "10-s21-screenshot-home-v2-whoop-style.png", "11-s21-screenshot-plan-v2-calendar.png"]],
    "Real screenshots, in the order they were built"))
scene(3)(board("On the S21", "Timer, Meals, Languages and the interpreter",
    [M("5-app-on-s21", f) for f in ["12-s21-screenshot-timer-v2.png", "13-s21-screenshot-meals-v2.png", "04-s21-screenshot-languages-tab.png", "07-s21-screenshot-interpreter-restyled.png", "09-s21-screenshot-interpreter-take-turns-switch.png"]],
    "Each one installed and checked on the phone before the next"))
scene(2)(board("Version 0.9", "Natural voices: Sarah, Adam and Michael",
    [M("6-natural-voices", "01-mockup-ai-and-voice-settings-new-assistant-voice-row.png"), M("6-natural-voices", "02-mockup-pick-natural-voice-sarah-adam-michael.png")],
    "Kokoro voices that run on the phone, for every AI, with no internet"))
scene(2)(quote("27 Nov, 16:51", "Look into how we can make the app faster by looking at what can be removed.",
               "Unused WebRTC streaming, old Grok and Hermes code, sample-app leftovers: gone. Material icons everywhere, no emoji. A smaller, quicker app.", "amber"))
scene(2)(quote("27 Nov, 08:31", "Is Gemma on my device? How do I make the responses faster?",
               "The offline brain: Google's Gemma 4 running on the S21's graphics chip, answering short questions with no signal at all.", "teal",
               shot=S("s_ai2"), crop_top=110))
scene(2)(quote("27 Nov, 17:40", "Add the optional packs and the Data saver switch.",
               "Offline & data: one card per download, sizes shown, and a data saver for mobile data, always, or never.", "teal",
               mock=M("7-from-testing", "04-mockup-offline-and-data-saver-optional-packs.png")))
scene(2)(quote("27 Nov, 20:55", "Home tiles are redundant and add no value. Replace the dashboard with something better.",
               "Three new Home ideas were drawn. \u201cPick up where you left off\u201d won: your last question, ready to continue or hear again.", "orange",
               mock=M("9-home-v6", "02-mockup-home-6B-pick-up-where-you-left-off.png")))
scene(2)(board("Home, round 6", "Three ways to replace the tiles",
    [M("9-home-v6", f) for f in ["01-mockup-home-6A-your-day-weather-and-next-up.png", "02-mockup-home-6B-pick-up-where-you-left-off.png", "03-mockup-home-6C-right-now-suggestions.png"]],
    "Your day, pick up where you left off, or suggestions for right now"))
scene(2)(board("Version 0.10", "Accessibility on one page: profiles, text, contrast and motion",
    [M("8-new-home", "05-mockup-accessibility-page-profiles-text-colour-motion.png"), M("3-full-app-light", "12-mockup-light-settings-accessibility-and-display.png")],
    "Profiles for low vision, easy reading and older adults set many switches at once"))
scene(2)(cards("Version 0.10", "Quietly safer",
    [("Keys locked away", "API keys encrypted with the phone's Keystore", "blue"),
     ("App lock", "Fingerprint, face or PIN to open the app", "purple"),
     ("No plain HTTP", "Every connection to the internet is encrypted", "teal"),
     ("SOS by SMS", "A 5-second countdown you can cancel, then a text with your location", "red")], cols=4))

# Chapter 4
scene(2)(chapter(4, "Safety and trust", "28 November: version 0.11", "red", "An assistant that acts in the world has to ask first, keep a record and keep your data yours."))

@scene(2)
def s_sayyes(n):
    im = background(tint="red"); d = ImageDraw.Draw(im)
    header(d, "Say yes before it acts", "It asks first, and only a spoken yes counts")
    bubbles = [(160, 380, "You", "Share my trip with Mom", (255, 255, 255), INK),
               (760, 520, "Ubuntu Vision", "I'm about to text Mom your location, with check-ins every 10 minutes. Shall I?", (37, 99, 235), (255, 255, 255)),
               (160, 720, "You", "Yes", (255, 255, 255), INK)]
    for x, y, who, t, bg, fg in bubbles:
        f = font(SEMI, 34); lines = wrap(d, t, f, 820); hh = 40 + len(lines) * 46
        d.rounded_rectangle((x, y, x + 900, y + hh + 40), 30, fill=bg)
        d.text((x + 30, y + 16), who, font=font(BOLD, 24), fill=fg if bg != (255, 255, 255) else BLUE)
        for i, l in enumerate(lines): d.text((x + 30, y + 52 + i * 46), l, font=f, fill=fg)
    text_block(d, (1140, 380), "Silence or \u201cno\u201d cancels. The AI can't say yes for you: the app checks what you actually said.", font(REG, 32), MUTED, 650)
    save(im, n)

scene(2)(cards("Version 0.11", "Guards you never see, until you need them",
    [("Scam check", "\u201cIs this a scam?\u201d on an SMS, letter or notification", "red"),
     ("Prompt-injection guard", "Text from the web or a letter can't give the AI orders", "purple"),
     ("Duplicate guard", "The same action twice in a row runs only once", "amber"),
     ("Heat guard", "The camera slows when the phone is warm and pauses when hot", "orange")], cols=4))
scene(2)(cards("Version 0.11", "Your data, your choice",
    [("What it did", "A log of every action the assistant took, and how it went", "blue"),
     ("Back up and restore", "One encrypted file that you keep", "teal"),
     ("Delete all my data", "Everything on the phone, gone, with one confirmed tap", "red")], cols=3))
scene(2)(quote("28 Nov, 16:30", "One of the tiles on the dashboard can be a heat check for device health.",
               "The Device health tile: cool, warm or hot, the battery, and whether the glasses are on, right on Home.", "green", shot=S("home1")))
scene(3)(board("Version 0.11 on the S21", "Home, More, What can I say?, Daily summary and Accessibility",
    [M("10-app-0.11", f) for f in ["01-s21-screenshot-home-glasses-last-question-recent-items.png", "02-s21-screenshot-more-menu.png", "03-s21-screenshot-what-can-i-say.png", "05-s21-screenshot-daily-summary.png", "06-s21-screenshot-accessibility.png"]],
    "Released 28 Nov 2026"))
scene(3)(board("The welcome tour", "Six steps on first install",
    [S(f"tour{i}") for i in range(1, 7)], "Choose your AI, allow what's needed, pick a voice, try it, and connect the glasses", kind="phone", h=700))

# Chapter 5
scene(2)(chapter(5, "The little details", "28 to 29 November", "amber", "What makes it usable: the misplaced button, the cut-off caption, the gap between words."))
scene(2)(quote("28 Nov, 17:03", "On Listen (captions) the Speak button is misplaced underneath.",
               "Speak now sits beside Start, on one line, where your thumb expects it.", "purple", shot=S("interp_listen")))
scene(2)(quote("28 Nov", "The On mobile data button caption looks wrong.",
               "The pill now has room for its words on one line, and the chosen one is filled.", "teal", shot=S("data1")))

@scene(2)
def s_timer(n):
    im = background(tint="amber"); d = ImageDraw.Draw(im)
    header(d, "28 Nov, 17:13: \u201cadd tests for years, months, weeks, days, hours, minutes, seconds\u201d", "A timer that reads like you'd say it", size=52)
    rows = [("90 seconds", "1 min 30 s"), ("2 hours", "2 h"), ("10 days", "1 w 3 d"), ("400 days", "1 y 1 mo"), ("19 years", "19 y 1 w")]
    for i, (a, b) in enumerate(rows):
        y = 380 + i * 110
        d.rounded_rectangle((300, y, 1620, y + 90), 24, fill=(255, 255, 255))
        d.text((340, y + 45), a, font=font(REG, 38), fill=MUTED, anchor="lm")
        d.text((1580, y + 45), b, font=font(MONO, 44), fill=HUE["amber"], anchor="rm")
    d.text((W // 2, 960), "Every unit has a test. \u201cSet a timer to call Mom at 5\u201d makes a real countdown, not just a reminder.", font=font(REG, 30), fill=MUTED, anchor="mm")
    save(im, n)

@scene(2)
def s_figures(n):
    im = background(tint="green").convert("RGBA"); d = ImageDraw.Draw(im)
    header(d, "28 Nov: \u201cgive actual figures, not just words\u201d", "The daily summary, with numbers", width=1000, size=54)
    rows = [("Weather", "19\u00b0 foggy, high 22\u00b0", None), ("JSE All Share", "108 783", "+2.0%"), ("Rand / dollar", "R17.37", "rand +1.0%"),
            ("Gold", "$2 391", "-0.4%"), ("Brent oil", "$82.10", "+0.6%")]
    d.rounded_rectangle((110, 330, 1040, 330 + len(rows) * 100 + 40), 30, fill=(255, 255, 255))
    for i, (a, b, c) in enumerate(rows):
        y = 360 + i * 100
        d.text((150, y + 30), a, font=font(SEMI, 34), fill=INK, anchor="lm")
        d.text((760, y + 30), b, font=font(REG, 34), fill=INK, anchor="rm")
        if c: d.text((1000, y + 30), c, font=font(BOLD, 30), fill=(21, 128, 61) if not c.startswith("-") else (220, 38, 38), anchor="rm")
    d.text((110, 930), "Sample figures. Live from Yahoo Finance in the app.", font=font(REG, 26), fill=MUTED)
    p = phone(S("ds1"), 860); im.paste(p, (W - p.width - 80, 110), p)
    save(im, n)

scene(2)(quote("28 Nov, 17:58", "Add the instructions in the text field already, for all cases, as text.",
               "\u201cYour instructions\u201d: 30 ready-made lines you can edit, folded into one card, used by every AI.", "blue", shot=S("instr1")))
scene(2)(quote("28 Nov, 17:28", "How do I get web search access?",
               "Gemini now searches Google with your own key and shows its sources; free DuckDuckGo search is built in; a Tavily key improves it for any AI.", "blue"))
scene(2)(board("Built 28 Nov", "Trolley, the Meals week chart and the Device health tile",
    [S("trolley1"), S("meals1"), S("home1")], "Each one mocked up, approved, built and checked the same day", kind="phone", h=720))

@scene(2)
def s_tools(n):
    im = background(True); d = ImageDraw.Draw(im)
    header(d, "Under the hood", "31 voice tools became 23", True)
    groups = [("check_this", ["scam", "fact"]), ("read", ["word for word", "explain"]), ("translate", ["once", "live"]),
              ("meetings", ["look up", "start"]), ("timer_or_reminder", ["timer", "pomodoro", "reminder", "place"]), ("notes", ["note", "memory"])]
    for i, (g, kinds) in enumerate(groups):
        x = 110 + (i % 3) * 580; y = 330 + (i // 3) * 300
        d.rounded_rectangle((x, y, x + 540, y + 250), 26, fill=(30, 41, 59))
        d.text((x + 30, y + 30), g, font=font(MONO, 38), fill=(147, 197, 253))
        for k, kd in enumerate(kinds):
            kx = x + 30 + (k % 2) * 250; ky = y + 110 + (k // 2) * 64
            d.rounded_rectangle((kx, ky, kx + 230, ky + 50), 25, fill=(15, 23, 42), outline=(71, 85, 105), width=2)
            d.text((kx + 115, ky + 25), kd, font=font(REG, 26), fill=(226, 232, 240), anchor="mm")
    d.text((110, 960), "Fewer descriptions with every message: the AI picks the right tool more often. Safety checks still run per original tool.", font=font(REG, 28), fill=(148, 163, 184))
    save(im, n)

scene(2)(before_after("28 Nov, 23:45: \u201ckeep the original layout, but make it this clean and polished\u201d", "Settings, before and after",
                      M("10-app-0.11", "02-s21-screenshot-more-menu.png"), C("more"), "Before", "After", crop_l=(0, 0, 1080, 2400)))
scene(2)(before_after("29 Nov, 00:18: \u201cjustified text should also look normal\u201d", "Even word gaps, everywhere",
                      S("just"), S("just3"), "Before", "After", crop_l=(0, 1300, 1080, 2100), crop_r=(0, 1300, 1080, 2100), phone_h=520))

@scene(2)
def s_icon(n):
    im = background(True); d = ImageDraw.Draw(im)
    header(d, "29 Nov: \u201cUbuntu Vision icon\u201d, then \u201cyes, rename both\u201d", "A name and a face", True, width=900, size=58)
    text_block(d, (110, 420), "An eye whose iris holds three people: a community that sees together. Redrawn as a vector so it stays sharp at every size, with a themed version for Android 13.", font(REG, 34), (203, 213, 225), 820, 10)
    text_block(d, (110, 700), "Ubuntu: \u201cI am because we are.\u201d", font(ITAL, 44), (253, 186, 116), 820)
    ic = icon(560); im.paste(ic, (1200, 260), ic)
    save(im, n)

# Chapter 6
scene(2)(chapter(6, "Today", "29 November 2026", "orange", "Usable, functional, and checked on a real phone after every change."))
@scene(2)
def s_today(n):
    im = background().convert("RGBA"); d = ImageDraw.Draw(im)
    header(d, "The app today", "Home, Plan, Languages and More")
    im = paste_row(im, [C("home"), C("plan"), C("languages"), C("more")], 300, 720, kind="phone")
    save(im, n)
CLIP_INDEX = len(scenes) + 1
@scene(3)
def s_clip(n):
    im = background(); d = ImageDraw.Draw(im)
    y = header(d, "Live on the S21", "Moving around", width=1000)
    bullets(d, 110, y + 30, [("blue", "Four tabs and a round talk button"), ("amber", "Back always goes back"), ("teal", "Every screen in one consistent style")], 1000)
    save(im, n)

@scene(2)
def s_numbers(n):
    im = background(True); d = ImageDraw.Draw(im)
    header(d, "By the numbers", "Four days, start to today", True)
    cards_ = [("4", "days"), ("209", "messages from the owner"), ("250+", "commits"), ("6", "releases"), ("80", "mockup and phone images"),
              ("206", "unit tests, all passing"), ("25 300", "lines of Kotlin"), ("23", "voice tools"), ("11", "languages")]
    for i, (big, small) in enumerate(cards_):
        cx = 110 + (i % 3) * 580; cy = 270 + (i // 3) * 230
        d.rounded_rectangle((cx, cy, cx + 540, cy + 200), 28, fill=(30, 41, 59))
        d.text((cx + 36, cy + 22), big, font=font(BOLD, 80), fill=(253, 186, 116))
        d.text((cx + 40, cy + 128), small, font=font(REG, 30), fill=(203, 213, 225))
    save(im, n)

scene(2)(cards("What's next", "From the phone to the glasses, and the Play Store",
    [("The glasses", "Audio through the glasses, auto-reconnect, sharper frames", "blue"),
     ("Signing and store", "Release key, privacy policy online, listing and screenshots", "teal"),
     ("One language model", "All ten languages plus Tshivenda in one SA model", "purple"),
     ("Real users", "A closed test, then the first public release", "amber")], cols=4))

@scene(2)
def s_credits(n):
    im = background(True); d = ImageDraw.Draw(im)
    rows = [("Idea, design decisions and testing", "Letlhogonolo Kgatshe"), ("Built with", "Claude Code"),
            ("Based on", "Meta's VisionClaw sample and the OpenVision project"), ("Music", "Behind the Bars (Slow Jam)")]
    for i, (a, b) in enumerate(rows):
        y = 260 + i * 150
        d.text((W // 2, y), a.upper(), font=font(BOLD, 26), fill=(148, 163, 184), anchor="mm")
        d.text((W // 2, y + 50), b, font=font(SEMI, 48), fill=(255, 255, 255), anchor="mm")
    save(im, n)

@scene(2)
def s_end(n):
    im = background(True); d = ImageDraw.Draw(im)
    ic = icon(300); im.paste(ic, (W // 2 - 150, 150), ic)
    d.text((W // 2, 570), "Ubuntu Vision", font=font(BOLD, 130), fill=(255, 255, 255), anchor="mm")
    d.text((W // 2, 690), "Say \u201cOk Vision\u201d", font=font(LIGHT, 60), fill=(147, 197, 253), anchor="mm")
    d.text((W // 2, 800), "Android \u00b7 MIT licence \u00b7 made in South Africa", font=font(REG, 34), fill=(148, 163, 184), anchor="mm")
    save(im, n)

if __name__ == "__main__":
    plan = []
    for i, (bars, fn) in enumerate(scenes, 1):
        fn(i); plan.append({"n": i, "bars": bars, "clip": i == CLIP_INDEX})
    json.dump(plan, open(os.path.join(V, "bts_plan.json"), "w"))
    print(len(scenes), "scenes,", sum(p["bars"] for p in plan), "bars")
