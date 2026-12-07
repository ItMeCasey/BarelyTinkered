#!/usr/bin/env python3
"""Station block models: cube layouts plus a hand-painted atlas for each station.

Writes art/stations/<station>_atlas.png and art/stations/<station>_spec.json (cubes and the pixel rectangle each face uses).
The spec is built into a Blockbench project by scripts/station_blockbench.js (run inside Blockbench), which exports the block
model JSON. Every face gets its own rectangle in the atlas, 8 pixels per model unit, painted for the material it is made of.

  python scripts/station_models.py
"""
import json
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(Path(__file__).resolve().parent))
OUT = ROOT / "art" / "stations"
K = 8            # pixels per model unit
GUT = 3          # gutter around every face rectangle, edge-extended so mipmaps do not bleed
ATLAS = 1024


# ---------------------------------------------------------------- painting

def clamp(a):
    return np.clip(a, 0, 255).astype(np.uint8)


def noise(rng, w, h, scale, amp):
    """Smooth value noise in [-amp, amp]."""
    gw, gh = max(2, w // scale + 2), max(2, h // scale + 2)
    grid = np.random.default_rng(rng.randrange(1 << 32)).uniform(-amp, amp, (gh, gw))
    img = Image.fromarray(((grid / amp * 0.5 + 0.5) * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC)
    return (np.asarray(img).astype(np.float32) / 255 - 0.5) * 2 * amp


def base(rgb, w, h):
    out = np.zeros((h, w, 4), np.float32)
    out[..., :3] = rgb
    out[..., 3] = 255
    return out


def bevel(px, light=22, dark=26, width=2):
    h, w = px.shape[:2]
    for i in range(width):
        f = 1 - i / width
        px[i, :, :3] += light * f
        px[:, i, :3] += light * f * 0.7
        px[h - 1 - i, :, :3] -= dark * f
        px[:, w - 1 - i, :3] -= dark * f * 0.7
    return px


def wood(rng, w, h, face, tone=(132, 92, 52), boards=2.0, vertical=False):
    px = base(tone, w, h)
    n = int(round((w if vertical else h) / (boards * K)))
    n = max(1, n)
    length = w if vertical else h
    for b in range(n):
        lo, hi = int(b * length / n), int((b + 1) * length / n)
        shade = rng.uniform(-14, 14)
        warm = rng.uniform(-6, 6)
        sl = (slice(None), slice(lo, hi)) if vertical else (slice(lo, hi), slice(None))
        px[sl][..., 0] += shade + warm
        px[sl][..., 1] += shade
        px[sl][..., 2] += shade - warm
        # grain: long streaks along the board
        g = noise(rng, w, h, 5, 1)
        streak = np.zeros((h, w), np.float32)
        for _ in range(max(3, (hi - lo) // 3)):
            c = rng.randint(lo, max(lo, hi - 1))
            wob = noise(rng, 1, max(w, h) + 2, 9, 2)[:, 0]
            for t in range(length if vertical else w):
                if vertical:
                    x = int(np.clip(c + wob[t], 0, w - 1)) if t < h else 0
                    if t < h:
                        streak[t, x] = rng.uniform(5, 13)
                else:
                    y = int(np.clip(c + wob[t], 0, h - 1))
                    streak[y, t] = rng.uniform(5, 13)
        px[..., :3] -= streak[..., None]
        px[..., :3] += g[..., None] * 3
        # seam between boards
        if b:
            if vertical:
                px[:, lo, :3] -= 44
                px[:, min(w - 1, lo + 1), :3] += 8
            else:
                px[lo, :, :3] -= 44
                px[min(h - 1, lo + 1), :, :3] += 8
        # nails near board ends
        for (nx, ny) in ((3, (lo + hi) // 2), ((w - 4), (lo + hi) // 2)) if not vertical else (((lo + hi) // 2, 3), ((lo + hi) // 2, h - 4)):
            if 1 < nx < w - 2 and 1 < ny < h - 2 and w > 24 and h > 24:
                px[ny, nx, :3] = (46, 40, 36)
                px[ny - 1, nx - 1, :3] += 24
    return bevel(px, 14, 22)


def iron(rng, w, h, face, tone=(78, 82, 92), rivets=True, scratch=True):
    px = base(tone, w, h)
    px[..., :3] += noise(rng, w, h, 4, 7)[..., None]
    gradient = np.linspace(10, -12, h)[:, None]
    px[..., :3] += gradient[..., None]
    if scratch:
        for _ in range(max(2, w * h // 600)):
            x, y = rng.randrange(w), rng.randrange(h)
            ln = rng.randint(4, 14)
            for t in range(ln):
                if 0 <= x + t < w and 0 <= y + t // 4 < h:
                    px[y + t // 4, x + t, :3] += rng.uniform(12, 24)
    if rivets and w > 28 and h > 28:
        for (rx, ry) in ((5, 5), (w - 6, 5), (5, h - 6), (w - 6, h - 6)):
            px[ry - 1:ry + 2, rx - 1:rx + 2, :3] = (58, 60, 68)
            px[ry - 1, rx - 1, :3] = (150, 154, 166)
            px[ry + 1, rx + 1, :3] = (36, 38, 44)
    return bevel(px, 34, 30, 2)


def steel(rng, w, h, face):
    px = iron(rng, w, h, face, tone=(112, 120, 134), rivets=False)
    px[..., :3] += np.linspace(16, -8, h)[:, None, None]
    return px


def blackiron(rng, w, h, face):
    return iron(rng, w, h, face, tone=(40, 42, 50), rivets=False, scratch=True)


def brick(rng, w, h, face, tone=(150, 74, 56), soot=True):
    px = base((70, 64, 62), w, h)               # mortar
    bh, bw = 4 * K // 2 + 2, 9 * K // 2
    y = 0
    row = 0
    while y < h:
        x = -(bw // 2) if row % 2 else 0
        while x < w:
            c = np.array(tone, np.float32) + rng.uniform(-14, 14)
            x0, x1, y0, y1 = max(x + 1, 0), min(x + bw - 1, w), y + 1, min(y + bh - 1, h)
            if x1 > x0 and y1 > y0:
                cell = np.zeros((y1 - y0, x1 - x0, 4), np.float32)
                cell[..., :3] = c
                cell[..., 3] = 255
                cell[..., :3] += noise(rng, x1 - x0, y1 - y0, 3, 9)[..., None]
                cell[0, :, :3] += 16
                cell[-1, :, :3] -= 22
                px[y0:y1, x0:x1] = cell
            x += bw
        y += bh
        row += 1
    if soot:
        px[..., :3] *= np.linspace(1.0, 0.7, h)[:, None, None][::-1]
    return bevel(px, 10, 18, 1)


def stone(rng, w, h, face, tone=(118, 118, 122)):
    px = base(tone, w, h)
    px[..., :3] += noise(rng, w, h, 3, 10)[..., None] + noise(rng, w, h, 9, 8)[..., None]
    for _ in range(max(3, w * h // 900)):
        x, y = rng.randrange(w), rng.randrange(h)
        px[y:y + 2, x:x + rng.randint(3, 9), :3] -= 22
    return bevel(px, 18, 26, 2)


def leather(rng, w, h, face, tone=(110, 68, 40)):
    px = base(tone, w, h)
    px[..., :3] += noise(rng, w, h, 2, 6)[..., None]
    for t in range(4, w - 4, 6):
        px[3, t:t + 3, :3] = (214, 190, 140)
        px[h - 4, t:t + 3, :3] = (214, 190, 140)
    return bevel(px, 10, 20, 2)


def cloth(rng, w, h, face, tone=(168, 44, 48)):
    px = base(tone, w, h)
    for y in range(h):
        for x in range(w):
            wv = ((x // 2 + y // 2) % 2) * 9 - 4
            px[y, x, :3] += wv
    px[..., :3] += noise(rng, w, h, 5, 6)[..., None]
    return bevel(px, 8, 16, 1)


def felt(rng, w, h, face):
    return cloth(rng, w, h, face, tone=(40, 92, 70))


def brass(rng, w, h, face):
    px = base((196, 150, 62), w, h)
    px[..., :3] += noise(rng, w, h, 3, 8)[..., None]
    px[..., :3] += np.linspace(26, -22, h)[:, None, None]
    return bevel(px, 40, 34, 2)


def glow(rng, w, h, face):
    px = base((230, 96, 20), w, h)
    n = noise(rng, w, h, 3, 1)
    px[..., 1] += (n * 70) + 30
    px[..., 0] = 235 + n * 20
    px[..., 2] = 20 + np.abs(n) * 40
    for _ in range(max(2, w * h // 90)):
        x, y = rng.randrange(w), rng.randrange(h)
        px[y:y + 2, x:x + 3, :3] = (255, 222, 120)
    for _ in range(max(2, w * h // 120)):
        x, y = rng.randrange(w), rng.randrange(h)
        px[y:y + 3, x:x + 3, :3] = (120, 30, 10)
    return px


def blueprint(rng, w, h, face):
    px = base((26, 52, 92), w, h)
    px[..., :3] += noise(rng, w, h, 6, 4)[..., None]
    for x in range(0, w, K * 2):
        px[:, x, :3] += 34
    for y in range(0, h, K * 2):
        px[y, :, :3] += 34
    for x in range(0, w, K * 8):
        px[:, x:x + 2, :3] += 24
    for y in range(0, h, K * 8):
        px[y:y + 2, :, :3] += 24
    # a chalk outline of a pickaxe in the middle
    cx, cy = w // 2, h // 2
    for t in range(-34, 35):
        x, y = cx + t, cy - t
        if 1 < x < w - 2 and 1 < y < h - 2:
            px[y:y + 2, x:x + 2, :3] = (190, 205, 230)
    for t in range(-18, 19):
        x, y = cx - 12 + t, cy - 22 - abs(t) // 2
        if 1 < x < w - 2 and 1 < y < h - 2:
            px[y:y + 2, x:x + 2, :3] = (190, 205, 230)
    return bevel(px, 6, 10, 1)


def bark(rng, w, h, face):
    px = base((92, 62, 38), w, h)
    for x in range(w):
        streak = rng.uniform(-10, 8) + (14 if x % rng.randint(3, 6) == 0 else 0) * -1
        px[:, x, :3] += streak
    px[..., :3] += noise(rng, w, h, 3, 8)[..., None]
    for _ in range(max(2, w * h // 500)):
        x, y = rng.randrange(w), rng.randrange(h)
        px[y:y + rng.randint(3, 9), x:x + 1, :3] -= 26
    return bevel(px, 6, 16, 1)


def log_top(rng, w, h, face):
    px = base((176, 128, 78), w, h)
    cx, cy = w / 2, h / 2
    for y in range(h):
        for x in range(w):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            px[y, x, :3] += (6 if int(d / 5) % 2 else -8)
    px[..., :3] += noise(rng, w, h, 4, 5)[..., None]
    rim = 5
    px[:rim, :, :3] = (96, 66, 40)
    px[-rim:, :, :3] = (96, 66, 40)
    px[:, :rim, :3] = (96, 66, 40)
    px[:, -rim:, :3] = (96, 66, 40)
    return px


def water(rng, w, h, face):
    px = base((52, 108, 196), w, h)
    px[..., :3] += noise(rng, w, h, 5, 12)[..., None]
    for _ in range(max(2, w * h // 200)):
        x, y = rng.randrange(w), rng.randrange(h)
        px[y:y + 1, x:x + rng.randint(3, 8), :3] += 40
    return bevel(px, 10, 14, 1)


def glass(rng, w, h, face):
    px = base((150, 200, 214), w, h)
    px[..., :3] += noise(rng, w, h, 6, 8)[..., None]
    for t in range(min(w, h) // 2):
        px[t, t:t + 2, :3] = (240, 250, 255)
    return bevel(px, 24, 18, 2)


def anvil_dark(rng, w, h, face):
    px = iron(rng, w, h, face, tone=(58, 62, 74), rivets=False, scratch=True)
    px[..., :3] += np.linspace(18, -16, h)[:, None, None]
    return bevel(px, 30, 24, 2)


def anvil_steel(rng, w, h, face):
    px = base((150, 158, 174), w, h)
    px[..., :3] += noise(rng, w, h, 3, 6)[..., None]
    for _ in range(max(3, w * h // 260)):
        x, y = rng.randrange(w), rng.randrange(h)
        ln = rng.randint(5, 18)
        for t in range(ln):
            if 0 <= x + t < w and 0 <= y + t // 3 < h:
                px[y + t // 3, x + t, :3] += rng.uniform(14, 30)
    for _ in range(max(2, w * h // 500)):
        x, y = rng.randrange(w), rng.randrange(h)
        px[y:y + 1, x:x + rng.randint(4, 12), :3] -= 30
    px[..., :3] += np.linspace(16, -14, h)[:, None, None]
    return bevel(px, 44, 34, 2)


def anvil_smooth(rng, w, h, face):
    px = base((60, 64, 77), w, h)
    px[..., :3] += noise(rng, w, h, 4, 5)[..., None] + noise(rng, w, h, 11, 4)[..., None]
    for _ in range(max(2, w * h // 700)):
        x, y = rng.randrange(w), rng.randrange(h)
        px[y:y + 1, x:x + rng.randint(4, 12), :3] += rng.uniform(10, 20)
    return px


def steel_smooth(rng, w, h, face):
    px = anvil_steel(rng, w, h, face)
    px[:2, :, :3] -= 20
    px[-2:, :, :3] += 0
    return px


PAINTERS = dict(anvil_smooth=anvil_smooth, steel_smooth=steel_smooth, anvil_dark=anvil_dark, anvil_steel=anvil_steel, bark=bark, log_top=log_top, water=water, glass=glass, wood=wood, iron=iron, steel=steel, blackiron=blackiron, brick=brick, stone=stone, leather=leather,
                cloth=cloth, felt=felt, brass=brass, glow=glow, blueprint=blueprint)


def paint(mat, rng, w, h, face):
    kw = {}
    if mat.startswith("wood"):
        # wood, wood_dark, wood_v (vertical boards)
        tone = (96, 64, 36) if "dark" in mat else (140, 98, 56)
        return wood(rng, w, h, face, tone=tone, vertical="_v" in mat)
    return PAINTERS[mat](rng, w, h, face, **kw)


from station_designs import STATIONS  # noqa: E402


# ---------------------------------------------------------------- atlas

FACE_DIRS = {"n": "north", "s": "south", "e": "east", "w": "west", "u": "up", "d": "down"}


def face_size(cube, f):
    fx, fy, fz = cube["from"]
    tx, ty, tz = cube["to"]
    dx, dy, dz = tx - fx, ty - fy, tz - fz
    return {"n": (dx, dy), "s": (dx, dy), "e": (dz, dy), "w": (dz, dy), "u": (dx, dz), "d": (dx, dz)}[f]


def build(name, cubes):
    rng = random.Random(name)
    atlas = np.zeros((ATLAS, ATLAS, 4), np.uint8)
    x = y = row_h = 0
    spec = []
    for cube in cubes:
        faces = {}
        for f in "nsewu":
            wu, hu = face_size(cube, f)
            w, h = max(4, round(wu * K)), max(4, round(hu * K))
            if x + w + 2 * GUT > ATLAS:
                x, y, row_h = 0, y + row_h, 0
            if y + h + 2 * GUT > ATLAS:
                raise SystemExit(f"{name}: atlas {ATLAS} is full")
            mat = cube.get("mats", {}).get(f) or (cube.get("top") if f == "u" and cube.get("top") else cube["mat"])
            px = clamp(paint(mat, rng, w, h, f))
            ox, oy = x + GUT, y + GUT
            atlas[oy:oy + h, ox:ox + w] = px
            # edge-extended gutter
            atlas[oy - GUT:oy, ox:ox + w] = px[:1]
            atlas[oy + h:oy + h + GUT, ox:ox + w] = px[-1:]
            atlas[oy - GUT:oy + h + GUT, ox - GUT:ox] = atlas[oy - GUT:oy + h + GUT, ox:ox + 1]
            atlas[oy - GUT:oy + h + GUT, ox + w:ox + w + GUT] = atlas[oy - GUT:oy + h + GUT, ox + w - 1:ox + w]
            faces[FACE_DIRS[f]] = [ox, oy, ox + w, oy + h]
            x += w + 2 * GUT
            row_h = max(row_h, h + 2 * GUT)
        entry = {"name": cube["name"], "from": cube["from"], "to": cube["to"], "faces": faces}
        if cube.get("rot"):
            axis, ang, org = cube["rot"]
            entry["rot"] = {"axis": axis, "angle": ang, "origin": list(org)}
        spec.append(entry)
    OUT.mkdir(parents=True, exist_ok=True)
    Image.fromarray(atlas, "RGBA").save(OUT / f"{name}_atlas.png")
    (OUT / f"{name}_spec.json").write_text(json.dumps({"name": name, "texture_size": ATLAS, "cubes": spec}, indent=1))
    return len(spec), y + row_h


def main():
    for name, cubes in STATIONS.items():
        n, used = build(name, cubes)
        print(f"{name}: {n} cubes, atlas rows used {used}/{ATLAS}")


if __name__ == "__main__":
    main()
