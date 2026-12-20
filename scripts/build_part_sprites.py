#!/usr/bin/env python3
"""Builds the shared part sprites from the Gemini parts sheet (modular_gear_handoff/art_brief/source_sheets).

Every part is drawn once, on one shared canvas, and is used wherever that part appears: as its own part item and as a layer on every
finished tool that includes it. The sheet is a 256 x 144 art-pixel grid, 8 x 5 cells of 32 x 28.8 pixels (see make_art_template.py).

  python scripts/build_part_sprites.py preview     # writes a preview of the cleaned cells to $BT_PREVIEW
  python scripts/build_part_sprites.py             # writes the sprites into the mod's textures
"""
import os
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
SHEET = ROOT / "modular_gear_handoff" / "art_brief" / "source_sheets" / "gemini_parts_sheet.jpg"
PX, PHX, PY, PHY = 10.74, 1.61, 10.66, 7.73     # fitted art-pixel size and phase of the sheet (see the grid fit in the history of this file)
COLS, ROWS, CELL_W, CELL_H = 8, 5, 32, 29
ROW_ORIGIN = [0, 29, 58, 87, 116]               # first art row of each cell row (28.8 rows per cell, rounded)
CANVAS = 32                                     # sprites are 32 x 32; a cell's 29 rows sit one row down

# cell number (1-based, row-major) -> name, from the template
NAMES = {
    1: "tool_handle_s1", 2: "long_shaft_s1", 3: "tool_handle_s2", 4: "long_shaft_s2", 5: "binding_s1", 6: "binding_s2",
    7: "sword_crossguard", 9: "pickaxe_head", 10: "axe_blade", 11: "shovel_head", 12: "heavy_plate", 13: "warhammer_head",
    14: "warhammer_heavy_head", 15: "spear_tip", 16: "javelin_head", 17: "sword_blade", 18: "scimitar_blade", 19: "cleaver_blade",
    20: "throwing_blade", 21: "throwing_knife_head", 22: "bow_limb", 23: "bowstring", 24: "bow_grip", 25: "crossbow_stock",
    26: "crossbow_prod", 27: "crossbow_string", 28: "arrow_shaft", 29: "arrow_tip", 30: "arrow_fletching", 31: "bolt_shaft",
    32: "bolt_tip", 33: "bolt_fletching", 34: "helmet_core", 35: "chest_core", 36: "leggings_core", 37: "boots_core",
    38: "armor_plate", 39: "armor_lining",
}
CHROMA = 24
LABEL_ROWS, LABEL_COLS = 3, 17                  # the cell label text sits in the top left of each cell


def sample_grid():
    sheet = Image.open(SHEET).convert("RGB")
    g = Image.new("RGB", (COLS * CELL_W, 144))
    for j in range(144):
        yc = PHY - PY + PY * (j + 0.5)
        for i in range(COLS * CELL_W):
            xc = PHX + PX * (i + 0.5)
            x = min(sheet.width - 1, max(0, round(xc)))
            y = min(sheet.height - 1, max(0, round(yc)))
            g.putpixel((i, j), sheet.getpixel((x, y)))
    return g


def cell_pixels(grid, number):
    """The art pixels of one cell as {(x, y): grey}, x 0-31, y 0-28 within the cell's frame."""
    i = number - 1
    c, r = i % COLS, i // COLS
    x0, y0 = c * CELL_W, ROW_ORIGIN[r]
    px = {}
    for y in range(CELL_H):
        for x in range(CELL_W):
            if y0 + y >= grid.height:
                continue
            red, green, blue = grid.getpixel((x0 + x, y0 + y))
            if max(red, green, blue) - min(red, green, blue) > CHROMA:
                continue
            px[(x, y)] = (red + green + blue) // 3
    return drop_label_text(px)


def components(pts, reach=1):
    seen, out = set(), []
    for start in pts:
        if start in seen:
            continue
        stack, comp = [start], []
        seen.add(start)
        while stack:
            x, y = stack.pop()
            comp.append((x, y))
            for dx in range(-reach, reach + 1):
                for dy in range(-reach, reach + 1):
                    n = (x + dx, y + dy)
                    if n in pts and n not in seen:
                        seen.add(n)
                        stack.append(n)
        out.append(comp)
    return out


