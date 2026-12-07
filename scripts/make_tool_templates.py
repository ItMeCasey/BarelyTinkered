#!/usr/bin/env python3
"""Writes a 32 x 32 template for every finished tool, weapon, ranged weapon, ammo and armor piece.

Each template shows, in one flat color per part, where the parts go and where they join, with a 2 pixel padding all round so the whole
tool fits inside the frame. The same colors are the key for separating the parts again later (by hue), after which each part is turned
to greyscale for tinting.

  handle  brown   (the part's own drawing for THIS tool: long and thin on a pickaxe, short and thick on a sword)
  binding red     guard yellow   head blue   string green   fletching cyan
  white pixels    the join point(s): where the handle meets the head (or the blade's base and the guard)

  python scripts/make_tool_templates.py
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "modular_gear_handoff" / "art_brief" / "tool_templates"
SIZE, PAD = 32, 2

COLORS = {
    "handle": (170, 105, 45), "binding": (215, 45, 45), "guard": (235, 205, 40), "head": (60, 115, 225),
    "string": (50, 185, 80), "fletching": (60, 205, 205), "join": (255, 255, 255), "pad": (95, 95, 105), "bg": (255, 0, 255),
}


def stripe(x0, y0, x1, y1, w):
    """A diagonal stroke from (x0, y0) up and to the right to (x1, y1), w pixels wide in every row."""
    pts = set()
    n = max(abs(x1 - x0), abs(y1 - y0))
    for i in range(n + 1):
        x = round(x0 + (x1 - x0) * i / n)
        y = round(y0 + (y1 - y0) * i / n)
        for k in range(w):
            pts.add((x - w // 2 + k, y))
    return pts


def box(x0, y0, x1, y1, outline_only=True):
    pts = set()
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if not outline_only or x in (x0, x1) or y in (y0, y1) or (x + y) % 2 == 0 and False:
                pts.add((x, y))
    return pts


def hatch(x0, y0, x1, y1):
    """A box with a sparse checker fill: the area a head (or other part) has to stay inside, without hiding what is behind it."""
    pts = set()
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if x in (x0, x1) or y in (y0, y1) or (x + y) % 3 == 0:
                pts.add((x, y))
    return pts


def vline(x, y0, y1):
    return {(x, y) for y in range(y0, y1 + 1)}


def hline(y, x0, x1):
    return {(x, y) for x in range(x0, x1 + 1)}


def perp_bar(cx, cy, half):
    """A bar across the diagonal (top left to bottom right) centered at (cx, cy)."""
    return {(cx + i, cy + i) for i in range(-half, half + 1)} | {(cx + i + 1, cy + i) for i in range(-half, half + 1)}


# Each spec: handle stripe (tail, join, width), parts drawn as pixel sets, and join markers. All inside x, y in [2, 29].
SPECS = {}


def tool(name, tail, join, width, head_box, binding=None, guard=None, extra=None, joins=None):
    parts = {"handle": stripe(tail[0], tail[1], join[0], join[1], width), "head": hatch(*head_box)}
    if binding:
        parts["binding"] = {(binding[0] + dx, binding[1] + dy) for dx in range(2) for dy in range(2)}
    if guard:
        parts["guard"] = perp_bar(guard[0], guard[1], guard[2])
    if extra:
        parts.update(extra)
    SPECS[name] = (parts, joins or [join])


# Tools: a long thin handle, a binding just under the head, the head's area to the top right.
tool("pickaxe", (3, 28), (20, 11), 4, (8, 2, 29, 20), binding=(16, 15))
tool("axe", (3, 28), (19, 12), 4, (13, 2, 29, 20), binding=(15, 16))
tool("shovel", (3, 28), (19, 12), 4, (14, 2, 29, 19), binding=(15, 16))
tool("hammer", (3, 28), (19, 12), 4, (12, 2, 29, 19), binding=(15, 16))
tool("warhammer", (3, 28), (20, 11), 4, (11, 2, 29, 20), binding=(16, 15))
tool("spear", (3, 28), (23, 8), 4, (17, 2, 29, 14), binding=(18, 13))
tool("javelin", (3, 28), (23, 8), 4, (17, 2, 29, 14), binding=(18, 13))
# Blades: a short thick grip, a guard across the blade's base, the blade's area from the base to the top right.
tool("sword", (4, 27), (12, 19), 6, (11, 2, 29, 20), guard=(12, 19, 4), joins=[(12, 19)])
tool("scimitar", (4, 27), (12, 19), 6, (11, 2, 29, 20), guard=(12, 19, 4), joins=[(12, 19)])
tool("cleaver", (4, 27), (11, 20), 6, (8, 2, 29, 22), binding=(9, 21), joins=[(11, 20)])
tool("throwing_knife", (6, 25), (13, 18), 6, (11, 3, 28, 19), binding=(10, 20), joins=[(13, 18)])
# Ranged and ammo: their own layouts.
SPECS["bow"] = ({"head": hatch(14, 2, 24, 29), "string": vline(8, 4, 27), "handle": {(x, y) for y in range(13, 19) for x in range(15, 18)}},
                [(16, 13), (16, 18)])
SPECS["crossbow"] = ({"handle": stripe(3, 28, 17, 14, 5), "head": hatch(8, 2, 29, 20), "string": hline(5, 9, 27)},
                     [(17, 14)])
SPECS["arrow"] = ({"handle": stripe(5, 26, 25, 6, 2), "head": hatch(22, 2, 29, 9), "fletching": hatch(2, 21, 11, 29)}, [(24, 7), (10, 22)])
SPECS["bolt"] = ({"handle": stripe(8, 23, 22, 9, 3), "head": hatch(20, 4, 28, 12), "fletching": hatch(4, 20, 13, 27)}, [(21, 10), (12, 21)])
# Armor icons: the core fills the middle, a plate overlay and a lining sit inside it.
for piece, (cx0, cy0, cx1, cy1) in {"helmet": (6, 6, 25, 25), "chestplate": (4, 5, 27, 27), "leggings": (6, 4, 25, 28), "boots": (4, 9, 27, 24)}.items():
    SPECS[piece] = ({"head": hatch(cx0, cy0, cx1, cy1), "guard": hatch(cx0 + 4, cy0 + 4, cx1 - 4, cy1 - 4), "binding": hatch(cx0 + 7, cy0 + 7, cx1 - 7, cy1 - 7)},
                    [])


def render(parts, joins):
    im = Image.new("RGB", (SIZE, SIZE), COLORS["bg"])
    for y in range(SIZE):
        for x in range(SIZE):
            if x < PAD or y < PAD or x >= SIZE - PAD or y >= SIZE - PAD:
                im.putpixel((x, y), COLORS["pad"])
    for role in ("head", "string", "fletching", "handle", "guard", "binding"):     # back to front
        for (x, y) in parts.get(role, ()):
            if PAD <= x < SIZE - PAD and PAD <= y < SIZE - PAD:
                im.putpixel((x, y), COLORS[role])
    for (x, y) in joins:
        im.putpixel((x, y), COLORS["join"])
    return im


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    names = list(SPECS)
    scale, cols = 12, 5
    cell = SIZE * scale + 24
    rows = (len(names) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * cell, rows * cell), (45, 48, 56))
    from PIL import ImageDraw
    d = ImageDraw.Draw(sheet)
    for i, name in enumerate(names):
        parts, joins = SPECS[name]
        im = render(parts, joins)
        im.save(OUT / f"{name}.png")
        big = im.resize((SIZE * scale, SIZE * scale), Image.NEAREST)
        sheet.paste(big, ((i % cols) * cell + 12, (i // cols) * cell + 20))
        d.text(((i % cols) * cell + 12, (i // cols) * cell + 4), name, fill=(255, 255, 255))
    sheet.save(OUT / "_all_templates.png")
    print(len(names), "templates ->", OUT)


if __name__ == "__main__":
    main()
