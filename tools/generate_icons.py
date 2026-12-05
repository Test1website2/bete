#!/usr/bin/env python3
"""Generates the Bete Noire HUD icons (24x24 ability icons + 8x8 soul hearts).
Run from the project root:  python3 tools/generate_icons.py
Requires Pillow. Edit the palette / shapes and re-run to restyle."""
import math, os
from PIL import Image, ImageDraw, ImageFilter

S = 8            # supersampling
N = 24           # final icon size
OUT = "src/main/resources/assets/betenoire/textures/gui"

PINK   = (255, 105, 190, 255)
HOT    = (255, 70, 160, 255)
LIGHT  = (255, 208, 235, 255)
WHITE  = (255, 244, 250, 255)
PURPLE = (160, 70, 215, 255)
DEEP   = (92, 22, 84, 255)
BLACK  = (10, 6, 14, 255)

def u(v): return int(round(v * S))
def pts(seq): return [(u(x), u(y)) for x, y in seq]

def new_icon(n=N):
    img = Image.new("RGBA", (n * S, n * S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # vertical gradient background inside a rounded frame
    bg = Image.new("RGBA", img.size)
    bd = ImageDraw.Draw(bg)
    for y in range(n * S):
        t = y / (n * S)
        c = (int(44 - 28 * t), int(14 - 8 * t), int(58 - 30 * t), 255)
        bd.line([(0, y), (n * S, y)], fill=c)
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle([u(0.5), u(0.5), u(n - 0.5), u(n - 0.5)], radius=u(3.2 if n > 20 else 2.4), fill=255)
    img.paste(bg, (0, 0), mask)
    return img

def frame(img, n=N):
    d = ImageDraw.Draw(img)
    r = 3.2 if n > 20 else 2.4
    w = 1.1 if n > 20 else 0.9
    d.rounded_rectangle([u(0.6), u(0.6), u(n - 0.6), u(n - 0.6)], radius=u(r), outline=PINK, width=u(w))
    if n > 20:
        d.rounded_rectangle([u(1.9), u(1.9), u(n - 1.9), u(n - 1.9)], radius=u(2.2), outline=DEEP, width=u(0.5))

def glow(img, layer, radius=1.6, strength=1):
    g = layer.filter(ImageFilter.GaussianBlur(u(radius)))
    for _ in range(strength):
        img.alpha_composite(g)

def finish(img, name, n=N, sub="ability"):
    out = img.resize((n, n), Image.LANCZOS)
    path = os.path.join(OUT, sub) if sub else OUT
    os.makedirs(path, exist_ok=True)
    out.save(os.path.join(path, name + ".png"))
    return out

def spear(d, start, tip, head_len=3.4, head_w=1.7, shaft=LIGHT, head=PINK, width=0.95):
    sx, sy = start; tx, ty = tip
    L = math.hypot(tx - sx, ty - sy); dx, dy = (tx - sx) / L, (ty - sy) / L
    bx, by = tx - dx * head_len, ty - dy * head_len
    px, py = -dy * head_w, dx * head_w
    d.line(pts([start, (bx, by)]), fill=shaft, width=u(width))
    poly = [(tx, ty), (bx + px, by + py), (bx - dx * 0.8, by - dy * 0.8), (bx - px, by - py)]
    d.polygon(pts(poly), fill=head, outline=LIGHT)

def heart(d, cx, cy, s, fill, outline=None):
    d.ellipse([u(cx - 0.5 * s * 0.98), u(cy - 0.45 * s), u(cx + 0.02 * s), u(cy + 0.1 * s)], fill=fill)
    d.ellipse([u(cx - 0.02 * s), u(cy - 0.45 * s), u(cx + 0.5 * s * 0.98), u(cy + 0.1 * s)], fill=fill)
    d.polygon(pts([(cx - 0.5 * s, cy - 0.12 * s), (cx + 0.5 * s, cy - 0.12 * s), (cx, cy + 0.52 * s)]), fill=fill)

# ----------------------------------------------------------------- 1 Kleptophobia
def kleptophobia():
    img = new_icon()
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0)); ld = ImageDraw.Draw(layer)
    heart(ld, 9.3, 14.2, 9.0, HOT)
    glow(img, layer, 1.4, 2)
    d = ImageDraw.Draw(img)
    heart(d, 9.3, 14.2, 9.0, HOT)
    d.ellipse([u(6.4), u(10.9), u(8.4), u(12.6)], fill=LIGHT)          # soul highlight
    spear(d, (4.0, 20.5), (20.8, 3.4))
    frame(img)
    return finish(img, "kleptophobia")

