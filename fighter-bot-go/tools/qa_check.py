"""Pixel-level QA checks over rendered game screenshots."""
from PIL import Image
import os, sys

DIR = sys.argv[1] if len(sys.argv) > 1 else "/workspace/fighterbotgo/screenshots"
issues = []


def load(name):
    return Image.open(os.path.join(DIR, name)).convert("RGB")


def region_has(im, x0, y0, x1, y1, pred, min_count, label):
    n = 0
    px = im.load()
    for y in range(y0, y1, 2):
        for x in range(x0, x1, 2):
            if pred(px[x, y]):
                n += 1
    if n < min_count:
        issues.append(f"{label}: only {n} matching pixels in ({x0},{y0})-({x1},{y1})")
    return n


def is_green(p):
    r, g, b = p
    return g > 130 and g > r + 40 and g > b + 40


def is_whiteish(p):
    r, g, b = p
    return r > 200 and g > 200 and b > 200


def is_cyan(p):
    r, g, b = p
    return b > 150 and g > 150 and r < 140


def is_teal(p):
    r, g, b = p
    return r < 100 and g > 110 and b > 100 and abs(g - b) < 70


def is_redish(p):
    r, g, b = p
    return r > 130 and r > g + 50 and r > b + 40


def is_amber(p):
    r, g, b = p
    return r > 180 and g > 130 and b < 120


def is_dark(p):
    return sum(p) < 180


# ---------------- menu ----------------
menu = load("menu.png")
region_has(menu, 300, 130, 1300, 340, is_whiteish, 200, "menu: logo text pixels")
region_has(menu, 620, 470, 980, 566, is_teal, 300, "menu: FIGHT button")
region_has(menu, 40, 830, 400, 895, is_amber, 50, "menu: credits text")

# ---------------- ladder ----------------
ladder = load("ladder.png")
region_has(ladder, 700, 100, 900, 170, is_whiteish, 100, "ladder: header text")
# portrait drawn: dark frame + non-flat content inside
region_has(ladder, 238, 232, 310, 306, lambda p: sum(p) < 120, 100, "ladder: portrait frame")
region_has(ladder, 244, 240, 304, 300, lambda p: sum(p) > 150, 40, "ladder: portrait content")

# menu bg: Blender render composited under overlay
mb = load("menu.png").crop((60, 380, 260, 580))
px = list(mb.getdata())
avg = tuple(sum(c[i] for c in px) / len(px) for i in range(3))
dev = sum(abs(c[0]-avg[0]) + abs(c[1]-avg[1]) + abs(c[2]-avg[2]) for c in px) / len(px)
if dev < 1.5:
    issues.append(f"menu: background looks flat (dev {dev:.1f}) - Blender bg not drawn")

# ---------------- workshop ----------------
ws = load("workshop.png")
region_has(ws, 240, 160, 700, 200, is_amber, 50, "workshop: credits text")
region_has(ws, 1150, 240, 1350, 320, lambda p: sum(p) > 260, 200, "workshop: buy buttons")

# ---------------- fight intro ----------------
fi = load("fight_intro.png")
region_has(fi, 40, 42, 560, 84, is_green, 150, "fight: player HP bar")
region_has(fi, 40, 40, 560, 90, is_whiteish, 20, "fight: player name text")
region_has(fi, 1040, 14, 1560, 60, is_whiteish, 20, "fight: rival name text")
region_has(fi, 740, 30, 860, 92, is_whiteish, 50, "fight: timer digits")
region_has(fi, 620, 350, 980, 500, is_amber, 300, "fight: ROUND 1 announcement")
# robots visible
region_has(fi, 400, 500, 700, 790, is_teal, 150, "fight: player bot body")
region_has(fi, 900, 500, 1250, 790, is_redish, 100, "fight: rival bot body (SCRAPPY)")
# buttons
region_has(fi, 1230, 730, 1350, 850, is_teal, 100, "fight: JAB button")
region_has(fi, 1400, 650, 1540, 790, lambda p: p[0] > 120 and p[0] > p[2], 100, "fight: HOOK button")
region_has(fi, 60, 710, 180, 850, lambda p: sum(p) > 180, 200, "fight: LEFT move button")

# ---------------- sequence frame: motion ----------------
seqs = sorted(f for f in os.listdir(DIR) if f.startswith("seq_"))
if len(seqs) < 10:
    issues.append(f"sequence: only {len(seqs)} frames")
mid = load("fight_mid.png")
region_has(mid, 200, 400, 1400, 800, lambda p: sum(p) > 90, 5000, "fight mid: scene not black")

# special shot
sp = load("fight_special.png")
region_has(sp, 300, 300, 1300, 800, is_cyan, 60, "special: cyan glow/particles")

# KO shot
ko = load("fight_ko.png")
region_has(ko, 500, 300, 1100, 560, is_redish, 150, "KO: K.O. announcement red text")

# block shot
bl = load("fight_block.png")
region_has(bl, 430, 730, 580, 870, lambda p: sum(p) > 200, 150, "block: GUARD button lit")

# ---------------- brightness sanity ----------------
for name in ["menu.png", "ladder.png", "workshop.png", "fight_intro.png", "fight_mid.png"]:
    im = load(name).resize((80, 45))
    avg = sum(sum(p) for p in im.getdata()) / (80 * 45 * 3)
    if avg < 12:
        issues.append(f"{name}: nearly black (avg {avg:.1f})")
    if avg > 220:
        issues.append(f"{name}: nearly white (avg {avg:.1f})")

print("QA CHECKS COMPLETE")
if issues:
    print(f"{len(issues)} ISSUES:")
    for i in issues:
        print("  -", i)
else:
    print("ALL VISUAL CHECKS PASS")
