"""A phone frame in the style of the Samsung Galaxy S21 the app was tested on, drawn with Pillow (no photos, no logos).

Flat 20:9 screen (1080 x 2400), thin even bezels, a small centred punch-hole camera, softly rounded corners (the screen's
a little tighter than the body's), a matte Phantom Gray edge, power and volume keys on the right, and a soft shadow.
The phone's own status bar is cropped from recordings and screenshots; the frame draws a clean one (9:41, signal,
battery) in its place, in the colour of the screen just below it.

frame(screen_h, bar_rgb) -> (RGBA image, content box)   the screen below the status bar is transparent
still(path, screen_h, angle=0) -> RGBA image            a screenshot or mockup inside the frame"""
import os
from PIL import Image, ImageDraw, ImageFilter, ImageFont

STATUS = 110 / 2400                        # the S21's status bar, as a share of the screen height
CONTENT_RATIO = 1080 / (2400 - 110)        # width / height of the screen below it
GRAY, EDGE_HI, BEZEL = (84, 87, 94), (138, 141, 148), (8, 8, 10)
F = r"C:\Windows\Fonts"
SS = 2                                     # draw at twice the size, then scale down, for smooth edges

def geometry(screen_h):
    sh = screen_h * SS; sw = round(sh * 1080 / 2400)
    bez = round(sh * 0.016); rim = max(2, round(sh * 0.0045))
    bw, bh = sw + 2 * (bez + rim), sh + 2 * (bez + rim)
    m = round(bh * 0.05)                   # room for the shadow and the side keys
    return sh, sw, bez, rim, bw, bh, m