# ----------------------------------------------------------------- 2 Mnemophobia
def mnemophobia():
    img = new_icon(); d = ImageDraw.Draw(img)
    for r, c in ((9.2, DEEP), (7.4, PURPLE), (5.6, DEEP)):                # hypnosis rings
        d.ellipse([u(12 - r), u(12 - r), u(12 + r), u(12 + r)], outline=c, width=u(0.55))
    top, bot = [], []
    for i in range(-20, 21):
        t = i / 20
        top.append((12 + 8.8 * t, 12 - 4.8 * (1 - t * t)))
        bot.append((12 + 8.8 * t, 12 + 4.8 * (1 - t * t)))
    eye = top + bot[::-1]
    d.polygon(pts(eye), fill=WHITE, outline=PINK)
    d.line(pts(top + [bot[-1]]), fill=PINK, width=u(0.8))
    d.line(pts(bot + [top[0]]), fill=PINK, width=u(0.8))
    d.ellipse([u(8.6), u(8.6), u(15.4), u(15.4)], fill=PINK)             # iris
    d.ellipse([u(9.4), u(9.4), u(14.6), u(14.6)], outline=HOT, width=u(0.5))
    d.ellipse([u(11.0), u(9.2), u(13.0), u(14.8)], fill=BLACK)           # slit pupil
    d.ellipse([u(10.0), u(9.7), u(11.1), u(10.9)], fill=WHITE)           # shine
    frame(img)
    return finish(img, "mnemophobia")

# ----------------------------------------------------------------- 3 Basophobia
def basophobia():
    img = new_icon()
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0)); ld = ImageDraw.Draw(layer)
    ld.polygon(pts([(10.2, 3.5), (13.8, 3.5), (13.8, 10), (17.8, 10), (12, 17), (6.2, 10), (10.2, 10)]), fill=HOT)
    glow(img, layer, 1.5, 2)
    d = ImageDraw.Draw(img)
    for x in (5.2, 18.8):                                                # speed lines
        d.line(pts([(x, 4.5), (x, 10)]), fill=PURPLE, width=u(0.8))
    arrow = [(10.2, 3.5), (13.8, 3.5), (13.8, 10), (17.8, 10), (12, 17), (6.2, 10), (10.2, 10)]
    d.polygon(pts(arrow), fill=PINK, outline=LIGHT)
    d.line(pts([(3.4, 19.4), (20.6, 19.4)]), fill=LIGHT, width=u(1.0))     # ground
    d.ellipse([u(5.2), u(18.2), u(18.8), u(20.8)], outline=PINK, width=u(0.6))   # shockwave
    for a, b in (((12, 19.4), (8.2, 21.7)), ((12, 19.4), (15.8, 21.7)), ((12, 19.4), (12, 21.9))):
        d.line(pts([a, b]), fill=PINK, width=u(0.6))
    frame(img)
    return finish(img, "basophobia")

# ----------------------------------------------------------------- 5 Aicophobia
def aicophobia():
    img = new_icon(); d = ImageDraw.Draw(img)
    d.ellipse([u(5), u(5), u(19), u(19)], outline=PINK, width=u(0.9))
    d.ellipse([u(8.4), u(8.4), u(15.6), u(15.6)], outline=PURPLE, width=u(0.7))
    for a, b in (((12, 2.8), (12, 6.2)), ((12, 17.8), (12, 21.2)), ((2.8, 12), (6.2, 12)), ((17.8, 12), (21.2, 12))):
        d.line(pts([a, b]), fill=PINK, width=u(0.9))
    d.ellipse([u(11.2), u(11.2), u(12.8), u(12.8)], fill=HOT)
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0)); ld = ImageDraw.Draw(layer)
    spear(ld, (21.2, 3.0), (11.6, 12.4), head=HOT)
    glow(img, layer, 1.2, 2)
    d = ImageDraw.Draw(img)
    spear(d, (21.2, 3.0), (11.6, 12.4))
    frame(img)
    return finish(img, "aicophobia")

# ----------------------------------------------------------------- 6 Rhabdophobia
def star4(d, cx, cy, r, fill):
    d.polygon(pts([(cx, cy - r), (cx + r * 0.28, cy - r * 0.28), (cx + r, cy), (cx + r * 0.28, cy + r * 0.28),
                   (cx, cy + r), (cx - r * 0.28, cy + r * 0.28), (cx - r, cy), (cx - r * 0.28, cy - r * 0.28)]), fill=fill)

def rhabdophobia():
    img = new_icon(); d = ImageDraw.Draw(img)
    box = [u(3.2), u(8.7), u(20.8), u(26.3)]                              # dome circle, centre (12, 17.5)
    d.pieslice(box, 180, 270, fill=WHITE)                                 # left half: light
    d.pieslice(box, 270, 360, fill=BLACK)                                 # right half: inverted
    d.arc(box, 180, 270, fill=BLACK, width=u(0.9))
    d.arc(box, 270, 360, fill=WHITE, width=u(0.9))
    d.line(pts([(12, 8.7), (12, 17.5)]), fill=PINK, width=u(0.7))
    # inverted spear flying in, split-coloured
    d.line(pts([(7.2, 13.8), (11.4, 13.8)]), fill=BLACK, width=u(0.9))
    d.polygon(pts([(5.6, 13.8), (7.6, 12.6), (7.6, 15.0)]), fill=BLACK)
    d.line(pts([(12.6, 13.8), (16.8, 13.8)]), fill=WHITE, width=u(0.9))
    d.polygon(pts([(18.4, 13.8), (16.4, 12.6), (16.4, 15.0)]), fill=WHITE)
    d.line(pts([(2.8, 17.6), (21.2, 17.6)]), fill=PINK, width=u(1.0))
    star4(d, 5.0, 5.2, 2.0, LIGHT); star4(d, 19.2, 6.0, 1.5, PINK); star4(d, 17.6, 3.8, 0.9, LIGHT)
    d.ellipse([u(4.6), u(19.2), u(19.4), u(21.6)], outline=DEEP, width=u(0.5))
    frame(img)
    return finish(img, "rhabdophobia")


