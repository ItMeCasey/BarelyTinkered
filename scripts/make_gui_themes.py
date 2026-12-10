#!/usr/bin/env python3
"""Modern station GUIs in three themes (dark, medium, light): a flat look (fills and 1 pixel borders, no bevels or shading), slim result rings, square corners.

  python scripts/make_gui_themes.py            # writes art/gui_themes/<theme>/<station>.png and the preview boards

The slot positions are the ones the menus already use, so a finished theme can replace the current textures without code changes.
Text and items in the preview boards are mock-ups drawn here; in the game they come from the screens.
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "art" / "gui_themes"
PARTS = ROOT / "common" / "src" / "main" / "resources" / "assets" / "barelytinkered" / "textures" / "item" / "part"
FONT = "C:/Windows/Fonts/bahnschrift.ttf"

THEMES = {
    "dark": dict(bg=(25, 28, 34), edge=(8, 9, 12), hi=(46, 51, 60), panel=(32, 36, 43), panel_edge=(14, 16, 20), slot=(15, 17, 21), slot_lo=(9, 10, 13),
                 slot_hi=(50, 56, 66), list_bg=(18, 20, 25), text=(224, 228, 235), muted=(134, 142, 156), sel=(52, 62, 80), accent_scale=1.0),
    "medium": dict(bg=(68, 74, 85), edge=(24, 27, 33), hi=(98, 106, 119), panel=(80, 87, 99), panel_edge=(38, 42, 50), slot=(46, 51, 60), slot_lo=(32, 36, 43),
                   slot_hi=(108, 116, 130), list_bg=(54, 59, 69), text=(238, 241, 246), muted=(176, 184, 197), sel=(104, 116, 138), accent_scale=1.0),
    "light": dict(bg=(207, 212, 219), edge=(88, 95, 107), hi=(246, 248, 250), panel=(224, 228, 234), panel_edge=(150, 157, 168), slot=(178, 185, 196), slot_lo=(138, 146, 158),
                  slot_hi=(248, 250, 252), list_bg=(236, 239, 243), text=(28, 32, 40), muted=(98, 106, 119), sel=(176, 196, 226), accent_scale=0.82),
}
ACCENTS = {"forging_anvil": (232, 122, 50), "smeltry": (226, 84, 52), "sewing_machine": (214, 168, 66), "part_bench": (68, 172, 150), "assembly_table": (90, 142, 232)}
TITLES = {"forging_anvil": "Forging Anvil", "smeltry": "Smeltry", "sewing_machine": "Sewing Machine", "part_bench": "Part Bench", "assembly_table": "Assembly Table"}

# slot top-left corners of the 16 pixel item area, as the menus place them
INPUTS = {
    "forging_anvil": [(83, 23), (83, 49), (103, 49)],
    "smeltry": [(46, 22), (68, 22), (57, 54)],
    "sewing_machine": [(83, 23), (83, 49), (103, 49)],
    "part_bench": [(89, 35)],
    "assembly_table": [(42, 37), (60, 50), (53, 71), (31, 71), (24, 50)],
}
OUTPUT = {"forging_anvil": (144, 34), "smeltry": (130, 34), "sewing_machine": (144, 34), "part_bench": (145, 34), "assembly_table": (121, 50)}


def mix(a, b, t):
    return tuple(round(a[i] * (1 - t) + b[i] * t) for i in range(3))


def accent(station, th):
    a = ACCENTS[station]
    s = th["accent_scale"]
    return tuple(min(255, round(c * s)) for c in a)


def px(d, xy, color):
    d.point(xy, fill=color + (255,))


def rect(d, x0, y0, x1, y1, color):
    d.rectangle((x0, y0, x1, y1), fill=color + (255,))


def cut_box(d, x0, y0, x1, y1, fill, edge, cut=0):
    """A box with a 1 pixel outline and square corners (the cut argument is kept so corners can be softened later)."""
    cut = 0
    pts = [(x0 + cut, y0), (x1 - cut, y0), (x1, y0 + cut), (x1, y1 - cut), (x1 - cut, y1), (x0 + cut, y1), (x0, y1 - cut), (x0, y0 + cut)]
    d.polygon(pts, fill=edge + (255,))
    inner = [(x0 + cut + 1, y0 + 1), (x1 - cut - 1, y0 + 1), (x1 - 1, y0 + cut + 1), (x1 - 1, y1 - cut - 1), (x1 - cut - 1, y1 - 1), (x0 + cut + 1, y1 - 1),
             (x0 + 1, y1 - cut - 1), (x0 + 1, y0 + cut + 1)]
    d.polygon(inner, fill=fill + (255,))


def slot(d, th, sx, sy, tint=None):
    """A flat 18 x 18 slot around the 16 x 16 item area at sx, sy: a fill and a 1 pixel border, no bevel or shading."""
    x0, y0 = sx - 1, sy - 1
    fill = th["slot"] if tint is None else mix(th["slot"], tint, 0.16)
    rect(d, x0, y0, x0 + 17, y0 + 17, th["slot_lo"])
    rect(d, x0 + 1, y0 + 1, x0 + 16, y0 + 16, fill)


def ring_slot(d, th, sx, sy, acc):
    """The result slot: the same slot inside a slim accent ring."""
    x0, y0 = sx - 4, sy - 4
    cut_box(d, x0, y0, x0 + 23, y0 + 23, mix(th["panel"], acc, 0.10), acc, cut=2)
    slot(d, th, sx, sy)


def arrow(d, x, y, acc):
    """A slim arrow, 2 pixels thick, 12 long, centered on y."""
    rect(d, x, y - 1, x + 8, y, acc)
    for i in range(5):
        rect(d, x + 7 + i, y - 1 - (4 - i) + 0, x + 7 + i, y + (4 - i), acc) if False else None
    for i in range(5):
        px(d, (x + 8 + i, y - 4 + i), acc)
        px(d, (x + 8 + i, y + 3 - i), acc)
        px(d, (x + 9 + i, y - 4 + i), acc) if False else None
    rect(d, x + 8, y - 1, x + 12, y, acc)


def inventory(d, th, top):
    for row in range(3):
        for col in range(9):
            slot(d, th, 8 + col * 18, top + row * 18)
    for col in range(9):
        slot(d, th, 8 + col * 18, top + 58)


def window(th, w, h):
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    cut_box(d, 0, 0, w - 1, h - 1, th["bg"], th["edge"], cut=3)
    return im, d


def panel(d, th, x0, y0, x1, y1):
    cut_box(d, x0, y0, x1, y1, th["panel"], th["panel_edge"], cut=2)


def list_panel(d, th, acc, trough=True, x0=12, y0=18, x1=67, y1=71):
    rect(d, x0 - 1, y0 - 1, x1 + 1, y1 + 1, th["panel_edge"])
    rect(d, x0, y0, x1, y1, th["list_bg"])
    if trough:
        rect(d, x1 + 4, y0 - 1, x1 + 9, y1 + 1, th["panel_edge"])
        rect(d, x1 + 5, y0, x1 + 8, y1, th["list_bg"])          # 4 pixels wide inside, the width of the slider


def station_texture(station, theme):
    th = THEMES[theme]
    acc = accent(station, th)
    im, d = window(th, 176, 166)
    panel(d, th, 7, 15, 168, 78)
    list_panel(d, th, acc, x0=12)
    for i, (sx, sy) in enumerate(INPUTS[station]):
        tint = acc if (station == "forging_anvil" and i >= 1) or (station == "sewing_machine" and i >= 1) or (station == "smeltry" and i >= 2) else None
        slot(d, th, sx, sy, tint)
    ox, oy = OUTPUT[station]
    ring_slot(d, th, ox, oy, acc)
    ax = (ox - 4 - 14) if station != "part_bench" else 118
    arrow(d, 126 if station != "part_bench" else 116, 43, acc)
    inventory(d, th, 84)
    return im


def wide_arrow(d, x, y, color):
    """The Smeltry's progress arrow: 24 wide, a 4 pixel shaft and an 8 wide head, centered on y (the screen paints over it as the batch cooks)."""
    rect(d, x, y - 2, x + 15, y + 1, color)
    for c in range(8):
        h = 7 - c
        if h > 0:
            rect(d, x + 16 + c, y - h, x + 16 + c, y + h - 1, color)