def frame(screen_h, bar_rgb=(246, 248, 251)):
    sh, sw, bez, rim, bw, bh, m = geometry(screen_h)
    W, H = bw + 2 * m, bh + 2 * m
    im = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    # soft shadow, a little below
    sd = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    r_body = round(bw * 0.115)
    ImageDraw.Draw(sd).rounded_rectangle((m + 6 * SS, m + 22 * SS, m + bw - 6 * SS, m + bh + 8 * SS), r_body, fill=(0, 0, 0, 95))
    im = Image.alpha_composite(im, sd.filter(ImageFilter.GaussianBlur(20 * SS)))
    d = ImageDraw.Draw(im)
    # side keys on the right: volume above, power below
    kx, kw = m + bw - 2 * SS, round(sh * 0.006)
    for y0, y1 in ((0.17, 0.27), (0.31, 0.37)):
        d.rounded_rectangle((kx, m + round(bh * y0), kx + kw, m + round(bh * y1)), kw, fill=GRAY)
    # matte metal edge with a faint highlight, then the black bezel
    d.rounded_rectangle((m, m, m + bw - 1, m + bh - 1), r_body, fill=EDGE_HI)
    d.rounded_rectangle((m + SS, m + SS, m + bw - 1 - SS, m + bh - 1 - SS), r_body - SS, fill=GRAY)
    d.rounded_rectangle((m + rim, m + rim, m + bw - 1 - rim, m + bh - 1 - rim), r_body - rim, fill=BEZEL)
    # the screen: a clean status bar on top, transparent below for the recording
    sx, sy = m + rim + bez, m + rim + bez
    r_scr = round(r_body - rim - bez * 1.25)
    bar_h = round(sh * STATUS)
    hole = Image.new("L", (W, H), 0)
    ImageDraw.Draw(hole).rounded_rectangle((sx, sy, sx + sw - 1, sy + sh - 1), r_scr, fill=255)
    bar = Image.new("RGBA", (W, H), (0, 0, 0, 0)); bd = ImageDraw.Draw(bar)
    bd.rectangle((sx, sy, sx + sw - 1, sy + bar_h + SS), fill=tuple(bar_rgb) + (255,))
    lum = 0.299 * bar_rgb[0] + 0.587 * bar_rgb[1] + 0.114 * bar_rgb[2]
    ink = (20, 22, 26) if lum > 140 else (245, 246, 248)
    fs = round(bar_h * 0.40); f = ImageFont.truetype(os.path.join(F, "seguisb.ttf"), fs)
    cy = sy + bar_h * 0.52
    bd.text((sx + sw * 0.075, cy), "9:41", font=f, fill=ink, anchor="lm")
    # battery
    bwid, bhei = round(bar_h * 0.46), round(bar_h * 0.24)
    bx1 = sx + sw - sw * 0.075; bx0 = bx1 - bwid
    bd.rounded_rectangle((bx0, cy - bhei / 2, bx1, cy + bhei / 2), round(bhei * 0.3), outline=ink, width=max(1, round(SS * 1.4)))
    bd.rectangle((bx1 + SS, cy - bhei * 0.2, bx1 + 2.5 * SS, cy + bhei * 0.2), fill=ink)
    pad = max(2, round(SS * 2.2)); bd.rounded_rectangle((bx0 + pad, cy - bhei / 2 + pad, bx0 + (bwid - pad) * 0.8, cy + bhei / 2 - pad), 2, fill=ink)
    # signal: four rising bars
    gx1 = bx0 - bar_h * 0.22; step = bar_h * 0.085; bwd = step * 0.62
    for i in range(4):
        x0 = gx1 - (4 - i) * step; hgt = bhei * (0.45 + 0.27 * i)
        bd.rectangle((x0, cy + bhei / 2 - hgt, x0 + bwd, cy + bhei / 2), fill=ink)
    # punch-hole camera, centred in the status bar
    pr = round(sw * 0.021)
    bd.ellipse((sx + sw / 2 - pr, cy - pr, sx + sw / 2 + pr, cy + pr), fill=(6, 6, 8))
    bd.ellipse((sx + sw / 2 - pr * 0.45, cy - pr * 0.45, sx + sw / 2 + pr * 0.1, cy + pr * 0.1), fill=(28, 30, 40))
    bar.putalpha(Image.composite(bar.split()[3], Image.new("L", (W, H), 0), hole))
    # cut the screen out of the bezel, keep the status bar
    alpha = im.split()[3]
    alpha.paste(0, mask=hole)
    im.putalpha(alpha)
    im = Image.alpha_composite(im, bar)
    im = im.resize((W // SS, H // SS), Image.LANCZOS)
    box = ((sx) // SS, (sy + bar_h) // SS, sw // SS, (sh - bar_h) // SS)
    return im, box

def screen_mask(screen_h):
    """The rounded screen shape below the status bar, to cut a picture to before the frame goes on top."""
    sh, sw, bez, rim, bw, bh, m = geometry(screen_h)
    r_scr = round(round(bw * 0.115) - rim - bez * 1.25); bar_h = round(sh * STATUS)
    mk = Image.new("L", (sw, sh), 0); ImageDraw.Draw(mk).rounded_rectangle((0, 0, sw - 1, sh - 1), r_scr, fill=255)
    mk = mk.crop((0, bar_h, sw, sh)).resize((sw // SS, (sh - bar_h) // SS), Image.LANCZOS)
    return mk

def content(path):
    """A screenshot or mockup with its own status bar removed, cut to the screen's shape below the bar."""
    s = Image.open(path).convert("RGB")
    if abs(s.height / s.width - 2400 / 1080) < 0.02:          # a full-screen capture: drop its status bar
        s = s.crop((0, round(s.height * STATUS), s.width, s.height))
    need = round(s.width / CONTENT_RATIO)
    if s.height > need: s = s.crop((0, s.height - need, s.width, s.height))  # mockups: trim their drawn status bar
    elif s.height < need:                                     # a little short: extend the bottom with its own colour
        e = Image.new("RGB", (s.width, need), s.getpixel((s.width // 2, s.height - 2))); e.paste(s, (0, 0)); s = e
    return s

def bar_colour(img):
    """The screen's colour just below the status bar, for a status bar that matches."""
    px = [img.getpixel((x, 4)) for x in range(img.width // 10, img.width * 9 // 10, max(1, img.width // 40))]
    px.sort(key=sum); return px[len(px) // 2]

def still(path, screen_h, angle=0):
    c = content(path)
    fr, (x, y, w, h) = frame(screen_h, bar_colour(c))
    c = c.resize((w, h), Image.LANCZOS)
    mk = screen_mask(screen_h).resize((w, h))
    base = Image.new("RGBA", fr.size, (0, 0, 0, 0)); base.paste(c, (x, y), mk)
    out = Image.alpha_composite(base, fr)
    if angle: out = out.rotate(angle, resample=Image.BICUBIC, expand=True)
    return out