# ----------------------------------------------------------------- weapon icons (16x16)
def weapon_fists():
    n = 16
    img = new_icon(n); d = ImageDraw.Draw(img)
    d.rounded_rectangle([u(4), u(5), u(12.4), u(12.2)], radius=u(1.6), fill=PINK, outline=LIGHT, width=u(0.5))
    for x in (6.1, 8.2, 10.3):                                           # knuckle lines
        d.line(pts([(x, 5.4), (x, 8.0)]), fill=DEEP, width=u(0.55))
    d.ellipse([u(2.6), u(7.4), u(6.0), u(10.6)], fill=HOT, outline=LIGHT, width=u(0.4))   # thumb
    d.line(pts([(2.2, 3.4), (3.6, 4.6)]), fill=LIGHT, width=u(0.6))     # impact ticks
    d.line(pts([(7.0, 2.4), (7.0, 4.0)]), fill=LIGHT, width=u(0.6))
    d.line(pts([(12.0, 3.4), (10.8, 4.6)]), fill=LIGHT, width=u(0.6))
    frame(img, n)
    return finish(img, "weapon_fists", n, sub="")

def weapon_spear():
    n = 16
    img = new_icon(n)
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0)); ld = ImageDraw.Draw(layer)
    spear(ld, (3.0, 13.2), (13.4, 2.8), head_len=3.0, head_w=1.5, head=HOT)
    glow(img, layer, 1.0, 2)
    d = ImageDraw.Draw(img)
    spear(d, (3.0, 13.2), (13.4, 2.8), head_len=3.0, head_w=1.5, width=0.8)
    frame(img, n)
    return finish(img, "weapon_spear", n, sub="")

def weapon_scythe():
    n = 16
    img = new_icon(n)
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0)); ld = ImageDraw.Draw(layer)
    blade = [(9.6, 3.2), (11.8, 2.8), (13.8, 3.8), (14.6, 6.0), (14.0, 8.6), (12.9, 7.4), (12.8, 5.9), (11.8, 4.8), (10.2, 4.4)]
    ld.polygon(pts(blade), fill=HOT)
    glow(img, layer, 1.0, 2)
    d = ImageDraw.Draw(img)
    d.line(pts([(3.4, 13.4), (10.4, 3.6)]), fill=LIGHT, width=u(0.9))
    d.polygon(pts(blade), fill=PINK, outline=LIGHT)
    frame(img, n)
    return finish(img, "weapon_scythe", n, sub="")

# ----------------------------------------------------------------- soul hearts (8x8, pixel art)
HEART = ["..XX.XX.",
         ".XXXXXXX",
         ".XXXXXXX",
         ".XXXXXXX",
         "..XXXXX.",
         "...XXX..",
         "....X...",
         "........"]
def soul(full):
    img = Image.new("RGBA", (8, 8), (0, 0, 0, 0)); px = img.load()
    for y, row in enumerate(HEART):
        for x, ch in enumerate(row):
            if ch != "X": continue
            px[x, y] = (255, 80, 170, 255) if full else (60, 24, 72, 255)
    if full:
        px[2, 1] = (255, 215, 238, 255); px[3, 1] = (255, 215, 238, 255); px[2, 2] = (255, 215, 238, 255)
    img.save(os.path.join(OUT, "soul_full.png" if full else "soul_empty.png"))

if __name__ == "__main__":
    os.makedirs(os.path.join(OUT, "ability"), exist_ok=True)
    icons = [kleptophobia(), mnemophobia(), basophobia(), aicophobia(), rhabdophobia()]
    weapons = [weapon_fists(), weapon_spear(), weapon_scythe()]
    soul(True); soul(False)
    sheet = Image.new("RGBA", (N * 5 + 6 * 4 + 16 * 3 + 12, N + 8), (20, 20, 24, 255))
    for i, ic in enumerate(icons):
        sheet.alpha_composite(ic, (4 + i * (N + 4), 4))
    for i, ic in enumerate(weapons):
        sheet.alpha_composite(ic, (4 + 5 * (N + 4) + 8 + i * 20, 8))
    sheet.resize((sheet.width * 6, sheet.height * 6), Image.NEAREST).save("/home/claude/icon_preview.png")
    print("icons written to", OUT)
