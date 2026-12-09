#!/usr/bin/env python3
"""Station blocks as plain 16x16x16 cubes with hand-drawn 16x16 textures.

Each station has a top (a picture of what it is), a front, and a side used for the other three sides and the bottom.
Writes textures/block/<station>_{top,front,side}.png, models/block/<station>.json and the blockstate (front turns to the facing).

  python scripts/station_cubes.py
"""
import json
import random
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "common" / "src" / "main" / "resources" / "assets" / "barelytinkered"
PREVIEW = ROOT / "art" / "stations" / "previews"


def rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


# palette
WOOD = [rgb(x) for x in ("#a8793f", "#946a36", "#7e5a2d", "#684a25", "#523a1c")]   # light .. dark
IRON = [rgb(x) for x in ("#9ea6b4", "#7f8794", "#626977", "#464c59", "#2e323c", "#1d2028")]
BRASS = [rgb(x) for x in ("#f2d46b", "#d8b24a", "#b48a30", "#7e5c1e")]
RED = [rgb(x) for x in ("#d24a4a", "#b03636", "#7e2424")]
BLUE = [rgb(x) for x in ("#34568f", "#284672", "#1c3358")]
GLOW = [rgb(x) for x in ("#ffe27a", "#ffa63a", "#e0601c", "#8a2a10")]
CHALK = rgb("#c9d6ee")
NONE = (0, 0, 0, 0)


class Canvas:
    def __init__(self, seed):
        self.im = Image.new("RGBA", (16, 16), NONE)
        self.px = self.im.load()
        self.rng = random.Random(seed)

    def p(self, x, y, c):
        if 0 <= x < 16 and 0 <= y < 16:
            self.px[x, y] = c

    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.p(x, y, c)

    def fill_noise(self, palette, weights=None):
        for y in range(16):
            for x in range(16):
                self.p(x, y, self.rng.choices(palette, weights or [1] * len(palette))[0])

    def planks(self, y0=0, y1=15, x0=0, x1=15, tone=0, vertical=False):
        """Wooden planks, 4 pixels each, with a dark seam and a few grain flecks."""
        base = WOOD[1 + tone]
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                k = (x if vertical else y) - (x0 if vertical else y0)
                row = k // 4
                c = [WOOD[0 + tone], WOOD[1 + tone], WOOD[0 + tone], WOOD[1 + tone]][row % 4] if False else base
                shade = (row * 7) % 3 - 1
                c = WOOD[max(0, min(4, 1 + tone + shade))]
                if k % 4 == 3:
                    c = WOOD[min(4, 3 + (tone > 0))]
                self.p(x, y, c)
        for _ in range(14):
            x = self.rng.randint(x0, x1)
            y = self.rng.randint(y0, y1)
            self.p(x, y, WOOD[min(4, 2 + tone)])

    def frame(self, light, dark, x0=0, y0=0, x1=15, y1=15):
        for x in range(x0, x1 + 1):
            self.p(x, y0, light)
            self.p(x, y1, dark)
        for y in range(y0, y1 + 1):
            self.p(x0, y, light)
            self.p(x1, y, dark)
        self.p(x1, y0, dark)
        self.p(x0, y1, dark)

    def save(self, path):
        self.im.save(path)
        return self.im


# ------------------------------------------------------------------ forging anvil

