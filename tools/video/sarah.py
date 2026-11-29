"""Sarah (Kokoro v0.19, voice 3) on the PC, reading text the way the app does (port of KokoroText.kt).
usage: sarah.py <lines.json: [{"id":..,"text":..}]> <outdir>   -> one 24 kHz WAV per line + durations.json"""
import json, os, re, sys, wave
import numpy as np, onnxruntime as ort

K = os.path.dirname(os.path.abspath(__file__))
lex = {}
with open(os.path.join(K, "lexicon-en-us.txt"), encoding="utf-8") as f:
    for line in f:
        if line.startswith("#") or "||" not in line: continue
        w, p = line.split("||", 1); w = w.strip()
        if w not in lex: lex[w] = p.replace(" ", "").strip()
tok = {}
with open(os.path.join(K, "tokens.txt"), encoding="utf-8") as f:
    for line in f:
        line = line.rstrip("\n")
        if not line: continue
        sym, i = line[:-len(line.split(" ")[-1]) - 1], int(line.split(" ")[-1])
        tok[sym if sym else " "] = i
voices = np.fromfile(os.path.join(K, "voices.bin"), dtype=np.float32).reshape(11, 511, 256)
sess = ort.InferenceSession(os.path.join(K, "model.onnx"), providers=["CPUExecutionProvider"])