def drop_label_text(px):
    """Remove the small specks the label text leaves in the top left corner."""
    for comp in components(px, 1):
        if len(comp) <= 14 and all(y < LABEL_ROWS and x < LABEL_COLS for x, y in comp):
            for p in comp:
                del px[p]
    return px


def thickness(px):
    """Chebyshev distance from each pixel to the nearest empty pixel (1 on a thin line's own pixels)."""
    dist = {}
    for (x, y) in px:
        d = 1
        while True:
            ring = [(x + dx, y + dy) for dx in range(-d, d + 1) for dy in range(-d, d + 1) if max(abs(dx), abs(dy)) == d]
            if any(p not in px for p in ring) or d > 8:
                break
            d += 1
        dist[(x, y)] = d
    return dist


def keep_head_body(px, erode=3, regrow=3):
    """Drop thin shafts and handles: keep what survives erosion by `erode`, grown back by `regrow` over the original shape."""
    t = thickness(px)
    core = {p for p, d in t.items() if d > erode}
    keep = set()
    for (x, y) in core:
        for dx in range(-regrow, regrow + 1):
            for dy in range(-regrow, regrow + 1):
                if (x + dx, y + dy) in px:
                    keep.add((x + dx, y + dy))
    comps = components({p: px[p] for p in keep}, 1)
    biggest = max(comps, key=len)
    return {p: px[p] for p in biggest}


def cut_below(px, t_cut):
    """Delete everything below position t_cut along the cell's bottom-left to top-right diagonal (blades: grip and guard)."""
    out = {}
    for (x, y), v in px.items():
        t = (x / (CELL_W - 1) + (1 - y / (CELL_H - 1))) / 2
        if t >= t_cut:
            out[(x, y)] = v
    comps = components(out, 1)
    return {p: out[p] for p in max(comps, key=len)} if comps else out


def diagonal_coords(x, y):
    """Position along the cell's bottom-left to top-right diagonal (0..1) and signed distance from it, in art pixels."""
    t = (x / (CELL_W - 1) + (1 - y / (CELL_H - 1))) / 2
    perp = ((x - (CELL_W - 1) * t) + (y - (CELL_H - 1) * (1 - t))) / 2 ** 0.5
    return t, perp


def join_t(px, min_width=5):
    """Where along the diagonal a head starts: the first point past the shaft where the width across the diagonal reaches min_width."""
    n = 44
    widths = []
    for k in range(n):
        t = k / (n - 1)
        cx, cy = t * (CELL_W - 1), (CELL_H - 1) * (1 - t)
        w = 0
        for (x, y) in px:
            dx, dy = x - cx, y - cy
            if abs((dx - dy) / 2 ** 0.5) <= 0.36 and abs((dx + dy) / 2 ** 0.5) <= 9:
                w += 1
        widths.append(w)
    first = next((i for i, w in enumerate(widths) if i >= 8 and w >= min_width), None)
    return None if first is None else (first - 1) / (n - 1)


def strip_shaft(px, min_width=5, band=4.7, extra_t=0.0):
    """Delete the thin shaft below a head: find where the head starts and delete the strip around the diagonal below that point."""
    t_join = join_t(px, min_width)
    if t_join is None:
        return px
    t_join += extra_t
    out = {}
    for (x, y), v in px.items():
        t, perp = diagonal_coords(x, y)
        if t < t_join and abs(perp) <= band:
            continue
        out[(x, y)] = v
    return biggest_piece(out)


def keep_band(px, band, t_max=1.0):
    """Keep only the strip around the diagonal (a stock or shaft), up to t_max."""
    out = {}
    for (x, y), v in px.items():
        t, perp = diagonal_coords(x, y)
        if abs(perp) <= band and t <= t_max:
            out[(x, y)] = v
    return biggest_piece(out)


def drop_band(px, band, t_max):
    """Delete the strip around the diagonal below t_max (the stock out of a whole crossbow), keep the rest."""
    out = {}
    for (x, y), v in px.items():
        t, perp = diagonal_coords(x, y)
        if t < t_max and abs(perp) <= band:
            continue
        out[(x, y)] = v
    return biggest_piece(out)


