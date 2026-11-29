"""YouTube thumbnail for the behind-the-scenes video (1280 x 720, JPG under 2 MB).
Big readable words for a small screen, the app icon, and two real screens from the phone."""
import os
from PIL import Image, ImageDraw, ImageFilter, ImageFont

R = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(R, "docs", "video", "thumbnail.jpg")
SHOTS = os.path.join(R, "docs", "mockups", "11-app-0.12")
ICON = os.path.join(R, "docs", "store", "icon-512.png")
W, H = 1280, 720
F = r"C:\Windows\Fonts"
def font(n, s): return ImageFont.truetype(os.path.join(F, n), s)

# background: deep navy with the icon's orange and teal glowing in
im = Image.new("RGB", (W, H), (11, 18, 32)); g = ImageDraw.Draw(im)
g.ellipse((-300, -350, 650, 500), fill=(160, 80, 40)); g.ellipse((700, 250, 1600, 1100), fill=(20, 90, 110))
im = im.filter(ImageFilter.GaussianBlur(150)).convert("RGBA")

def phone(path, h, angle):
    s = Image.open(path).convert("RGB"); w = int(s.width * (h - 24) / s.height)
    s = s.resize((w, h - 24), Image.LANCZOS)
    fr = Image.new("RGBA", (w + 24, h), (0, 0, 0, 0)); d = ImageDraw.Draw(fr)
    d.rounded_rectangle((0, 0, w + 23, h - 1), 36, fill=(18, 20, 26))
    m = Image.new("L", (w, h - 24), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, w, h - 24), 26, fill=255)
    fr.paste(s, (12, 12), m)
    fr = fr.rotate(angle, resample=Image.BICUBIC, expand=True)
    sh = Image.new("RGBA", (fr.width + 80, fr.height + 80), (0, 0, 0, 0))
    sh.paste((0, 0, 0, 150), (40, 55), fr.split()[3]); sh = sh.filter(ImageFilter.GaussianBlur(22))
    sh.alpha_composite(fr, (40, 40))
    return sh

back = phone(os.path.join(SHOTS, "04-s21-screenshot-more-settings-grouped-colour-icons.png"), 600, -9)
front = phone(os.path.join(SHOTS, "01-s21-screenshot-home-glasses-pick-up-where-you-left-off-device-health.png"), 640, 6)
im.alpha_composite(back, (930, 70))
im.alpha_composite(front, (720, 60))

ic = Image.open(ICON).convert("RGBA").resize((150, 150), Image.LANCZOS)
m = Image.new("L", (150, 150), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, 149, 149), 34, fill=255); ic.putalpha(m)
im.alpha_composite(ic, (60, 60))

d = ImageDraw.Draw(im)
def outlined(xy, text, f, fill):
    d.text(xy, text, font=f, fill=fill, stroke_width=6, stroke_fill=(11, 18, 32))
outlined((60, 240), "UBUNTU", font("segoeuib.ttf", 132), (255, 255, 255))
outlined((60, 370), "VISION", font("segoeuib.ttf", 132), (253, 186, 116))
d.rounded_rectangle((60, 540, 560, 610), 35, fill=(43, 108, 176))
d.text((310, 575), "Behind the scenes", font=font("seguisb.ttf", 40), fill=(255, 255, 255), anchor="mm")
d.text((60, 638), "AI for smart glasses \u00b7 made in South Africa", font=font("segoeui.ttf", 28), fill=(203, 213, 225))
im.convert("RGB").save(OUT, quality=90, optimize=True)
print(OUT, os.path.getsize(OUT) // 1024, "KB")
