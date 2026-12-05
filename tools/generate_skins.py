#!/usr/bin/env python3
"""Generates Bete Noire's player skins (hair pinkness 0..7) and Akumu's slime texture.
Run from the project root:  python3 tools/generate_skins.py     (needs Pillow)

Reference (Glitchtale wiki): 14-year-old girl, fair skin, hot-pink eyes, brown bob-cut with pink highlights at the
bottom and the left side falling over half her face. Turtleneck: lavender top half, light pink bottom half.
Torn magenta knee-length skirt, bright lavender leggings, brown knee-high boots. Her hair turns pinker as she
absorbs souls and is completely pink when she uses Rhabdophobia or is close to death.
Akumu: hot-pink blob, black sclera with light-pink pupils, wide jagged grin.

The arms are painted with every row uniform across the arm, so the same skin looks right on both the
wide (Steve) and slim (Alex) player models."""
import os
from PIL import Image

OUT = "src/main/resources/assets/betenoire/textures"

def rgb(h): return ((h >> 16) & 255, (h >> 8) & 255, h & 255, 255)
SKIN      = rgb(0xF3D6BF); SKIN_SH = rgb(0xE3BFA6)
BROWN     = [rgb(0x6B4430), rgb(0x5C3A28), rgb(0x7A4F37)]
PINK_HAIR = [rgb(0xFF5AAE), rgb(0xF2459C), rgb(0xFF78BE)]
EYE_PINK  = rgb(0xFF3FA0); EYE_DARK = rgb(0xB01870); WHITE = rgb(0xFFF4FA); LASH = rgb(0x8A3A66)
MOUTH     = rgb(0xC9707F)
LAV       = rgb(0xBEA0E6); LAV_D = rgb(0xA886D6); LAV_L = rgb(0xCDB6EE)
SWEATER_P = rgb(0xFFB6D6); SWEATER_PD = rgb(0xF29BC2)
MAGENTA   = rgb(0xC8288C); MAGENTA_D = rgb(0xA81D74); MAGENTA_L = rgb(0xDC45A2)
LEGGING   = rgb(0xB48CF0); LEGGING_D = rgb(0x9C74DC)
BOOT      = rgb(0x784E30); BOOT_D = rgb(0x5B3A22); BOOT_L = rgb(0x93653F); SOLE = rgb(0x33200F)
CLEAR     = (0, 0, 0, 0)

def lerp(a, b, t): return tuple(int(round(a[i] * (1 - t) + b[i] * t)) for i in range(4))
def clamp(v, lo=0.0, hi=1.0): return max(lo, min(hi, v))

class Skin:
    def __init__(self): self.im = Image.new("RGBA", (64, 64), CLEAR); self.px = self.im.load()
    def p(self, x, y, c):
        if 0 <= x < 64 and 0 <= y < 64: self.px[x, y] = c
    def rect(self, x, y, w, h, c):
        for j in range(h):
            for i in range(w): self.p(x + i, y + j, c)