def smeltry_texture(theme):
    """Two ingot slots, a fuel slot under them, a wide arrow and the output; no recipe list."""
    th = THEMES[theme]
    acc = accent("smeltry", th)
    im, d = window(th, 176, 166)
    panel(d, th, 7, 15, 168, 78)
    for i, (sx, sy) in enumerate(INPUTS["smeltry"]):
        slot(d, th, sx, sy, acc if i == 2 else None)
    wide_arrow(d, 92, 38, mix(th["panel_edge"], th["muted"], 0.5))
    ox, oy = OUTPUT["smeltry"]
    ring_slot(d, th, ox, oy, acc)
    inventory(d, th, 84)
    return im


def assembly_texture(theme):
    th = THEMES[theme]
    acc = accent("assembly_table", th)
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    cut_box(d, 0, 18, 175, 183, th["bg"], th["edge"])          # the tabs, drawn by the screen, sit above this
    panel(d, th, 7, 31, 168, 98)
    # the five part slots sit on a ring, clockwise from the top; a faint circle joins them
    d.ellipse((50 - 21, 64 - 21, 50 + 21, 64 + 21), outline=mix(th["panel"], acc, 0.35) + (255,), width=1)
    for sx, sy in INPUTS["assembly_table"]:
        slot(d, th, sx, sy)
    ring_slot(d, th, 121, 50, acc)
    arrow(d, 94, 58, acc)
    inventory(d, th, 102)
    # the drawer art the screen uses for the stat panel on the right and the gear list on the left
    cut_box(d, 178, 24, 249, 175, th["bg"], th["edge"])
    rect(d, 182, 28, 245, 171, th["list_bg"])
    return im


