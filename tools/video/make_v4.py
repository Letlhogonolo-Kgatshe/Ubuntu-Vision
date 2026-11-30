# Writes docs/video/v4/scenes.json from the approved script (docs/video/v4/script.md) and a shot list.
import json, re, os

REPO = r"C:/Users/tlhog/AndroidStudioProjects/OpenVisionAndroid"
SP = "C:/Users/tlhog/AppData/Local/Temp/claude/38f3e4b0546822ec/99bfa2a2-5500-40af-92f4-68c6927469d1/scratchpad/v34work"
V1 = "C:/Users/tlhog/Videos/Ubuntu-Vision-v1/Ubuntu-Vision-Behind-the-Scenes-v2.mp4"
V2 = "C:/Users/tlhog/Videos/Ubuntu-Vision-v2/ubuntu-vision-v2-1.25x.mp4"
REC = SP + "/rec/"
CROP = [0, 110, 1080, 2290]

# Slide segments of the first behind-the-scenes video (start, end in seconds), found from frame differences.
SEG = {0: (0.9, 11.8), 1: (11.8, 22.6), 2: (22.6, 31.8), 3: (31.8, 40.5), 5: (45.4, 54.8), 6: (54.8, 68.0), 7: (68.0, 79.8),
       8: (79.8, 91.0), 9: (91.0, 101.4), 10: (101.4, 111.8), 11: (111.8, 120.1), 14: (132.1, 143.2), 15: (143.2, 152.2),
       17: (160.4, 169.2), 18: (169.2, 178.8), 19: (178.8, 184.5), 21: (190.4, 203.0), 23: (209.6, 225.6), 24: (225.6, 235.1),
       26: (244.6, 254.8), 27: (254.8, 262.1), 28: (262.1, 271.6), 30: (279.1, 286.2), 31: (286.2, 296.4), 33: (301.0, 309.2),
       34: (309.2, 318.9), 35: (318.9, 327.1), 44: (397.5, 409.8), 45: (409.8, 419.1), 47: (426.5, 433.8), 52: (464.0, 471.8)}


def v1(n):
    a, b = SEG[n]
    return {"kind": "clip", "path": V1, "start": round(a + 0.7, 2), "length": round(b - a - 1.4, 2), "fit": "fill"}


def rec(name, start, length, title, subtitle):
    return {"kind": "clip", "path": REC + name + ".mp4", "start": start, "length": length, "fit": "device", "crop": CROP,
            "brighten": True, "title": title, "subtitle": subtitle}


def card(title, subtitle="", dark=False):
    c = {"kind": "card", "title": title, "subtitle": subtitle}
    if dark: c["dark"] = True
    return c


def image(path, title=None, subtitle=None, fit="device"):
    c = {"kind": "image", "path": REPO + "/docs/mockups/" + path, "fit": fit}
    if title: c["title"] = title
    if subtitle: c["subtitle"] = subtitle
    return c


