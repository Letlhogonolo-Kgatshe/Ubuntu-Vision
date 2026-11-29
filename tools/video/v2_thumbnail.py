"""YouTube thumbnail for video 2 (1280 x 720, JPG under 2 MB): big readable words, the app icon, and two real screens
recorded for the video (isiZulu translation and the grocery trolley), in the same Galaxy S21 style frame."""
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

import sys; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import s21   # the same Galaxy S21 style frame as in the video

def phone(path, screen_h, angle):
    return s21.still(path, screen_h, angle)

im.alpha_composite(phone(os.path.join(SHOTS, "trolley.png"), 560, -8), (985, 40))
im.alpha_composite(phone(os.path.join(SHOTS, "translate.png"), 600, 6), (690, 30))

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