def sample_part(name, tint):
    im = Image.open(PARTS / f"{name}.png").convert("RGBA")
    if im.size != (16, 16):
        im = im.resize((16, 16), Image.NEAREST)
    out = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            r, g, b, a = im.getpixel((x, y))
            if a:
                out.putpixel((x, y), (min(255, r * tint[0] // 200), min(255, g * tint[1] // 200), min(255, b * tint[2] // 200), a))
    return out


def font(size):
    return ImageFont.truetype(FONT, size)


def mock(station, theme):
    """The texture plus the text and items the game draws on it, scaled for the preview."""
    th = THEMES[theme]
    acc = accent(station, th)
    base = assembly_texture(theme) if station == "assembly_table" else station_texture(station, theme)
    h = 184 if station == "assembly_table" else 166
    canvas = Image.new("RGBA", (176 + 2 * 78, h + 26), (0, 0, 0, 0))
    ox = 78
    oy = 22
    canvas.alpha_composite(base.crop((0, 0, 176, h)), (ox, oy))
    d = ImageDraw.Draw(canvas)
    f = font(8)
    if station == "assembly_table":
        canvas.alpha_composite(base.crop((178, 0, 250, h)), (ox + 178, oy))
        d.text((ox + 9, oy + 21), "Assembly Table", font=font(11), fill=th["text"] + (255,))
        # tabs
        for i in range(5):
            x = ox + 8 + i * 24
            active = i == 0
            top = oy - 6
            d.rounded_rectangle((x, top, x + 22, oy + 18), radius=0, fill=(th["bg"] if active else th["panel"]) + (255,), outline=th["edge"] + (255,))
            d.rectangle((x + 6, top + 4, x + 16, top + 14), fill=mix(th["muted"], acc, 0.5 if active else 0.0) + (255,))
        # gear list drawer on the left
        cut_box(d, ox - 76, oy + 24, ox - 5, oy + 175, th["bg"], th["edge"])
        rect(d, ox - 72, oy + 28, ox - 9, oy + 171, th["list_bg"])
        rows = [("Tools", 1), ("Pickaxe", 2), ("Axe", 0), ("Shovel", 0), ("Hammer", 0), ("Weapons", 1), ("Sword", 0), ("Scimitar", 0), ("Cleaver", 0), ("Spear", 0), ("Warhammer", 0)]
        for i, (label, kind) in enumerate(rows):
            y = oy + 32 + i * 10
            if kind == 2:
                rect(d, ox - 71, y, ox - 10, y + 9, th["sel"])
            d.text((ox - 69 + (0 if kind == 1 else 4), y), label, font=f, fill=(accent("forging_anvil", th) if kind == 1 else th["text"]) + (255,))
        # ghost parts and a stat list
        for (sx, sy), name in zip(INPUTS["assembly_table"], ["pickaxe_head", "tool_handle", "binding_collar"]):
            ic = sample_part(name, (190, 200, 220))
            ic.putalpha(ic.getchannel("A").point(lambda v: v * 4 // 10))
            canvas.alpha_composite(ic, (ox + sx, oy + sy))
        for i, line in enumerate(["Steel Pickaxe", "Durability 680", "Damage 3.5", "Speed 7.5", "Mining Tier 2", "Slots 0/3"]):
            d.text((ox + 183, oy + 32 + i * 12), line, font=f, fill=(th["text"] if i == 0 else th["muted"]) + (255,))
    else:
        d.text((ox + 8, oy + 3), TITLES[station], font=font(11), fill=th["text"] + (255,))
        names = {"forging_anvil": ["Heavy Plate", "Helmet Core", "Javelin Head", "Leggings Core", "Pickaxe Head"], "sewing_machine": ["Armor Lining", "Binding Collar", "Bowstring"],
                 "part_bench": ["Crossbow Prod", "Crossbow Stock", "Long Shaft", "Sword Crossguard", "Tool Handle"],
                 "smeltry": ["Brass Ingot", "Bronze Ingot", "Electrum Ingot", "Nethersteel", "Steel Ingot"]}[station]
        lx = ox + (13 if station == "part_bench" else 12)
        for i, label in enumerate(names):
            y = oy + 20 + i * 10
            if i == len(names) - 1 and station != "sewing_machine" or (station == "sewing_machine" and i == 2):
                rect(d, lx, y, lx + 54, y + 9, th["sel"])
            d.text((lx + 3, y), label, font=f, fill=th["text"] + (255,))
        # scrollbar thumb
        rect(d, ox + 12 + 55 + 6, oy + 38, ox + 12 + 55 + 9, oy + 52, mix(th["muted"], acc, 0.4))
        ic = sample_part("pickaxe_head", (190, 200, 220))
        canvas.alpha_composite(ic, (ox + OUTPUT[station][0], oy + OUTPUT[station][1]))
        mats = {"forging_anvil": "heavy_plate", "smeltry": "heavy_plate", "sewing_machine": "bowstring", "part_bench": "tool_handle"}
        canvas.alpha_composite(sample_part(mats[station], (205, 215, 235)), (ox + INPUTS[station][0][0], oy + INPUTS[station][0][1]))
    # a hotbar with a few parts so the inventory reads as real
    hot = oy + (160 if station == "assembly_table" else 142)
    for i, name in enumerate(["pickaxe_head", "tool_handle", "sword_blade", "bow_limb", "heavy_plate"]):
        canvas.alpha_composite(sample_part(name, (205, 215, 235)), (ox + 8 + i * 18, hot))
    return canvas


def board(stations, themes, scale, path, cols_gap=24):
    cells = [[mock(s, t) for t in themes] for s in stations]
    cw, ch = cells[0][0].size
    W = len(themes) * (cw * scale + cols_gap) + cols_gap
    H = len(stations) * (ch * scale + cols_gap) + cols_gap + 28
    sheet = Image.new("RGB", (W, H), (40, 42, 48))
    d = ImageDraw.Draw(sheet)
    f = font(20)
    for ti, t in enumerate(themes):
        d.text((cols_gap + ti * (cw * scale + cols_gap) + 6, 6), t.capitalize(), font=f, fill=(235, 238, 244))
    for si, row in enumerate(cells):
        for ti, cell in enumerate(row):
            im = cell.resize((cw * scale, ch * scale), Image.NEAREST)
            bgc = Image.new("RGB", im.size, (96, 124, 84))
            bgc.paste(im, (0, 0), im)
            sheet.paste(bgc, (cols_gap + ti * (cw * scale + cols_gap), 34 + cols_gap + si * (ch * scale + cols_gap)))
    sheet.save(path)


GUI = ROOT / "common" / "src" / "main" / "resources" / "assets" / "barelytinkered" / "textures" / "gui"


def main():
    for theme in THEMES:
        (GUI / theme).mkdir(parents=True, exist_ok=True)
        for station in ("forging_anvil", "smeltry", "sewing_machine", "part_bench"):
            (smeltry_texture(theme) if station == "smeltry" else station_texture(station, theme)).save(GUI / theme / f"{station}.png")
        assembly_texture(theme).save(GUI / theme / "assembly_table.png")
    for theme in THEMES:
        (OUT / theme).mkdir(parents=True, exist_ok=True)
        for station in ("forging_anvil", "smeltry", "sewing_machine", "part_bench"):
            (smeltry_texture(theme) if station == "smeltry" else station_texture(station, theme)).save(OUT / theme / f"{station}.png")
        assembly_texture(theme).save(OUT / theme / "assembly_table.png")
    board(["forging_anvil", "smeltry", "sewing_machine", "part_bench"], list(THEMES), 2, OUT / "preview_stations.png")
    board(["assembly_table"], list(THEMES), 2, OUT / "preview_assembly.png")
    print("wrote", OUT)


if __name__ == "__main__":
    main()
