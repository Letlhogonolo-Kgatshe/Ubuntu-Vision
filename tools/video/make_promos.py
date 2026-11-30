# Writes the scenes for the two beat-cut promo edits (and the v3 drop copy) into docs/video/promo/.
# Music: DandyLisbon - Lisboa (Intro), started at 38.0 s like the owner's Ubuntu-Vision-Lisboa.mp4, so the beat drop
# (song 40.5 s) lands 2.5 s in. 95.7 bpm: one bar = 2.508 s. Silent scenes last `min` seconds; cuts fall on bars.
import json, os, copy

REPO = "C:/Users/tlhog/AndroidStudioProjects/OpenVisionAndroid"
SP = "C:/Users/tlhog/AppData/Local/Temp/claude/38f3e4b0546822ec/99bfa2a2-5500-40af-92f4-68c6927469d1/scratchpad/v34work"
REC = SP + "/rec/"
V2 = "C:/Users/tlhog/Videos/Ubuntu-Vision-v2/ubuntu-vision-v2-1.25x.mp4"
CROP = [0, 110, 1080, 2290]
BAR = 60 / 95.703125 * 4
DROP = 2.5
URL = "github.com/Letlhogonolo-Kgatshe/Ubuntu-Vision"
THEME = {"ink": "#0F172A", "muted": "#475569", "accent": "#1E6FD9", "bg": "#F4F7FB", "dark_bg": "#0B1622"}


def rec(name, start, bars, title, subtitle):
    # a clip lasts at least length + 0.3 s, so trim it to land the cut on the bar
    return {"kind": "clip", "path": REC + name + ".mp4", "start": start, "length": round(bars * BAR - 0.3, 3), "min": round(bars * BAR, 3),
            "fit": "device", "crop": CROP, "brighten": True, "title": title, "subtitle": subtitle}


def card(title, subtitle, bars, dark=False):
    c = {"kind": "card", "title": title, "subtitle": subtitle, "min": round(bars * BAR, 3)}
    if dark: c["dark"] = True
    return c


def v2read(bars):
    return {"kind": "clip", "path": V2, "start": 54.6, "length": round(bars * BAR - 0.3, 3), "min": round(bars * BAR, 3), "fit": "fill"}


def save(name, scenes, title_bars):
    scenes = [dict(s, id=i + 1) for i, s in enumerate(scenes)]
    scenes[0]["min"] = round(DROP + title_bars * BAR, 3)   # the title over the riser, then the drop
    out = {"name": "Ubuntu Vision", "theme": THEME, "font": "segoeui", "logo": REPO + "/docs/store/icon-512.png",
           "voice_dir": SP + f"/promo/{name}/voice", "work_dir": SP + f"/promo/{name}/work", "scenes": scenes}
    os.makedirs(REPO + "/docs/video/promo", exist_ok=True)
    json.dump(out, open(REPO + f"/docs/video/promo/{name}.json", "w", encoding="utf-8"), indent=1, ensure_ascii=False)
    total = sum(s["min"] for s in scenes) + 3
    print(f"{name}: {len(scenes)} scenes, about {total:.0f} s")


# Promo A: "See it work", two bars a shot.
save("promo-a", [
    card("Ubuntu Vision", "An AI that sees, reads and speaks for you", 0, dark=True),
    rec("camera", 17.5, 2, "It sees", "\u201cWhat's in front of me?\u201d \u2192 a Canon camera and headphones"),
    v2read(2),
    rec("translate_tn", 10.5, 2, "It speaks your language", "English to Setswana in seconds"),
    rec("interp", 13, 2, "It interprets", "Two people, two languages, turn by turn"),
    rec("trolley_list", 2, 2, "It counts in rand", "Your trolley against your budget"),
    rec("timer", 1.5, 2, "Just ask", "Timers, reminders, your calendar"),
    card("Made in South Africa", "For blind and low-vision people, older adults, and everyone", 2),
    card("Try Ubuntu Vision", "Free \u00b7 " + URL + " \u00b7 Just say \u201cOk Vision\u201d", 3, dark=True),
], title_bars=2)

# Promo B: "Made for Mzansi", one bar a shot.
save("promo-b", [
    card("Ubuntu Vision", "Your eyes. Your languages. Your rand.", 0, dark=True),
    rec("camera", 18, 1, "Sees", "What's in front of you"),
    v2read(1),
    rec("translate_tn", 12, 1, "Translates", "Setswana, Zulu, Xhosa and more"),
    rec("interp", 14, 1, "Interprets", "Turn by turn"),
    rec("trolley_list", 3, 1, "Counts", "In rand"),
    rec("wcis", 1, 1, "Listens", "Plain words, no commands to learn"),
    card("I am, because we are", "Ubuntu Vision", 2, dark=True),
    card("Be one of the first to try it", "Free \u00b7 " + URL, 2, dark=True),
], title_bars=1)

# Video 3 with a 2.5 s title over the riser, so the drop hits as the story starts.
v3 = json.load(open(REPO + "/docs/video/v3/scenes.json", encoding="utf-8"))
d = copy.deepcopy(v3)
d["scenes"].insert(0, {"id": 99, "kind": "card", "dark": True, "title": "Ubuntu Vision", "subtitle": "Ubuntu Vision today", "min": DROP})
json.dump(d, open(REPO + "/docs/video/promo/v3-drop.json", "w", encoding="utf-8"), indent=1, ensure_ascii=False)
print("v3-drop: video 3 with a 2.5 s title over the riser (reuses video 3's rendered scenes)")
