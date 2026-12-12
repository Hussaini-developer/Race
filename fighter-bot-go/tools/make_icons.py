"""Generate launcher icons: robot head emblem on dark circuit background."""
import math, os
from PIL import Image, ImageDraw, ImageFilter

OUT = os.path.join(os.path.dirname(__file__), "app", "src", "main", "res")


def gradient_bg(size, top=(24, 28, 46), bottom=(10, 12, 22)):
    img = Image.new("RGB", (size, size))
    d = ImageDraw.Draw(img)
    for y in range(size):
        f = y / (size - 1)
        c = tuple(int(top[i] + (bottom[i] - top[i]) * f) for i in range(3))
        d.line([(0, y), (size, y)], fill=c)
    return img


def draw_icon(size, rounded):
    img = gradient_bg(size).convert("RGBA")
    d = ImageDraw.Draw(img)

    s = size / 108.0  # design at 108dp

    if rounded:
        mask = Image.new("L", (size, size), 0)
        md = ImageDraw.Draw(mask)
        md.rounded_rectangle([0, 0, size - 1, size - 1], radius=int(size * 0.18), fill=255)
        img.putalpha(mask)

    # faint circuit traces
    trace = (60, 78, 110, 90)
    for i in range(6):
        y = size * (0.12 + 0.13 * i)
        d.line([(0, y), (size * 0.28, y), (size * 0.34, y + size * 0.05), (size * 0.46, y + size * 0.05)], fill=trace, width=max(1, int(s * 0.8)))
        x = size * (0.15 + 0.14 * i)
        d.line([(x, size), (x, size * 0.78), (x + size * 0.05, size * 0.72), (x + size * 0.05, size * 0.62)], fill=trace, width=max(1, int(s * 0.8)))

    cx = size * 0.5

    # glow behind head
    glow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse([cx - size * 0.34, size * 0.16, cx + size * 0.34, size * 0.84], fill=(0, 190, 255, 60))
    glow = glow.filter(ImageFilter.GaussianBlur(size * 0.08))
    img = Image.alpha_composite(img, glow)
    d = ImageDraw.Draw(img)

    steel = (168, 180, 200)
    steel_hi = (215, 228, 245)
    steel_lo = (96, 106, 128)
    dark = (34, 38, 52)
    visor = (80, 240, 255)

    # head: rounded helmet
    hw, hh = size * 0.40, size * 0.34
    hx0, hy0 = cx - hw / 2, size * 0.24
    hx1, hy1 = cx + hw / 2, hy0 + hh
    d.rounded_rectangle([hx0, hy0, hx1, hy1], radius=int(hh * 0.42), fill=steel, outline=dark, width=max(1, int(s * 1.4)))
    # top plate highlight
    d.rounded_rectangle([hx0 + size * 0.03, hy0 + size * 0.02, hx1 - size * 0.03, hy0 + hh * 0.34],
                        radius=int(hh * 0.3), fill=steel_hi)
    # side bolts
    for bx in (hx0 + size * 0.035, hx1 - size * 0.035):
        d.ellipse([bx - s * 2.2, hy1 - hh * 0.28 - s * 2.2, bx + s * 2.2, hy1 - hh * 0.28 + s * 2.2], fill=steel_lo)
    # visor
    vx0, vy0 = hx0 + size * 0.045, hy0 + hh * 0.42
    vx1, vy1 = hx1 - size * 0.045, hy0 + hh * 0.72
    d.rounded_rectangle([vx0, vy0, vx1, vy1], radius=int((vy1 - vy0) * 0.5), fill=(8, 20, 30))
    # visor glow eye strip
    vg = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    vgd = ImageDraw.Draw(vg)
    vgd.rounded_rectangle([vx0 + size * 0.012, vy0 + (vy1 - vy0) * 0.18, vx1 - size * 0.012, vy1 - (vy1 - vy0) * 0.18],
                          radius=int((vy1 - vy0) * 0.4), fill=visor + (255,))
    vg = vg.filter(ImageFilter.GaussianBlur(size * 0.015))
    img = Image.alpha_composite(img, vg)
    d = ImageDraw.Draw(img)
    vgd = ImageDraw.Draw(img)
    vgd.rounded_rectangle([vx0 + size * 0.02, vy0 + (vy1 - vy0) * 0.30, vx1 - size * 0.02, vy1 - (vy1 - vy0) * 0.30],
                          radius=int((vy1 - vy0) * 0.28), fill=(220, 255, 255, 230))
    # "V" scanline notch in visor
    mid = (vx0 + vx1) / 2
    vgd.line([(mid - size * 0.03, vy0 + (vy1 - vy0) * 0.3), (mid, vy1 - (vy1 - vy0) * 0.3), (mid + size * 0.03, vy0 + (vy1 - vy0) * 0.3)],
             fill=(8, 20, 30), width=max(1, int(s * 1.1)))
    d = ImageDraw.Draw(img)

    # antenna
    ax = cx
    d.line([(ax, hy0), (ax, hy0 - size * 0.075)], fill=dark, width=max(2, int(s * 2.0)))
    d.ellipse([ax - s * 3, hy0 - size * 0.075 - s * 3, ax + s * 3, hy0 - size * 0.075 + s * 3], fill=visor)

    # jaw / chin plate
    jw = hw * 0.52
    d.rounded_rectangle([cx - jw / 2, hy1 - s * 1, cx + jw / 2, hy1 + size * 0.075],
                        radius=int(s * 3), fill=steel_lo, outline=dark, width=max(1, int(s * 1.1)))
    # mouth grille
    for i in range(3):
        gy = hy1 + size * 0.012 + i * size * 0.018
        d.line([cx - jw * 0.30, gy, cx + jw * 0.30, gy], fill=dark, width=max(1, int(s * 1.0)))

    # shoulders hint at bottom
    d.rounded_rectangle([cx - size * 0.36, hy1 + size * 0.06, cx - size * 0.14, size], radius=int(s * 6), fill=steel_lo)
    d.rounded_rectangle([cx + size * 0.14, hy1 + size * 0.06, cx + size * 0.36, size], radius=int(s * 6), fill=steel_lo)

    return img


densities = {"mipmap-mdpi": 48, "mipmap-hdpi": 72, "mipmap-xhdpi": 96,
             "mipmap-xxhdpi": 144, "mipmap-xxxhdpi": 192}
for folder, px in densities.items():
    p = os.path.join(OUT, folder)
    os.makedirs(p, exist_ok=True)
    draw_icon(px, True).save(os.path.join(p, "ic_launcher.png"))
draw_icon(512, True).save(os.path.join(os.path.dirname(__file__), "app", "src", "main", "ic_launcher_512.png"))
print("icons done")
