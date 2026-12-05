#!/usr/bin/env python3
"""Generates the mod-list icon (128x128): Akumu's grin over Bete's pink soul and spear. Needs Pillow."""
import math, os
from PIL import Image, ImageDraw, ImageFilter

S = 4; N = 128
def u(v): return int(round(v * S))
OUT = "src/main/resources/assets/betenoire/icon.png"

img = Image.new("RGBA", (N * S, N * S), (0, 0, 0, 0))
bg = Image.new("RGBA", img.size)
bd = ImageDraw.Draw(bg)
for y in range(N * S):
    t = y / (N * S)
    bd.line([(0, y), (N * S, y)], fill=(int(48 - 30 * t), int(12 - 6 * t), int(64 - 34 * t), 255))
mask = Image.new("L", img.size, 0)
ImageDraw.Draw(mask).rounded_rectangle([u(2), u(2), u(126), u(126)], radius=u(18), fill=255)
img.paste(bg, (0, 0), mask)

# soft pink glow behind everything
glow = Image.new("RGBA", img.size, (0, 0, 0, 0))
gd = ImageDraw.Draw(glow)
gd.ellipse([u(24), u(30), u(104), u(110)], fill=(255, 70, 170, 150))
img.alpha_composite(glow.filter(ImageFilter.GaussianBlur(u(14))))

d = ImageDraw.Draw(img)
# Akumu: rounded pink blob
d.rounded_rectangle([u(26), u(36), u(102), u(108)], radius=u(26), fill=(255, 70, 160, 255))
d.rounded_rectangle([u(32), u(40), u(96), u(70)], radius=u(18), fill=(255, 125, 198, 120))   # highlight
# eyes: black with light-pink pupils
for cx, px in ((48, 1), (80, -1)):
    d.ellipse([u(cx - 11), u(58), u(cx + 11), u(84)], fill=(12, 5, 16, 255))
    d.ellipse([u(cx + px * 2 - 4), u(70), u(cx + px * 2 + 4), u(80)], fill=(255, 175, 220, 255))
# jagged grin
d.polygon([(u(36), u(88)), (u(92), u(88)), (u(88), u(96)), (u(40), u(96))], fill=(60, 0, 40, 255))
teeth = [(40, 96), (48, 96), (52, 102), (56, 96), (64, 96), (68, 103), (72, 96), (80, 96), (84, 102), (88, 96)]
d.polygon([(u(x), u(y)) for x, y in teeth], fill=(255, 250, 252, 255))
# soul heart (top-right) and spear (diagonal)
def heart(cx, cy, s, fill):
    d.ellipse([u(cx - s * 0.5), u(cy - s * 0.45), u(cx + s * 0.02), u(cy + s * 0.1)], fill=fill)
    d.ellipse([u(cx - s * 0.02), u(cy - s * 0.45), u(cx + s * 0.5), u(cy + s * 0.1)], fill=fill)
    d.polygon([(u(cx - s * 0.5), u(cy - s * 0.12)), (u(cx + s * 0.5), u(cy - s * 0.12)), (u(cx), u(cy + s * 0.55))], fill=fill)
heart(100, 30, 26, (255, 215, 238, 255))
heart(100, 30, 18, (255, 70, 160, 255))
d.line([(u(14), u(118)), (u(112), u(18))], fill=(255, 220, 240, 255), width=u(3))
d.polygon([(u(116), u(14)), (u(100), u(18)), (u(110), u(28))], fill=(255, 110, 190, 255), outline=(255, 235, 245, 255))
d.rounded_rectangle([u(2), u(2), u(126), u(126)], radius=u(18), outline=(255, 90, 185, 255), width=u(3))

os.makedirs(os.path.dirname(OUT), exist_ok=True)
out = img.resize((N, N), Image.LANCZOS)
out.save(OUT)
out.resize((256, 256), Image.NEAREST).save("/home/claude/icon_big.png")
print("icon written")