SHOTS = {
    "1": v1(0),
    "2": card("Six days. One person. One AI.", "Designed and tested by a person; the code written by Claude Code", dark=True),
    "3": v1(1), "4": v1(2), "5": v1(3), "6": v1(5), "7": v1(6), "8": v1(7),
    "8b": image("2-full-app-dark/02-mockup-dark-pair-glasses.png", "No glasses yet", "Built on the phone camera, with a pretend pair for testing"),
    "9": dict(v1(9), section=True), "10": v1(10), "11": v1(8), "12": v1(11), "12b": v1(15),
    "13": dict(v1(14), section=True), "14": v1(17), "15": v1(18), "16": v1(19), "17": v1(21), "17b": v1(45), "17c": v1(44),
    "18": dict(v1(23), section=True), "19": v1(24), "20": v1(26),
    "20b": card("It stays on the small model", "The bigger one was three times slower and didn't fit in the phone's memory"),
    "21": v1(27), "22": v1(28), "23": v1(30),
    "24": dict(v1(33), section=True), "25": v1(34), "26": v1(35), "26b": v1(31), "27": v1(47),
    "28": dict(card("The first video", "Watched twice \u00b7 Too much jargon \u00b7 No problem stated"), section=True),
    "29": {"kind": "clip", "path": V2, "start": 47.2, "length": 7.2, "fit": "fill"},
    "30": image("12-app-0.13/04-s21-screenshot-more-settings-grey-search-colour-icons.png", "Settings", "Back went too far; long pages lost their place. Fixed the same evening."),
    "31": dict(card("The code goes public", "29 November", dark=True), section=True),
    "32": card("77 security warnings \u2192 0", "All in libraries the app borrows; each one traced and fixed"),
    "33": card("Its own private signing key", "Updates install straight over the last version, nothing lost"),
    "34": card("Builds: 4\u00bd minutes \u2192 40 seconds", "When little has changed"),
    "34b": card("Considered and turned down", "Locking the app to the AI companies' certificates: one change on their side would cut off every user"),
    "35": dict(card("159 MB \u2192 90 MB", "\u201cFind everywhere the app can be smaller, without losing anything\u201d", dark=True), section=True),
    "36": card("One library kept whole, just in case", "Tested on a computer first, then trimmed to what the app uses"),
    "37": card("Two copies of the same engine \u2192 one", "Voices and the translator share it; the shared one loaded faster on the phone"),
    "38": card("\u201cRemove face recognition completely\u201d", "Faces are sensitive: the ones saved on the phone were deleted"),
    "39": card("Meeting notes \u00b7 Daily summary", "Handed to the online AI, which looks things up itself"),
    "40": card("Not every idea made the cut", "Fewer tools for the AI would have made answers slower and cost more"),
    "41": rec("interp", 13, 8, "\u201cThe interpreter is buggy\u201d", "The phone's logs showed it restarting every second; now it backs off and stops after four tries"),
    "42": rec("wcis", 0.5, 8, "What can I say?", "Cut short: it understands plain words"),
    "42b": rec("translate_tn", 3, 9, "Still to decide", "The offline translator: the only thing that works with no signal"),
    "43": dict(card("Six days \u00b7 323 changes \u00b7 12 releases \u00b7 over 200 tests", "All passing", dark=True), section=True),
    "44": rec("home", 1, 8, "Four tabs, one round button", "Back always takes you back"),
    "44b": card("Even these videos are made by code", "And the way they're made became a tool for the next project"),
    "45": v1(52),
    "46": {"kind": "credits", "lines": ["Designed and tested by Letlhogonolo Kgatshe", "Built with Claude Code",
                                        "Voice: Leah (Microsoft neural voice)", "Music: Gentle Story and Wide Horizon (huashu-motion free library)"]},
    "47": card("Ubuntu Vision", "Just say \u201cOk Vision\u201d", dark=True),
}

script = open(REPO + "/docs/video/v4/script.md", encoding="utf-8").read()
lines = re.findall(r"^(\d+[a-z]?)\.\s+\*\([^)]*\)\*\s*(.+)$", script, re.M)
scenes = []
for i, (key, say) in enumerate(lines, start=1):
    if key not in SHOTS:
        raise SystemExit(f"no shot for line {key}")
    s = dict(SHOTS[key]); s["id"] = i; s["say"] = say.strip(); s["line"] = key
    scenes.append(s)
missing = set(SHOTS) - {k for k, _ in lines}
if missing: raise SystemExit(f"shots without a line: {missing}")
out = {"name": "Ubuntu Vision",
       "theme": {"ink": "#0F172A", "muted": "#475569", "accent": "#1E6FD9", "bg": "#F4F7FB", "dark_bg": "#0B1622"},
       "font": "segoeui", "logo": REPO + "/docs/store/icon-512.png",
       "voice_dir": SP + "/v4/voice", "work_dir": SP + "/v4/work", "scenes": scenes}
json.dump(out, open(REPO + "/docs/video/v4/scenes.json", "w", encoding="utf-8"), indent=1, ensure_ascii=False)
print(len(scenes), "scenes")
