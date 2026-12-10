#!/usr/bin/env python3
"""Hand-drawn icons for the armor augments (replaces the recolored orbs built by build_augment_icons.py).

  python scripts/build_armor_icons.py

Each icon is drawn on a 16x16 grid with a dark outline and light/dark edge shading, then written at 32x32
(every pixel doubled) like the other augment icons. One motif each: an eye, bubbles, a flame, wheat, a drumstick,
a winged boot, a coil spring and a wing.
"""
import math
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
DIR = ROOT / "common" / "src" / "main" / "resources" / "assets" / "barelytinkered" / "textures" / "item" / "augment"
OUTLINE = (16, 12, 26, 255)
N = 16


def mix(c, f):
    """Lighter (f > 0) or darker (f < 0) copy of a color."""
    if f >= 0:
        return tuple(round(v + (255 - v) * f) for v in c) + (255,)
    return tuple(round(v * (1 + f)) for v in c) + (255,)


class Canvas:
    def __init__(self):
        self.px = {}  # (x, y) -> rgba of filled body pixels

    def fill(self, pts, color):
        for p in pts:
            if 0 <= p[0] < N and 0 <= p[1] < N:
                self.px[p] = color + (255,)

    def circle(self, cx, cy, r, color):
        self.fill([(x, y) for x in range(N) for y in range(N) if (x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2 <= r * r], color)

    def poly(self, pts, color):
        img = Image.new("L", (N, N), 0)
        ImageDraw.Draw(img).polygon(pts, fill=255)
        self.fill([(x, y) for x in range(N) for y in range(N) if img.getpixel((x, y))], color)

    def line(self, a, b, width, color):
        img = Image.new("L", (N, N), 0)
        ImageDraw.Draw(img).line([a, b], fill=255, width=width)
        self.fill([(x, y) for x in range(N) for y in range(N) if img.getpixel((x, y))], color)

    def render(self, shade=True):
        body = dict(self.px)
        out = {}
        for (x, y), c in body.items():
            f = 0.0
            if shade:
                if (x - 1, y) not in body or (x, y - 1) not in body:
                    f = 0.28
                elif (x + 1, y) not in body or (x, y + 1) not in body:
                    f = -0.28
            out[(x, y)] = mix(c[:3], f) if f else c
        for (x, y) in list(body):
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                p = (x + dx, y + dy)
                if p not in body and 0 <= p[0] < N and 0 <= p[1] < N:
                    out[p] = OUTLINE
        return out


def save(name, pixels):
    img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    for p, c in pixels.items():
        img.putpixel(p, c)
    img.resize((32, 32), Image.NEAREST).save(DIR / f"{name}.png")


def night_optics():
    c = Canvas()
    for x in range(N):
        t = (x + 0.5 - 8) / 8.0
        if abs(t) >= 1:
            continue
        h = 4.6 * math.sqrt(1 - t * t)
        c.fill([(x, y) for y in range(N) if abs(y + 0.5 - 8) <= h], (226, 238, 220))
    c.circle(8, 8, 3.6, (60, 190, 70))
    px = c.render()
    for p in [(7, 7), (8, 7), (7, 8), (8, 8)]:
        px[p] = (14, 24, 16, 255)
    px[(6, 6)] = (230, 255, 230, 255)
    return px


def aquatic_lung():
    c = Canvas()
    base = (60, 160, 225)
    c.circle(4.5, 11.5, 3.2, base)
    c.circle(11.0, 8.0, 2.8, base)
    c.circle(6.5, 4.0, 2.0, base)
    px = c.render()
    for p in [(3, 10), (4, 9), (10, 6), (11, 6), (6, 3)]:
        px[p] = (225, 245, 255, 255)
    return px


def ember_ward():
    c = Canvas()
    c.poly([(8, 0), (10, 4), (12, 6), (13, 9), (12, 12), (9, 14), (6, 14), (3, 12), (3, 8), (5, 6), (6, 3)], (225, 60, 30))
    c.poly([(8, 5), (10, 8), (10, 11), (8, 13), (6, 13), (5, 11), (6, 8)], (250, 150, 40))
    c.poly([(8, 8), (9, 10), (8, 12), (7, 12), (7, 10)], (255, 232, 130))
    return c.render()


def nourishing_weave():
    c = Canvas()
    gold = (225, 175, 50)
    c.line((3, 14), (12, 3), 1, (150, 120, 60))
    for i in range(5):
        x, y = round(5 + i * 1.7), round(11 - i * 1.9)
        c.fill([(x - 1, y), (x - 2, y - 1), (x + 1, y - 1), (x + 2, y - 2)], gold)
    c.fill([(12, 2), (12, 1), (11, 3)], gold)
    return c.render()


def hunger_ward():
    c = Canvas()
    c.line((8, 8), (3, 13), 2, (240, 232, 215))
    c.circle(3.5, 13.0, 1.4, (240, 232, 215))
    c.circle(2.5, 12.0, 1.1, (240, 232, 215))
    c.circle(10.5, 5.5, 4.4, (205, 120, 60))
    px = c.render()
    for p in [(9, 3), (10, 3), (8, 4)]:
        px[p] = (245, 185, 120, 255)
    for p in [(12, 7), (13, 6), (11, 9)]:
        px[p] = (140, 70, 35, 255)
    return px


def swift_stride():
    c = Canvas()
    c.poly([(6, 1), (11, 1), (11, 9), (14, 11), (14, 14), (5, 14), (5, 10), (6, 9)], (80, 200, 205))
    c.poly([(5, 12), (14, 12), (14, 14), (5, 14)], (45, 120, 130))
    px = c.render()
    for y in (4, 7, 10):
        px[(1, y)] = (200, 250, 250, 255)
        px[(2, y)] = (200, 250, 250, 255)
        px[(3, y)] = (150, 230, 235, 255)
    return px


def spring_heel():
    c = Canvas()
    col = (110, 200, 60)
    rows = (2, 5, 8, 11)
    for k, y in enumerate(rows):
        c.fill([(x, y + dy) for x in range(2, 14) for dy in (0, 1)], col)
        if k < len(rows) - 1:
            x0 = 12 if k % 2 == 0 else 2
            c.fill([(x, yy) for x in (x0, x0 + 1) for yy in range(y + 1, rows[k + 1] + 1)], col)
    return c.render()


def flight_core():
    c = Canvas()
    col = (165, 105, 230)
    c.poly([(1, 14), (1, 8), (4, 4), (8, 2), (13, 1), (10, 4), (14, 4), (10, 7), (14, 8), (9, 10), (12, 12), (7, 12), (5, 14)], col)
    px = c.render()
    for p in [(3, 9), (4, 7), (6, 5), (8, 4), (4, 11), (6, 9), (8, 7)]:
        if p in px and px[p] != OUTLINE:
            px[p] = mix(col, 0.45)
    return px


def main():
    for name, fn in [("night_optics", night_optics), ("aquatic_lung", aquatic_lung), ("ember_ward", ember_ward),
                     ("nourishing_weave", nourishing_weave), ("hunger_ward", hunger_ward), ("swift_stride", swift_stride),
                     ("spring_heel", spring_heel), ("flight_core", flight_core)]:
        save(name, fn())
    print("wrote 8 armor augment icons")


if __name__ == "__main__":
    main()