def flat_planks(c, tone=0):
    """Plain planks for a flat top: four pixel boards, one slightly different tone per board, no edge shading."""
    for y in range(16):
        c.rect(0, y, 15, y, WOOD[1 + tone] if (y // 4) % 2 == 0 else WOOD[2 + tone])
    for _ in range(10):
        c.p(c.rng.randint(0, 15), c.rng.randint(0, 15), WOOD[0 + tone])


def anvil_top():
    """Flat top: slate with a 2 pixel margin all round, an anvil above and its hammer below."""
    c = Canvas("anvil_top")
    c.rect(2, 2, 9, 9, IRON[1])                # anvil body
    c.rect(3, 3, 8, 8, IRON[0])                # face
    c.rect(10, 3, 12, 8, IRON[1])              # horn
    c.rect(13, 4, 13, 7, IRON[1])
    c.p(4, 5, IRON[5])                         # hardy hole
    c.p(4, 6, IRON[5])
    c.p(6, 6, IRON[3])                         # pritchel hole
    c.rect(3, 12, 9, 13, WOOD[2])              # hammer haft
    c.rect(10, 11, 12, 13, IRON[1])            # hammer head
    return c


# ------------------------------------------------------------------ sewing machine

def sewing_top():
    """Flat top: planks, machine above and cloth below, picture spans columns 2..13, rows 2..13."""
    c = Canvas("sewing_top")
    c.rect(2, 3, 11, 8, IRON[4])               # machine body
    c.rect(3, 5, 10, 5, BRASS[1])              # brass stripe
    c.rect(2, 3, 3, 8, IRON[3])                # head
    c.p(4, 7, IRON[0])                         # needle
    c.rect(12, 4, 13, 7, BRASS[1])             # hand wheel
    c.rect(8, 2, 9, 2, RED[0])                 # spool
    c.rect(2, 10, 8, 13, RED[1])               # cloth
    for x in range(3, 8, 2):
        c.p(x, 12, RED[2])
    c.rect(10, 11, 13, 13, WOOD[3])            # thread tin
    c.p(11, 12, BRASS[0])
    c.p(12, 12, BRASS[1])
    return c


# ------------------------------------------------------------------ part bench

def bench_top():
    """Flat top: planks, vise, mold plate, saw, hammer; picture spans columns 2..13, rows 2..13."""
    c = Canvas("bench_top")
    c.rect(2, 2, 6, 6, IRON[2])                # vise
    c.rect(3, 3, 5, 5, IRON[1])
    c.rect(7, 4, 8, 4, IRON[0])                # screw
    c.rect(9, 2, 13, 7, IRON[5])               # mold plate
    c.rect(10, 4, 11, 5, GLOW[1])              # molten cavity
    c.rect(12, 4, 12, 5, IRON[3])
    c.rect(2, 9, 8, 10, IRON[0])               # saw
    c.rect(9, 9, 10, 10, WOOD[3])
    c.rect(11, 9, 13, 10, WOOD[4])             # a block of wood
    c.rect(2, 12, 9, 13, WOOD[0])              # hammer haft
    c.rect(10, 11, 13, 13, IRON[1])            # hammer head
    return c


# ------------------------------------------------------------------ assembly table

def assembly_top():
    """Flat top: a 2 pixel brass border, blueprint filling the 12 x 12 middle."""
    c = Canvas("assembly_top")
    c.rect(0, 0, 15, 15, BRASS[1])
    c.rect(2, 2, 13, 13, BLUE[1])              # blueprint
    for k in range(2, 14, 3):
        for t in range(2, 14):
            c.p(k, t, BLUE[0])
            c.p(t, k, BLUE[0])
    for t in range(0, 6):                      # a chalk pickaxe
        c.p(5 + t, 9 - t, CHALK)
    for t in range(-2, 3):
        c.p(10 + t, 4 + abs(t) // 2, CHALK)
    c.rect(3, 9, 7, 9, IRON[0])                # set square
    c.rect(3, 9, 3, 12, IRON[0])
    c.rect(10, 9, 13, 12, BRASS[2])            # magnifier
    c.rect(11, 10, 12, 11, rgb("#9fd8e8"))
    c.rect(2, 2, 4, 3, IRON[3])                # clamp
    return c


# ------------------------------------------------------------------ smeltry

def smeltry_top():
    """Flat top: an iron rim around a crucible of molten metal, two ingots waiting beside it."""
    c = Canvas("smeltry_top")
    c.rect(0, 0, 15, 15, IRON[3])
    c.frame(IRON[1], IRON[5])
    c.rect(3, 3, 12, 12, IRON[4])               # crucible wall
    c.rect(4, 4, 11, 11, GLOW[3])
    for y in range(4, 12):                      # molten metal, brighter in the middle
        for x in range(4, 12):
            d = max(abs(x - 7.5), abs(y - 7.5))
            c.p(x, y, GLOW[0] if d < 1.6 else GLOW[1] if d < 2.6 else GLOW[2] if d < 3.4 else GLOW[3])
    for (x, y) in [(6, 6), (9, 8), (7, 9), (10, 5)]:
        c.p(x, y, GLOW[0])
    c.rect(1, 13, 4, 14, BRASS[1])             # ingots resting on the rim
    c.rect(1, 13, 4, 13, BRASS[0])
    c.rect(11, 13, 14, 14, IRON[0])
    c.rect(11, 13, 14, 13, rgb("#dfe4ee"))
    return c


# Side and front textures: rows 0..5 are the 6 pixel thick top slab's edge, columns 0..2 of rows 6..15 are a leg (the model
# cuts the legs out of the block, so the space between them is empty).

def legs(c, mid, light, dark):
    c.rect(0, 6, 2, 15, mid)
    c.rect(0, 6, 0, 15, light)
    c.rect(2, 6, 2, 15, dark)
    c.rect(0, 15, 2, 15, dark)


def apron_wood(c, tone=0):
    c.planks(0, 5, tone=tone)
    c.rect(0, 0, 15, 0, WOOD[0])
    c.rect(0, 5, 15, 5, WOOD[4])


def apron_iron(c):
    c.fill_noise([IRON[3], IRON[4], IRON[3], IRON[2]], [5, 3, 5, 1])
    c.rect(0, 0, 15, 5, IRON[3])
    c.rect(0, 0, 15, 0, IRON[1])
    c.rect(0, 5, 15, 5, IRON[5])
    for (x, y) in [(1, 2), (14, 2)]:
        c.p(x, y, IRON[0])
        c.p(x, y + 1, IRON[5])


def drawer(c, x0, x1, tone=0, knob=BRASS):
    c.rect(x0, 1, x1, 4, WOOD[2 + tone])
    c.rect(x0, 1, x1, 1, WOOD[0 + tone])
    c.rect(x0, 4, x1, 4, WOOD[4])
    mx = (x0 + x1) // 2
    c.rect(mx, 2, mx + 1, 2, knob[0])
    c.rect(mx, 3, mx + 1, 3, knob[2])


def anvil_front():
    c = Canvas("anvil_front")
    c.rect(5, 1, 10, 1, IRON[0])               # an anvil in profile on the slab edge
    c.rect(11, 1, 12, 2, IRON[1])
    c.rect(4, 1, 4, 2, IRON[2])
    c.rect(5, 2, 10, 2, IRON[1])
    c.rect(7, 3, 8, 3, IRON[1])
    c.rect(5, 4, 10, 4, IRON[1])
    return c


def sewing_front():
    c = Canvas("sewing_front")
    drawer(c, 3, 12)
    return c


def bench_front():
    c = Canvas("bench_front")
    drawer(c, 4, 11, 1, IRON)
    return c


def assembly_front():
    c = Canvas("assembly_front")
    drawer(c, 1, 7, 0)
    drawer(c, 8, 14, 0)
    return c


# (top picture, front picture or None): the drawers and the anvil emblem were taken off the fronts, so none of the four has a front picture.
DESIGNS = {
    "forging_anvil": (anvil_top, None),
    "sewing_machine": (sewing_top, None),
    "part_bench": (bench_top, None),
    "assembly_table": (assembly_top, None),
    "smeltry": (smeltry_top, None),
}

# The base of each block is a vanilla texture, referenced rather than copied: (slab, legs).
BASES = {
    "forging_anvil": ("minecraft:block/polished_deepslate", "minecraft:block/deepslate_bricks"),
    "sewing_machine": ("minecraft:block/spruce_planks", "minecraft:block/polished_blackstone"),
    "part_bench": ("minecraft:block/oak_planks", "minecraft:block/oak_log"),
    "assembly_table": ("minecraft:block/dark_oak_planks", "minecraft:block/iron_block"),
    "smeltry": ("minecraft:block/stone_bricks", "minecraft:block/blackstone"),
}


def model(name, base, front):
    """A 6 thick top slab on four 3 x 3 legs, open between the legs. The slab and legs use vanilla textures; a transparent overlay
    with our picture floats 0.02 above the top and in front of the slab's front edge."""
    slab, leg_tex = BASES[name]
    full = {"uv": [0, 0, 16, 6]}
    elements = [{
        "from": [0, 10, 0], "to": [16, 16, 16],
        "faces": {
            "down": {"uv": [0, 0, 16, 16], "texture": "#slab"},
            "up": {"uv": [0, 0, 16, 16], "texture": "#slab", "cullface": "up"},
            "north": {"uv": [0, 0, 16, 6], "texture": "#slab", "cullface": "north"},
            "south": {"uv": [0, 0, 16, 6], "texture": "#slab", "cullface": "south"},
            "west": {"uv": [0, 0, 16, 6], "texture": "#slab", "cullface": "west"},
            "east": {"uv": [0, 0, 16, 6], "texture": "#slab", "cullface": "east"},
        }}, {
        "from": [0, 16, 0], "to": [16, 16.02, 16],
        "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#top"}}}]
    if front:
        elements.append({"from": [0, 10, -0.02], "to": [16, 16, 0],
                         "faces": {"north": {"uv": [0, 0, 16, 6], "texture": "#front"}}})
    for x0, z0 in ((0, 0), (13, 0), (0, 13), (13, 13)):
        faces = {d: {"uv": [0, 6, 3, 16], "texture": "#leg"} for d in ("north", "south", "west", "east")}
        faces["down"] = {"uv": [0, 0, 3, 3], "texture": "#leg"}
        elements.append({"from": [x0, 0, z0], "to": [x0 + 3, 10, z0 + 3], "faces": faces})
    return {
        "parent": "minecraft:block/block",
        "textures": {"slab": slab, "leg": leg_tex, "top": f"{base}_top", **({"front": f"{base}_front"} if front else {}), "particle": slab},
        "elements": elements,
    }


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def outline(im, color=(26, 20, 16, 255)):
    """A one pixel dark outline around the drawn shapes so they read against the vanilla texture behind them."""
    src = im.load()
    out = im.copy()
    px = out.load()
    for y in range(16):
        for x in range(16):
            if src[x, y][3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < 16 and 0 <= ny < 16 and src[nx, ny][3] > 0:
                        px[x, y] = color
                        break
    return out


def main():
    tex_dir = ASSETS / "textures" / "block"
    PREVIEW.mkdir(parents=True, exist_ok=True)
    for name, makers in DESIGNS.items():
        for maker, kind in zip(makers, ("top", "front")):
            if maker is None:
                continue
            c = maker()
            outline(c.im).save(tex_dir / f"{name}_{kind}.png")
        for old in (f"{name}.png", f"{name}_side.png") + (() if makers[1] else (f"{name}_front.png",)):
            if (tex_dir / old).exists():
                (tex_dir / old).unlink()
        write_json(ASSETS / "models" / "block" / f"{name}.json", model(name, f"barelytinkered:block/{name}", makers[1] is not None))
    print("wrote", len(DESIGNS), "cube stations")


if __name__ == "__main__":
    main()