DIGITS = "zero one two three four five six seven eight nine".split()
TEENS = "ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen".split()
TENS = ["", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"]
def nw(n):
    if n < 10: return DIGITS[n]
    if n < 20: return TEENS[n - 10]
    if n < 100: return TENS[n // 10] + ("" if n % 10 == 0 else " " + DIGITS[n % 10])
    if n < 1000: return DIGITS[n // 100] + " hundred" + ("" if n % 100 == 0 else " and " + nw(n % 100))
    for size, name in [(1_000_000, "million"), (1000, "thousand")]:
        if n >= size:
            r = n % size
            return nw(n // size) + " " + name + ("" if r == 0 else (" and " if r < 100 else " ") + nw(r))
    return str(n)

OVR = {"a": "ə", "openvision": "ˈoʊpən vˈɪʒən", "whatsapp": "wˈɑtsˌæp", "gemini": "ʤˈɛmᵻnˌaɪ", "sars": "sˈɑɹz",
       "dumela": "dumˈɛlɑ", "biltong": "bˈɪltɔŋ", "mzansi": "əmzˈɑnzi", "ubuntu": "ʊbˈʊntu", "gemma": "ʤˈɛmə",
       "kokoro": "kəkˈɔɹoʊ", "claude": "klˈɔd", "kotlin": "kˈɑtlɪn", "isizulu": "ˌisizˈulu", "isixhosa": "ˌisikˈɔsɑ",
       "tshivenda": "ʧivˈɛndɑ", "nllb": "ˌɛnˌɛlˌɛlbˈi", "visionclaw": "vˈɪʒən klˈɔ", "openclaw": "ˈoʊpən klˈɔ",
       "letlhogonolo": "lɛtɬɔɡɔnˈɔlɔ", "kgatshe": "xˈɑʧɛ", "tavily": "tˈævɪli", "duckduckgo": "dˈʌk dˈʌk ɡˈoʊ",
       "compose": "kəmpˈoʊz", "pomodoro": "pˌɑmədˈɔɹoʊ", "rand": "ɹˈænd", "s": "ˈɛs"}
LET = dict(zip("abcdefghijklmnopqrstuvwxyz", ["ˈeɪ", "bˈi", "sˈi", "dˈi", "ˈi", "ˈɛf", "ʤˈi", "ˈeɪʧ", "ˈaɪ", "ʤˈeɪ", "kˈeɪ", "ˈɛl", "ˈɛm", "ˈɛn", "ˈoʊ", "pˈi", "kjˈu", "ˈɑɹ", "ˈɛs", "tˈi", "jˈu", "vˈi", "dˈʌbəlju", "ˈɛks", "wˈaɪ", "zˈi"]))
RULES = [("tion", "ʃən", 0), ("tlh", "tɬ", 0), ("tsh", "ʧ", 0), ("sh", "ʃ", 0), ("ch", "ʧ", 0), ("th", "θ", 0), ("ph", "f", 0),
         ("ng", "ŋ", 0), ("ck", "k", 0), ("qu", "kw", 0), ("hl", "ɬ", 0), ("ee", "i", 1), ("oo", "u", 1), ("ea", "i", 1),
         ("ai", "aɪ", 1), ("ay", "eɪ", 1), ("ou", "oʊ", 1), ("au", "aʊ", 1)]
def sound_out(w):
    out, st, i = "", False, 0
    def v(p):
        nonlocal out, st
        if not st: out += "ˈ"; st = True
        out += p
    while i < len(w):
        r = next((r for r in RULES if w.startswith(r[0], i)), None)
        if r:
            if r[2]: v(r[1])
            else: out += r[1]
            i += len(r[0]); continue
        c = w[i]
        if c == "a": v("ɑ")
        elif c == "e": v("" if i == len(w) - 1 and len(w) > 3 else "ɛ")
        elif c == "i": v("i")
        elif c == "o": v("ɔ")
        elif c == "u": v("u")
        elif c == "y": v("i") if i == len(w) - 1 else None
        elif c == "c": out += "s" if i + 1 < len(w) and w[i + 1] in "eiy" else "k"
        elif c == "g": out += "ɡ"
        elif c == "j": out += "ʤ"
        elif c == "r": out += "ɹ"
        elif c == "x": out += "ks"
        elif c in "bdfhklmnpstvwz": out += c
        i += 1
    return out

def word(w):
    lw = w.lower()
    if lw in OVR: return OVR[lw]
    if lw in lex: return lex[lw]
    if lw.endswith("'s") and lw[:-2] in lex: return lex[lw[:-2]] + "z"
    if 2 <= len(w) <= 5 and w.isupper(): return "".join(LET.get(c, "") for c in lw)
    return sound_out(lw)

def normalize(s):
    s = s.replace("’", "'").replace("“", '"').replace("”", '"').replace("%", " percent").replace("&", " and ")
    s = re.sub(r"\b(\d+)(st|nd|rd|th)\b", lambda m: nw(int(m.group(1))) + "th", s)
    s = re.sub(r"\b\d{1,3}(,\d{3})+\b|\b\d+\b", lambda m: nw(int(m.group(0).replace(",", ""))), s)
    return re.sub(r"\s+", " ", s).strip()

def phonemes(sentence):
    out = ""
    for m in re.finditer(r"[A-Za-zÀ-ÿ']+|[.,!?;:…—\-\"()]", sentence):
        t = m.group(0)
        if len(t) == 1 and not t.isalpha():
            p = {".": ".", "…": ".", "!": "!", "?": "?", ",": ",", ";": ",", ":": ",", "—": ",", "(": ",", ")": ","}.get(t, "")
            if p: out = out.rstrip() + p + " "
            continue
        w = t.strip("'")
        if not w: continue
        parts = re.split(r"(?<=[a-z])(?=[A-Z])", w) if len(w) > 3 and w[0].isupper() and any(c.isupper() for c in w[1:]) and any(c.islower() for c in w) else [w]
        for p in parts: out += word(p) + " "
    return re.sub(r" +", " ", out).strip()

def speak(text, sid=3, speed=0.95):
    audio = []
    for sent in [s for s in re.split(r"(?<=[.!?])\s+", normalize(text)) if s.strip()]:
        ph = phonemes(sent)
        ids = [tok[c] for c in ph if c in tok][:500]
        if not ids: continue
        style = voices[sid, min(len(ids), 510)][None, :]
        a = sess.run(None, {"tokens": np.array([[0] + ids + [0]], dtype=np.int64), "style": style.astype(np.float32),
                            "speed": np.array([speed], dtype=np.float32)})[0].reshape(-1)
        audio.append(a); audio.append(np.zeros(int(24000 * 0.28), dtype=np.float32))   # a breath between sentences
    return np.concatenate(audio) if audio else np.zeros(2400, dtype=np.float32)

if __name__ == "__main__":
    lines = json.load(open(sys.argv[1], encoding="utf-8")); outdir = sys.argv[2]; os.makedirs(outdir, exist_ok=True)
    durs = {}
    for ln in lines:
        a = speak(ln["text"])
        a = a / max(1e-6, np.abs(a).max()) * 0.85
        p = os.path.join(outdir, f"{ln['id']}.wav")
        with wave.open(p, "wb") as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(24000); w.writeframes((a * 32767).astype(np.int16).tobytes())
        durs[str(ln["id"])] = len(a) / 24000
        print(ln["id"], f"{durs[str(ln['id'])]:.1f}s")
    json.dump(durs, open(os.path.join(outdir, "durations.json"), "w"))
