"""YouTube thumbnail for video 2 (1280 x 720, JPG under 2 MB): big readable words, the app icon, and two real screens
recorded for the video (isiZulu translation and the grocery trolley)."""
import os
from PIL import Image, ImageDraw, ImageFilter, ImageFont

R = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(R, "docs", "video", "v2", "thumbnail.jpg")
SHOTS = os.path.join(R, "docs", "video", "v2", "shots")
ICON = os.path.join(R, "docs", "store", "icon-512.png")
W, H = 1280, 720
F = r"C:\Windows\Fonts"
def font(n, s): return ImageFont.truetype(os.path.join(F, n), s)

im = Image.new("RGB", (W, H), (11, 18, 32)); g = ImageDraw.Draw(im)
g.ellipse((-300, -350, 650, 500), fill=(160, 80, 40)); g.ellipse((700, 250, 1600, 1100), fill=(20, 90, 110))
im = im.filter(ImageFilter.GaussianBlur(150)).convert("RGBA")

def phone(path, h, angle, crop=(0, 0, 1080, 1700)):
    s = Image.open(path).convert("RGB").crop(crop); w = int(s.width * (h - 24) / s.height)
    s = s.resize((w, h - 24), Image.LANCZOS)
    fr = Image.new("RGBA", (w + 24, h), (0, 0, 0, 0)); d = ImageDraw.Draw(fr)
    d.rounded_rectangle((0, 0, w + 23, h - 1), 36, fill=(18, 20, 26))
    m = Image.new("L", (w, h - 24), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, w, h - 24), 26, fill=255)
    fr.paste(s, (12, 12), m)
    fr = fr.rotate(angle, resample=Image.BICUBIC, expand=True)
    sh = Image.new("RGBA", (fr.width + 80, fr.height + 80), (0, 0, 0, 0))
    sh.paste((0, 0, 0, 150), (40, 55), fr.split()[3]); sh = sh.filter(ImageFilter.GaussianBlur(22))
    sh.alpha_composite(fr, (40, 40)); return sh

im.alpha_composite(phone(os.path.join(SHOTS, "trolley.png"), 520, -8), (990, 90))
im.alpha_composite(phone(os.path.join(SHOTS, "translate.png"), 560, 6), (730, 60))

ic = Image.open(ICON).convert("RGBA").resize((140, 140), Image.LANCZOS)
m = Image.new("L", (140, 140), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, 139, 139), 32, fill=255); ic.putalpha(m)
im.alpha_composite(ic, (60, 55))
d = ImageDraw.Draw(im)
def outlined(xy, t, f, fill): d.text(xy, t, font=f, fill=fill, stroke_width=6, stroke_fill=(11, 18, 32))
outlined((60, 220), "UBUNTU", font("segoeuib.ttf", 128), (255, 255, 255))
outlined((60, 345), "VISION", font("segoeuib.ttf", 128), (253, 186, 116))
d.rounded_rectangle((60, 520, 470, 590), 35, fill=(43, 108, 176))
d.text((265, 555), "See it working", font=font("seguisb.ttf", 40), fill=(255, 255, 255), anchor="mm")
d.text((60, 618), "Sees, reads and speaks, in your language", font=font("segoeui.ttf", 30), fill=(226, 232, 240))
d.text((60, 660), "Made in South Africa", font=font("seguisb.ttf", 28), fill=(253, 186, 116))
im.convert("RGB").save(OUT, quality=90, optimize=True)
print(OUT, os.path.getsize(OUT) // 1024, "KB")