def faces(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

def hair_weight(row, rows, f, full):
    """0 = brown, 1 = pink. The pink climbs the hair from the tips as f grows."""
    if full: return 1.0
    h = row / max(1, rows - 1)                    # 0 at the crown, 1 at the tips
    return clamp((h - (1 - f)) / 0.22 + 0.5)

def hair_colour(col, row, rows, f, full):
    n = (col * 3 + row * 5) % 3
    return lerp(BROWN[n], PINK_HAIR[n], hair_weight(row, rows, f, full))

def make_skin(level):
    full = level >= 7
    f = 0.14 + 0.86 * (min(level, 6) / 6.0) * 0.92          # pink fraction of the hair
    s = Skin()
    H = faces(0, 0, 8, 8, 8); HAT = faces(32, 0, 8, 8, 8)

    # ---------------- head (base)
    for name, (x, y, w, h) in H.items(): s.rect(x, y, w, h, SKIN)
    fx, fy, _, _ = H["front"]
    for c in range(8): s.p(fx + c, fy + 7, SKIN_SH)                       # chin shadow
    x, y, w, h = H["top"]
    for r in range(h):
        for c in range(w): s.p(x + c, y + r, hair_colour(c, r, 16, f * 0.8, full))   # crown: pinkest last
    x, y, w, h = H["back"]
    for r in range(8):
        for c in range(8): s.p(x + c, y + r, hair_colour(c, r, 8, f, full))
    x, y, w, h = H["right"]                                               # cols 0..7 = back..front
    for r in range(8):
        for c in range(8):
            if c <= 5 or r <= 2: s.p(x + c, y + r, hair_colour(c, r, 8, f, full))
    x, y, w, h = H["left"]                                                # cols 0..7 = front..back
    for r in range(8):
        for c in range(8):
            if c >= 2 or r <= 4: s.p(x + c, y + r, hair_colour(c, r, 8, f, full))   # left lock falls over the face
    # face
    for c in range(8):                                                    # bangs
        s.p(fx + c, fy + 0, hair_colour(c, 0, 8, f, full)); s.p(fx + c, fy + 1, hair_colour(c, 1, 8, f, full))
    s.p(fx + 0, fy + 1, SKIN); s.p(fx + 1, fy + 1, hair_colour(1, 1, 8, f, full))
    for r, cols in ((2, (5, 6, 7)), (3, (5, 6, 7)), (4, (5, 6, 7)), (5, (6, 7))):   # half the left side of her face
        for c in cols: s.p(fx + c, fy + r, hair_colour(c, r, 8, f, full))
    for c in (1, 2): s.p(fx + c, fy + 3, LASH)                            # right eye (viewer's left)
    s.p(fx + 1, fy + 4, WHITE); s.p(fx + 1, fy + 5, WHITE)
    s.p(fx + 2, fy + 4, EYE_PINK); s.p(fx + 2, fy + 5, EYE_DARK)
    s.p(fx + 5, fy + 5, EYE_PINK)                                         # sliver of the hidden left eye
    s.p(fx + 3, fy + 6, MOUTH); s.p(fx + 4, fy + 6, MOUTH)

    # ---------------- hat layer: fuller bob and fringe
    x, y, w, h = HAT["top"]
    for r in range(h):
        for c in range(w): s.p(x + c, y + r, hair_colour(c, r, 16, f * 0.8, full))
    x, y, w, h = HAT["back"]
    for r in range(7):
        for c in range(8): s.p(x + c, y + r, hair_colour(c + 1, r, 8, f, full))
    for name, ranges in (("right", range(0, 6)), ("left", range(2, 8))):
        x, y, w, h = HAT[name]
        for r in range(7):
            for c in ranges: s.p(x + c, y + r, hair_colour(c + 2, r, 8, f, full))
    hx, hy, _, _ = HAT["front"]
    for c in range(8): s.p(hx + c, hy + 0, hair_colour(c + 1, 0, 8, f, full))
    for c in (0, 1, 2, 3, 4): s.p(hx + c, hy + 1, hair_colour(c, 1, 8, f, full))
    for r in range(2, 6):
        for c in (6, 7): s.p(hx + c, hy + r, hair_colour(c, r, 8, f, full))

    # ---------------- body: turtleneck (lavender top half, light pink bottom half)
    B = faces(16, 16, 8, 12, 4); J = faces(16, 32, 8, 12, 4)
    for name, (x, y, w, h) in B.items():
        for r in range(h):
            col = LAV if r < 6 else SWEATER_P
            if r == 5: col = LAV_D if r < 6 else col                      # fold between the two tones
            if r == 6: col = SWEATER_PD
            s.rect(x, y + r, w, 1, col)
    for name in ("front", "back", "left", "right"):                       # folded collar + skirt waist (jacket layer)
        x, y, w, h = J[name]
        s.rect(x, y, w, 1, LAV_L)
        for r in range(9, 12):
            for c in range(w):
                s.p(x + c, y + r, MAGENTA if (c + r) % 4 else MAGENTA_D)
    # ---------------- arms: uniform per row so slim and wide models both look right
    for (au, av) in ((40, 16), (32, 48)):
        A = faces(au, av, 4, 12, 4)
        for name, (x, y, w, h) in A.items():
            if name in ("top", "bottom"):
                s.rect(x, y, w, h, LAV if name == "top" else SKIN); continue
            for r in range(h):
                col = LAV if r < 8 else (LAV_D if r == 8 else SKIN)
                s.rect(x, y + r, w, 1, col)
    # ---------------- legs: lavender leggings, brown knee-high boots, torn magenta skirt on the overlay
    for (lu, lv, ou, ov) in ((0, 16, 0, 32), (16, 48, 0, 48)):
        L = faces(lu, lv, 4, 12, 4); O = faces(ou, ov, 4, 12, 4)
        for name, (x, y, w, h) in L.items():
            if name in ("top", "bottom"):
                s.rect(x, y, w, h, LEGGING if name == "top" else SOLE); continue
            for r in range(h):
                if r < 6: col = LEGGING if r % 3 else LEGGING_D
                elif r == 6: col = BOOT_L
                elif r == 11: col = SOLE
                else: col = BOOT if r % 2 else BOOT_D
                s.rect(x, y + r, w, 1, col)
        for name in ("front", "back", "left", "right"):
            x, y, w, h = O[name]
            for c in range(w):
                hem = 4 + ((c * 7 + (1 if name in ("back", "left") else 0) * 3) % 3)       # ragged, torn hem
                for r in range(hem + 1 if hem < 6 else 6):
                    s.p(x + c, y + r, MAGENTA if (c + r) % 3 else MAGENTA_L if r < 2 else MAGENTA_D)
        x, y, w, h = O["top"]; s.rect(x, y, w, h, MAGENTA)
    return s.im

def front_preview(im):
    """Flat front view (head, body, arms, legs with overlays) for eyeballing the design."""
    canvas = Image.new("RGBA", (16, 32), (24, 20, 30, 255))
    def blit(src_box, dst):
        canvas.alpha_composite(im.crop(src_box), dst)
    blit((8, 8, 16, 16), (4, 0)); blit((40, 8, 48, 16), (4, 0))            # head + hat
    blit((20, 20, 28, 32), (4, 8)); blit((20, 36, 28, 48), (4, 8))          # body + jacket
    blit((44, 20, 48, 32), (0, 8)); blit((36, 52, 40, 64), (12, 8))         # arms
    blit((4, 20, 8, 32), (4, 20)); blit((4, 36, 8, 48), (4, 20))            # right leg + overlay
    blit((20, 52, 24, 64), (8, 20)); blit((4, 52, 8, 64), (8, 20))          # left leg + overlay
    return canvas

# ---------------------------------------------------------------- Akumu (vanilla slime UV layout, 64x32)
def make_akumu():
    im = Image.new("RGBA", (64, 32), CLEAR); px = im.load()
    def fill(x, y, w, h, c):
        for j in range(h):
            for i in range(w): px[x + i, y + j] = c
    def box(u, v, w, h, d, face_colours):
        F = faces(u, v, w, h, d)
        for k, (x, y, fw, fh) in F.items(): fill(x, y, fw, fh, face_colours.get(k, face_colours["all"]))
    PINK_O = (255, 110, 200, 150); PINK_OL = (255, 170, 225, 170)
    box(0, 0, 8, 8, 8, {"all": PINK_O, "top": PINK_OL})                     # outer, translucent shell
    for i in range(0, 8):                                                   # glossy streak on the front of the shell
        if 8 + 1 + i < 16: px[8 + 1 + i % 3, 8 + 1 + i] = PINK_OL
    HOT = (255, 64, 160, 255); HOT_L = (255, 120, 195, 255); HOT_D = (220, 40, 130, 255)
    box(0, 16, 6, 6, 6, {"all": HOT, "top": HOT_L, "bottom": HOT_D})       # inner body
    fx, fy = 6, 22                                                          # its front face: the grin
    px[fx + 0, fy + 3] = (60, 0, 40, 255); px[fx + 5, fy + 3] = (60, 0, 40, 255)
    for c in range(6): px[fx + c, fy + 4] = (60, 0, 40, 255)
    for c in range(6): px[fx + c, fy + 5] = (255, 250, 252, 255) if c % 2 else (60, 0, 40, 255)   # jagged teeth
    BLACK = (10, 4, 14, 255); PUPIL = (255, 170, 215, 255)
    box(32, 0, 2, 2, 2, {"all": BLACK}); px[35, 3] = PUPIL                  # right eye (viewer's left): pupil lower-right
    box(32, 4, 2, 2, 2, {"all": BLACK}); px[34, 7] = PUPIL                  # left eye: pupil lower-left
    box(32, 8, 1, 1, 1, {"all": (60, 0, 40, 255)})                          # mouth block
    return im

if __name__ == "__main__":
    os.makedirs(os.path.join(OUT, "skin"), exist_ok=True); os.makedirs(os.path.join(OUT, "entity"), exist_ok=True)
    previews = []
    for level in range(8):
        im = make_skin(level)
        im.save(os.path.join(OUT, "skin", f"bete_{level}.png"))
        previews.append(front_preview(im))
    make_akumu().save(os.path.join(OUT, "entity", "akumu.png"))
    sheet = Image.new("RGBA", (16 * 8 + 9, 34), (24, 20, 30, 255))
    for i, pv in enumerate(previews): sheet.alpha_composite(pv, (1 + i * 17, 1))
    sheet.resize((sheet.width * 8, sheet.height * 8), Image.NEAREST).save("/home/claude/skin_preview.png")
    am = make_akumu().resize((256, 128), Image.NEAREST); am.save("/home/claude/akumu_preview.png")
    print("skins + akumu written")