def keep_t(px, lo, hi):
    """Keep one end of a whole object along the diagonal (the tip or the feathers of an arrow)."""
    out = {}
    for (x, y), v in px.items():
        t, _ = diagonal_coords(x, y)
        if lo <= t <= hi:
            out[(x, y)] = v
    return biggest_piece(out)


def biggest_piece(px):
    comps = components(px, 1)
    if not comps:
        return px
    biggest = max(len(c) for c in comps)
    return {p: px[p] for c in comps if len(c) >= biggest * 0.15 for p in c}


def guard_bar(px):
    """The crossguard cell is drawn as a plus sign (a vertical sword with a horizontal guard). Keep the horizontal bar, shortened, and turn it
    so it lies across the blade's diagonal (top left to bottom right)."""
    rows = {}
    for (x, y) in px:
        rows[y] = rows.get(y, 0) + 1
    bar_rows = [y for y, n in rows.items() if n >= 12]
    bar = {(x, y): v for (x, y), v in px.items() if y in bar_rows}
    if not bar:
        return px
    mid = (min(x for x, _ in bar) + max(x for x, _ in bar)) / 2
    bar = {(x, y): v for (x, y), v in bar.items() if abs(x - mid) <= 5}
    xs = [x for x, _ in bar]
    ys = [y for _, y in bar]
    cx, cy = (min(xs) + max(xs)) / 2, (min(ys) + max(ys)) / 2
    im = Image.new("RGBA", (CELL_W * 2, CELL_H * 2), (0, 0, 0, 0))
    for (x, y), v in bar.items():
        im.putpixel((x + CELL_W // 2, y + CELL_H // 2), (v, v, v, 255))
    turned = im.rotate(-45, resample=Image.NEAREST, center=(cx + CELL_W // 2, cy + CELL_H // 2))
    out = {}
    for y in range(turned.height):
        for x in range(turned.width):
            r, g, b, a = turned.getpixel((x, y))
            if a > 128:
                out[(x - CELL_W // 2, y - CELL_H // 2)] = r
    return out


# per-cell cleaning: ("shaft",) strips the shaft below a head; ("cut", t) deletes everything below t along the diagonal (blades: grip and guard)
CLEAN = {
    9: ("shaft", 4.7, 0.08), 10: ("shaft", 6.8, 0.0), 11: ("shaft",), 12: ("shaft",), 13: ("shaft",), 14: ("shaft",), 15: ("shaft",), 16: ("shaft",),
    7: ("guard",), 25: ("band", 4.6), 26: ("dropband", 4.6, 0.60), 29: ("t", 0.60, 1.0), 30: ("t", 0.0, 0.30), 33: ("tflip", 0.52, 1.0),
    17: ("cut", 0.36), 18: ("cut", 0.33), 19: ("cut", 0.33), 20: ("cut", 0.38), 21: ("cut", 0.32),
}


def cleaned_cell(grid, number):
    px = cell_pixels(grid, number)
    rule = CLEAN.get(number)
    if not rule or not px:
        return px
    if rule[0] == "shaft":
        return strip_shaft(px, 5, *(rule[1:] if len(rule) > 1 else (4.7, 0.0)))
    if rule[0] == "cut":
        return cut_below(px, rule[1])
    if rule[0] == "band":
        return keep_band(px, rule[1])
    if rule[0] == "dropband":
        return drop_band(px, rule[1], rule[2])
    if rule[0] == "t":
        return keep_t(px, rule[1], rule[2])
    if rule[0] == "tflip":
        kept = keep_t(px, rule[1], rule[2])
        return {(CELL_W - 1 - x, CELL_H - 1 - y): v for (x, y), v in kept.items()}
    if rule[0] == "guard":
        return guard_bar(px)
    return px


# How each gear type stacks its shared parts. cls picks the handle and binding placement: s1 = head high on the diagonal (tools, hammers, spears),
# s2 = blade low on the diagonal (swords, cleaver, knife). Roles draw in this order: fletching, handle, binding, guard, head, string.
LAYOUT = {
    "pickaxe": dict(cls="s1", heads=["pickaxe_head"]),
    "axe": dict(cls="s1", heads=["axe_blade"]),
    "shovel": dict(cls="s1", heads=["shovel_head"]),
    "hammer": dict(cls="s1", heads=["heavy_plate"]),
    "warhammer": dict(cls="s1", heads=["warhammer_head", "warhammer_heavy_head"]),
    "spear": dict(cls="pole", heads=["spear_tip"]),
    "javelin": dict(cls="pole", heads=["javelin_head"]),
    "sword": dict(cls="s2", heads=["sword_blade"], guard=True),
    "scimitar": dict(cls="s2", heads=["scimitar_blade"], guard=True),
    "cleaver": dict(cls="s2", heads=["cleaver_blade"]),
    "throwing_knife": dict(cls="s2", heads=["throwing_blade", "throwing_knife_head"]),
    "bow": dict(cls=None, heads=["bow_limb"], handle={"tool_handle": "bow_grip", "long_shaft": "bow_grip"}, string={"bowstring": "bowstring"}),
    "crossbow": dict(cls=None, heads=["crossbow_prod"], handle={"crossbow_stock": "crossbow_stock"}),
    "arrow": dict(cls=None, heads=["arrow_tip"], handle={"arrow_shaft": "arrow_shaft"}, fletching={"armor_lining": "arrow_fletching"}),
    "bolt": dict(cls=None, heads=["bolt_tip"], handle={"bolt_shaft": "bolt_shaft"}, fletching={"armor_lining": "bolt_fletching"}),
    "helmet": dict(cls=None, heads=["helmet_core"]),
    "chestplate": dict(cls=None, heads=["chest_core"]),
    "leggings": dict(cls=None, heads=["leggings_core"]),
    "boots": dict(cls=None, heads=["boots_core"]),
}


def layer_sprites(gear, head, handle_part="tool_handle"):
    """The sprite names stacked for one finished piece of gear, back to front: [(role, sprite_name), ...]."""
    lay = LAYOUT[gear]
    out = []
    if "fletching" in lay:
        out.append(("fletching", list(lay["fletching"].values())[0]))
    if gear in ALIGNED:
        out.append(("handle", f"{handle_part}_{gear}"))
        out.append(("binding", f"binding_{gear}"))
    elif "handle" in lay:
        out.append(("handle", lay["handle"].get(handle_part, list(lay["handle"].values())[0])))
    if lay.get("guard"):
        out.append(("guard", f"sword_crossguard_{gear}"))
    out.append(("head", head))
    if "string" in lay:
        out.append(("string", list(lay["string"].values())[0]))
    return out


def all_sprites(grid):
    sprites = {n: cleaned_cell(grid, num) for num, n in NAMES.items()}
    vals = sorted(v for px in sprites.values() for v in px.values())
    lo, hi = vals[int(len(vals) * 0.04)], vals[min(len(vals) - 1, int(len(vals) * 0.97))]
    out = {}
    for name, px in sprites.items():
        im = Image.new("RGBA", (CANVAS, CANVAS), (0, 0, 0, 0))
        for (x, y), v in px.items():
            g = max(0x30, min(0xFF, round(0x30 + (v - lo) / max(1, hi - lo) * (0xFF - 0x30))))
            im.putpixel((x, y + 1), (g, g, g, 255))
        out[name] = im
    return with_gear_variants(out, grid)


# Gear whose handle, binding and guard are placed for that tool. Each lists its head cells; blade gears (guard=True or blade=True) attach lower.
ALIGNED = {
    "pickaxe": dict(cells=[9]), "axe": dict(cells=[10]), "shovel": dict(cells=[11]), "hammer": dict(cells=[12]),
    "warhammer": dict(cells=[13, 14]), "spear": dict(cells=[15]), "javelin": dict(cells=[16]),
    "sword": dict(cells=[17], blade=True, guard=True), "scimitar": dict(cells=[18], blade=True, guard=True),
    "cleaver": dict(cells=[19], blade=True), "throwing_knife": dict(cells=[20, 21], blade=True),
}
BLADE_CUT = {17: 0.36, 18: 0.33, 19: 0.33, 20: 0.38, 21: 0.32}   # where each blade's base is along the diagonal (the same cuts as CLEAN)


def measure_attach(grid, number):
    """(line, top) of one head or blade in cell coordinates: the line is mean(x + y) of its own shaft or grip (the diagonal it sits on), and
    top is the largest x - y of that shaft, the point where the shaft meets the head."""
    px = cell_pixels(grid, number)
    if number in BLADE_CUT:
        t_hi = BLADE_CUT[number] - 0.02
        t_lo = 0.06
    else:
        tj = join_t(px)
        t_lo, t_hi = 0.10, (tj if tj is not None else 0.4) - 0.03
    pts = []
    for (x, y) in px:
        t, perp = diagonal_coords(x, y)
        if t_lo <= t <= t_hi and abs(perp) <= 5.0:
            pts.append((x, y))
    if not pts:
        return None
    line = sum(x + y for x, y in pts) / len(pts)
    top = max(x - y for x, y in pts)
    if number in BLADE_CUT:
        top = 59 * BLADE_CUT[number] - 28            # a blade attaches at its base, on the diagonal
    return line, top


def center_of(im):
    pts = [(x, y) for y in range(im.height) for x in range(im.width) if im.getpixel((x, y))[3]]
    return (sum(x for x, _ in pts) / len(pts), sum(y for _, y in pts) / len(pts))


def shifted(im, dx, dy):
    out = Image.new("RGBA", im.size, (0, 0, 0, 0))
    out.paste(im, (dx, dy), im)
    return out


def cut_along(im, a_max):
    """Keep only the part of a handle whose position along the diagonal (x - y) is at most a_max."""
    out = Image.new("RGBA", im.size, (0, 0, 0, 0))
    for y in range(im.height):
        for x in range(im.width):
            if im.getpixel((x, y))[3] and x - y <= a_max:
                out.putpixel((x, y), im.getpixel((x, y)))
    return out


def put_center_on_line(im, line, a):
    """Move a small sprite (binding, guard) so its centre sits on the handle line at position a along it."""
    cx, cy = center_of(im)
    tx, ty = (line + a) / 2, (line - a) / 2
    return shifted(im, round(tx - cx), round(ty - cy))


def head_center_along_line(sprites, names, line_ref):
    """Middle of the head(s), measured along the handle line: the handle runs up to here, so it passes under the head."""
    centers = []
    for name in names:
        im = sprites[name]
        along = []
        for y in range(im.height):
            for x in range(im.width):
                if im.getpixel((x, y))[3] and abs((x + y) - line_ref) / 2 ** 0.5 <= 3.5:
                    along.append(x - y)
        if along:
            centers.append((min(along) + max(along)) / 2)
    return sum(centers) / len(centers)


def with_gear_variants(sprites, grid):
    """Align every head onto the shared handle's line and place the shared handle, binding and guard for each gear's own attach point.
    The drawings are shared and identical; only the cut and the position differ per tool, as the shaft in each head's own cell dictates."""
    handles = {h: sprites[f"{h}_s1"] for h in ("tool_handle", "long_shaft")}
    refs = [center_of(im) for im in handles.values()]
    line_ref = sum(x + y for x, y in refs) / len(refs)               # both shared handles lie on (almost) the same line
    binding = sprites["binding_s1"]
    guard = sprites["sword_crossguard"]
    for gear, spec in ALIGNED.items():
        tops = []
        for number in spec["cells"]:
            meas = measure_attach(grid, number)
            name = NAMES[number]
            if meas is None:
                continue
            line, top = meas
            line_canvas, top_canvas = line + 1, top - 1                # the canvas sits one row lower than the cell frame
            delta = round(line_ref - line_canvas)
            dx, dy = delta - delta // 2, delta // 2
            sprites[name] = shifted(sprites[name], dx, dy)
            tops.append(top_canvas + (dx - dy))
        a_join = sum(tops) / len(tops)
        if spec.get("blade"):
            a_cut = a_join - 1                                          # a grip stops under the blade
        else:
            a_cut = head_center_along_line(sprites, [NAMES[n] for n in spec["cells"]], line_ref)   # a shaft runs into the middle of its head
            a_join = a_cut - 3
        for handle, full in handles.items():
            sprites[f"{handle}_{gear}"] = cut_along(full, a_cut)
        sprites[f"binding_{gear}"] = put_center_on_line(binding, line_ref, a_join - (4 if spec.get("blade") else 6))
        if spec.get("guard"):
            sprites[f"sword_crossguard_{gear}"] = put_center_on_line(guard, line_ref, a_join)
    sprites["tool_handle"] = handles["tool_handle"]
    sprites["long_shaft"] = handles["long_shaft"]
    sprites["binding_collar"] = binding
    return sprites


def tint(im, rgb):
    out = Image.new("RGBA", im.size, (0, 0, 0, 0))
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = im.getpixel((x, y))
            if a:
                out.putpixel((x, y), (r * rgb[0] // 255, g * rgb[1] // 255, b * rgb[2] // 255, 255))
    return out


ROLE_TINT = {"handle": (215, 160, 105), "binding": (150, 95, 70), "guard": (240, 200, 130), "head": (205, 222, 245),
             "string": (235, 235, 225), "fletching": (240, 240, 240)}


def stack_preview(grid, out_path, scale=7):
    sprites = all_sprites(grid)
    items = []
    for gear, lay in LAYOUT.items():
        items.append((gear, lay["heads"][0], "tool_handle"))
    for gear in ("pickaxe", "axe", "sword", "spear"):
        items.append((gear, LAYOUT[gear]["heads"][0], "long_shaft"))
    cols = 6
    cell = CANVAS * scale + 8
    rows = (len(items) + cols - 1) // cols
    sheet = Image.new("RGB", (cell * cols, cell * rows), (70, 74, 82))
    for k, (gear, head, handle) in enumerate(items):
        comp = Image.new("RGBA", (CANVAS, CANVAS), (0, 0, 0, 0))
        for role, name in layer_sprites(gear, head, handle):
            comp.alpha_composite(tint(sprites[name], ROLE_TINT[role]))
        sheet.paste(comp.resize((CANVAS * scale, CANVAS * scale), Image.NEAREST), ((k % cols) * cell + 4, (k // cols) * cell + 4), comp.resize((CANVAS * scale, CANVAS * scale), Image.NEAREST))
    sheet.save(out_path)


def preview(grid, numbers, out_path, scale=8):
    cols = 7
    tile_w, tile_h = CELL_W * scale + 8, CELL_H * scale + 8
    rows = (len(numbers) + cols - 1) // cols
    sheet = Image.new("RGB", (tile_w * cols, tile_h * rows), (70, 74, 82))
    for k, n in enumerate(numbers):
        px = cleaned_cell(grid, n)
        im = Image.new("RGBA", (CELL_W, CELL_H), (0, 0, 0, 0))
        for (x, y), v in px.items():
            im.putpixel((x, y), (v, v, v, 255))
        big = im.resize((CELL_W * scale, CELL_H * scale), Image.NEAREST)
        sheet.paste(big, ((k % cols) * tile_w + 4, (k // cols) * tile_h + 4), big)
    sheet.save(out_path)


PART_IDS = [
    "armor_lining", "armor_plate", "arrow_shaft", "arrow_tip", "axe_blade", "binding_collar", "bolt_shaft", "bolt_tip", "boots_core",
    "bowstring", "bow_limb", "chest_core", "cleaver_blade", "crossbow_prod", "crossbow_stock", "heavy_plate", "helmet_core",
    "javelin_head", "leggings_core", "long_shaft", "pickaxe_head", "scimitar_blade", "shovel_head", "spear_tip", "sword_blade",
    "sword_crossguard", "throwing_blade", "throwing_knife_head", "tool_handle", "warhammer_head", "warhammer_heavy_head",
]
HANDHELD = {"pickaxe", "axe", "shovel", "hammer", "warhammer", "spear", "javelin", "sword", "scimitar", "cleaver", "throwing_knife"}
ARMOR_GEARS = ("helmet", "chestplate", "leggings", "boots")   # the tools, weapons and ammo are built by build_gear_art.py
ROLE_INDEX = {"handle": 0, "binding": 1, "guard": 2, "head": 3, "string": 4, "fletching": 5}   # custom_model_data string and color index per role
DEFAULT_TINT = {"handle": 15251576, "binding": 12089942, "guard": 15779970, "head": 13688560, "string": 15461345, "fletching": 15790320}
ASSETS = ROOT / "common" / "src" / "main" / "resources" / "assets" / "barelytinkered"


def write_json(path, data):
    import json
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + chr(10), encoding="utf-8")


def texture_ref(name):
    return f"barelytinkered:item/part/{name}" if name in PART_IDS else f"barelytinkered:item/partlayer/{name}"


def layer_model_id(name, parent):
    return f"barelytinkered:item/gearlayer/{name}_{parent}"


def role_cases(gear):
    """For each role the gear draws: [(role, [(part short id, sprite name), ...])], back to front."""
    lay = LAYOUT[gear]
    roles = []
    if "fletching" in lay:
        roles.append(("fletching", list(lay["fletching"].items())))
    if gear in ALIGNED:
        roles.append(("handle", [("tool_handle", f"tool_handle_{gear}"), ("long_shaft", f"long_shaft_{gear}")]))
        roles.append(("binding", [("binding_collar", f"binding_{gear}")]))
    elif "handle" in lay:
        roles.append(("handle", list(lay["handle"].items())))
    if lay.get("guard"):
        roles.append(("guard", [("sword_crossguard", f"sword_crossguard_{gear}")]))
    roles.append(("head", [(h, h) for h in lay["heads"]]))
    if "string" in lay:
        roles.append(("string", list(lay["string"].items())))
    return roles


def write_all():
    # the old per-tool splits and the earlier single-icon gear definitions are replaced by shared parts
    import shutil
    for old in (ASSETS / "textures" / "item" / "gear", ASSETS / "models" / "item" / "gear"):
        if old.exists():
            shutil.rmtree(old)
    grid = sample_grid()
    sprites = all_sprites(grid)
    used = set()
    for gear in ARMOR_GEARS:
        for _role, cases in role_cases(gear):
            used.update(sprite for _part, sprite in cases)
    for old in (ASSETS / "textures" / "item" / "part", ASSETS / "textures" / "item" / "partlayer"):
        if old.exists():
            shutil.rmtree(old)
    for pid in PART_IDS:
        d = ASSETS / "textures" / "item" / "part"
        d.mkdir(parents=True, exist_ok=True)
        sprites[pid].save(d / f"{pid}.png")
    for name in sorted(used):
        if name not in PART_IDS:
            d = ASSETS / "textures" / "item" / "partlayer"
            d.mkdir(parents=True, exist_ok=True)
            sprites[name].save(d / f"{name}.png")
    made = set()
    for gear in ARMOR_GEARS:
        parent = "handheld" if gear in HANDHELD else "generated"
        composite = []
        for role, cases in role_cases(gear):
            idx = ROLE_INDEX[role]
            sel_cases = []
            for part, sprite in cases:
                mid = layer_model_id(sprite, parent)
                if (sprite, parent) not in made:
                    write_json(ASSETS / "models" / "item" / "gearlayer" / f"{sprite}_{parent}.json",
                               {"parent": f"minecraft:item/{parent}", "textures": {"layer0": texture_ref(sprite)}})
                    made.add((sprite, parent))
                sel_cases.append({"when": part, "model": {"type": "minecraft:model", "model": mid,
                                  "tints": [{"type": "minecraft:custom_model_data", "index": idx, "default": DEFAULT_TINT[role]}]}})
            fallback_model = sel_cases[0]["model"]
            sel_cases.append({"when": "", "model": {"type": "minecraft:empty"}})
            composite.append({"type": "minecraft:select", "property": "minecraft:custom_model_data", "index": idx,
                              "cases": sel_cases, "fallback": fallback_model})
        item_def = {"model": {"type": "minecraft:composite", "models": composite}}
        write_json(ASSETS / "items" / f"{gear}.json", item_def)
        write_json(ASSETS / "items" / f"modular_{gear}.json", item_def)
    print(f"wrote {len(PART_IDS)} part sprites and {len(ARMOR_GEARS)} armor definitions")


def gimp_layers(gear, sprites):
    """Layers for one gear's project, back to front: [(name, sprite, visible)]. Parts are the shared sprites at the current best placement;
    the full-length handles are included uncut so a part can be moved and trimmed by hand."""
    lay = LAYOUT[gear]
    out = []
    if gear in ALIGNED:
        out.append(("tool_handle", sprites["tool_handle"], True))
        out.append(("long_shaft (alternative handle)", sprites["long_shaft"], False))
        out.append(("binding_collar", sprites[f"binding_{gear}"], True))
        if lay.get("guard"):
            out.append(("sword_crossguard", sprites[f"sword_crossguard_{gear}"], True))
        for i, h in enumerate(lay["heads"]):
            out.append((h if i == 0 else f"{h} (alternative head)", sprites[h], i == 0))
    elif gear == "bow":
        out += [("bow_limb", sprites["bow_limb"], True), ("bowstring", sprites["bowstring"], True), ("bow_grip", sprites["bow_grip"], True)]
    elif gear == "crossbow":
        out += [("crossbow_stock", sprites["crossbow_stock"], True), ("crossbow_prod", sprites["crossbow_prod"], True)]
    elif gear in ("arrow", "bolt"):
        out += [(f"{gear}_shaft", sprites[f"{gear}_shaft"], True), (f"{gear}_tip", sprites[f"{gear}_tip"], True),
                (f"{gear}_fletching", sprites[f"{gear}_fletching"], True)]
    else:   # armor: the core is the item icon; plate and lining are the other two parts
        core = lay["heads"][0]
        out += [("armor_lining", sprites["armor_lining"], False), ("armor_plate", sprites["armor_plate"], False), (core, sprites[core], True)]
    return out


def write_ora(path, layers, size=CANVAS):
    """Write a layered OpenRaster file (GIMP opens it with every layer intact). layers are back to front."""
    import io
    import zipfile
    flat = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    for _name, im, visible in layers:
        if visible:
            flat.alpha_composite(im)
    xml = ['<?xml version="1.0" encoding="UTF-8"?>', f'<image w="{size}" h="{size}" version="0.0.3"><stack opacity="1" name="root">']
    for i in range(len(layers) - 1, -1, -1):          # stack.xml lists the top layer first
        name, _im, visible = layers[i]
        xml.append(f'<layer name="{name}" src="data/layer{i}.png" x="0" y="0" opacity="1" visibility="{"visible" if visible else "hidden"}" composite-op="svg:src-over"/>')
    xml.append("</stack></image>")
    with zipfile.ZipFile(path, "w") as z:
        z.writestr(zipfile.ZipInfo("mimetype"), "image/openraster", compress_type=zipfile.ZIP_STORED)
        z.writestr("stack.xml", chr(10).join(xml))
        for i, (_name, im, _visible) in enumerate(layers):
            buf = io.BytesIO()
            im.save(buf, "PNG")
            z.writestr(f"data/layer{i}.png", buf.getvalue())
        for entry, img in (("mergedimage.png", flat), ("Thumbnails/thumbnail.png", flat.resize((size * 4, size * 4), Image.NEAREST))):
            buf = io.BytesIO()
            img.save(buf, "PNG")
            z.writestr(entry, buf.getvalue())


def write_gimp_projects(out_dir):
    out_dir.mkdir(parents=True, exist_ok=True)
    sprites = all_sprites(sample_grid())
    for gear in LAYOUT:
        write_ora(out_dir / f"{gear}.ora", gimp_layers(gear, sprites))
    print(f"wrote {len(LAYOUT)} layered projects to {out_dir}")


if __name__ == "__main__":
    g = sample_grid()
    if len(sys.argv) > 1 and sys.argv[1] == "stack":
        stack_preview(g, os.environ.get("BT_PREVIEW") or os.path.join(os.environ.get("TEMP", "."), "bt_stack_preview.png"))
        print("stack preview written")
    elif len(sys.argv) > 1 and sys.argv[1] == "gimp":
        write_gimp_projects(ROOT / "modular_gear_handoff" / "gimp")
    elif len(sys.argv) == 1:
        write_all()
    elif len(sys.argv) > 1 and sys.argv[1] == "preview":
        nums = [int(a) for a in sys.argv[2:]] or sorted(NAMES)
        preview(g, nums, os.environ.get("BT_PREVIEW") or os.path.join(os.environ.get("TEMP", "."), "bt_parts_preview.png"))
        print("preview written")
