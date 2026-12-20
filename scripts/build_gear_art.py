#!/usr/bin/env python3
"""Builds the finished-gear art from per-tool layers: Tinkers' Construct layers where it has the tool, our own drawn layers where it does not.

Each gear type is a stack of 16 x 16 greyscale layers. A layer has a role, and the role says which part's material tints it:
  H handle   B binding   G guard   HD head   S string   F fletching   (role index in the stack's custom_model_data: 0 1 2 3 4 5)
Tinkers' Construct layers are MIT licensed (see modular_gear_handoff/art_brief/tinkers_layers/LICENSE-TinkersConstruct.txt).

  python scripts/build_gear_art.py preview    # stacked, tinted preview of every tool to $BT_PREVIEW
  python scripts/build_gear_art.py            # writes textures, models and item definitions into the mod
"""
import json
import os
import shutil
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
ART = ROOT / "modular_gear_handoff" / "art_brief"
TIC = ART / "tinkers_layers"
OWN = ART / "own_layers"
ASSETS = ROOT / "common" / "src" / "main" / "resources" / "assets" / "barelytinkered"
# HDA and HDS are the second and third head of a Trinity Tool (axe blade and shovel head); every other gear has one head, HD.
ROLE = {"H": 0, "B": 1, "G": 2, "HD": 3, "S": 4, "F": 5, "HDA": 6, "HDS": 7}

# gear -> layers, back to front: (layer file name, role). A name starting with "own:" is drawn below, the rest are Tinkers' Construct layers.
GEARS = {
    "pickaxe": [("pickaxe__handle", "H"), ("pickaxe__head", "HD"), ("pickaxe__binding", "B")],
    "axe": [("pickaxe__handle", "H"), ("hand_axe__head", "HD"), ("hand_axe__binding", "B")],
    "shovel": [("pickaxe__handle", "H"), ("own:shovel_head", "HD"), ("own:shovel_binding", "B")],
    "trinity_tool": [("pickaxe__handle", "H"), ("own:trinity_pick", "HD"), ("own:trinity_axe", "HDA"), ("own:trinity_shovel", "HDS"), ("pickaxe__binding", "B")],
    "hammer": [("sledge_hammer__handle", "H"), ("sledge_hammer__back", "HD"), ("sledge_hammer__head", "HD"), ("sledge_hammer__front", "HD")],
    "warhammer": [("vein_hammer__handle", "H"), ("vein_hammer__head", "HD"), ("vein_hammer__front", "HD"), ("vein_hammer__grip", "B")],
    "spear": [("javelin__handle", "H"), ("javelin__head", "HD"), ("javelin__guard", "HD"), ("javelin__grip", "B")],
    "javelin": [("javelin__handle", "H"), ("javelin__head", "HD"), ("javelin__guard", "HD"), ("javelin__grip", "B")],
    "sword": [("sword__handle", "H"), ("sword__blade", "HD"), ("sword__guard", "G")],
    "scimitar": [("sword__handle", "H"), ("own:scimitar_blade", "HD"), ("sword__guard", "G")],
    "cleaver": [("cleaver__handle", "H"), ("cleaver__head", "HD"), ("cleaver__guard", "B")],
    "throwing_knife": [("dagger__blade", "HD"), ("dagger__crossguard", "HD")],
    "bow": [("longbow__limb_bottom", "HD"), ("longbow__limb_top", "HD"), ("longbow__grip", "H"), ("longbow__bowstring", "S")],
    "crossbow": [("crossbow__body", "H"), ("crossbow__limb", "HD"), ("crossbow__bowstring", "S")],
    "arrow": [("ammo__arrow_shaft", "H"), ("ammo__arrow_head", "HD"), ("ammo__arrow_feather", "F")],
    "bolt": [("own:bolt_shaft", "H"), ("own:bolt_head", "HD"), ("own:bolt_feather", "F")],
}
HANDHELD = {"pickaxe", "axe", "shovel", "trinity_tool", "hammer", "warhammer", "spear", "javelin", "sword", "scimitar", "cleaver", "throwing_knife"}
# the part ids that can fill each role on each gear (an item definition shows a layer only when its role's part is on the stack)
ROLE_PARTS = {
    "H": ["tool_handle", "long_shaft", "crossbow_stock", "arrow_shaft", "bolt_shaft"],
    "B": ["binding_collar"],
    "G": ["sword_crossguard"],
    "HD": ["pickaxe_head", "axe_blade", "shovel_head", "heavy_plate", "warhammer_head", "warhammer_heavy_head", "spear_tip", "javelin_head",
           "sword_blade", "scimitar_blade", "cleaver_blade", "throwing_blade", "throwing_knife_head", "bow_limb", "crossbow_prod",
           "arrow_tip", "bolt_tip"],
    "S": ["bowstring"],
    "F": ["armor_lining"],
    "HDA": ["axe_blade"],
    "HDS": ["shovel_head"],
}

# Tones used by the Tinkers' Construct layers (dark outline to white highlight); our own layers use the same ramp and the same light direction.
SHOVEL_SHIFT = 1     # pixels the spade and its collar sit to the right of where they were drawn, like the scimitar blade
SCIMITAR_SHIFT = 2   # pixels the blade sits to the right of where it was drawn
TONES = {"o": 0x36, "s": 0x80, "m": 0xB0, "l": 0xD0, "h": 0xEC, "w": 0xFC}


def mask(rows):
    return {(x, y) for y, r in enumerate(rows) for x, c in enumerate(r) if c == "x"}


def shade(pixels, glints=()):
    """Greyscale layer from a pixel set: light from the top left, dark outline, same ramp as the Tinkers' Construct layers."""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    solid = lambda x, y: (x, y) in pixels
    for (x, y) in pixels:
        up, left, down, right = solid(x, y - 1), solid(x - 1, y), solid(x, y + 1), solid(x + 1, y)
        tone = "h" if not up or not left else "s" if not down or not right else "m"
        if (x, y) in glints:
            tone = "w"
        im.putpixel((x, y), (TONES[tone],) * 3 + (255,))
    for y in range(16):
        for x in range(16):
            if (x, y) not in pixels and any(solid(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                im.putpixel((x, y), (TONES["o"],) * 3 + (255,))
    return im


def layer_from(pixels):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for (x, y), c in pixels.items():
        if 0 <= x < 16 and 0 <= y < 16:
            im.putpixel((x, y), c)
    return im


def shift_x(m, dx):
    """The same mask moved dx pixels to the right (a mask is a set of (x, y) pixels or a list of rows, whichever mask() returns)."""
    return {(x + dx, y) for x, y in m}


def own_layers():
    """Layers Tinkers' Construct does not have. Shapes follow the vanilla shovel (spade at the top right) and the tools' join points."""
    out = {}
    out["shovel_head"] = shade(shift_x(mask([
        "................",
        "................",
        "..........xx....",
        ".........xxxx...",
        "........xxxxx...",
        "........xxxxx...",
        ".........xxx....",
        ".........xx.....",
        "................", "................", "................", "................", "................", "................", "................", "................",
    ]), SHOVEL_SHIFT), glints=((12, 3),))
    # Trinity Tool: a pick on the left, an axe blade on the right and a spade at the tip, all on the pickaxe's handle.
    out["trinity_pick"] = shade(mask([
        "................",
        "....xxxxx.......",
        "..xxxxxxxxx.....",
        ".xxx.....xxx....",
        ".xx.......xx....",
        "................", "................", "................", "................", "................", "................", "................", "................", "................", "................", "................",
    ]))
    out["trinity_axe"] = shade(mask([
        "................", "................", "................", "................",
        "............xxx.",
        "...........xxxxx",
        "...........xxxxx",
        "............xxx.",
        "................", "................", "................", "................", "................", "................", "................", "................",
    ]))
    out["trinity_shovel"] = shade(mask([
        "..........xx....",
        ".........xxxx...",
        "........xxxxx...",
        "........xxxxx...",
        ".........xxx....",
        "................", "................", "................", "................", "................", "................", "................", "................", "................", "................", "................",
    ]))
    out["shovel_binding"] = shade(shift_x(mask([
        "................", "................", "................", "................", "................", "................", "................",
        "........x.......",
        ".......xx.......",
        "................", "................", "................", "................", "................", "................", "................",
    ]), SHOVEL_SHIFT))
    # Scimitar: a curved blade, mirrored across its own axis so it bows the other way, and one pixel thicker than before.
    scimitar = mask([
        "................",
        "..............x.",
        ".............xx.",
        ".............xx.",
        "............xxx.",
        "...........xxx..",
        "..........xxx...",
        ".........xxx....",
        "........xxx.....",
        ".......xx.......",
        "................", "................", "................", "................", "................", "................",
    ])
    scimitar = {(15 - y, 15 - x) for x, y in scimitar}                    # reflect across the anti-diagonal: the curve flips, the ends stay
    scimitar |= {(x - 1, y) for x, y in scimitar if 4 <= y <= 12}          # one pixel thicker along the blade's body
    # Moved two pixels right against the handle and guard. The tip row is dropped and nothing sits past x = 14 (the outline needs the last
    # column), which keeps the blade's lean without the flat clipped tip.
    scimitar = {(x + SCIMITAR_SHIFT, y) for x, y in scimitar if y >= 2}
    out["scimitar_blade"] = shade({(x, y) for x, y in scimitar if x <= 14}, glints=((13, 3),))
    # Bolt: Tinkers' Construct's arrow layers with the lower end of the shaft cut off and the fletching moved up to the new end,
    # so it keeps their style but is short and stubby, as a crossbow bolt is.
    arrow = {k: Image.open(TIC / f"ammo__arrow_{k}.png").convert("RGBA") for k in ("shaft", "head", "feather")}
    def pixels(im):
        return {(x, y): im.getpixel((x, y)) for y in range(16) for x in range(16) if im.getpixel((x, y))[3]}
    shaft = pixels(arrow["shaft"])
    a_min = min(x - y for x, y in shaft)
    cut = 8                                                       # 8 along x - y is 4 pixels of length on the diagonal
    out["bolt_shaft"] = layer_from({p: c for p, c in shaft.items() if (p[0] - p[1]) >= a_min + cut})
    out["bolt_head"] = arrow["head"]
    out["bolt_feather"] = layer_from({(x + 4, y - 4): c for (x, y), c in pixels(arrow["feather"]).items()})
    return out


def load_layer(name, own):
    if name.startswith("own:"):
        return own[name[4:]]
    return Image.open(TIC / f"{name}.png").convert("RGBA")


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + chr(10), encoding="utf-8")


TINT = {"H": (215, 160, 105), "B": (150, 95, 70), "G": (240, 200, 130), "HD": (205, 222, 245), "S": (235, 235, 225), "F": (240, 240, 240)}


def tinted(im, rgb):
    out = Image.new("RGBA", im.size, (0, 0, 0, 0))
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = im.getpixel((x, y))
            if a:
                out.putpixel((x, y), (min(255, r * rgb[0] // 200), min(255, g * rgb[1] // 200), min(255, b * rgb[2] // 200), a))
    return out


def preview(out_path, scale=14):
    own = own_layers()
    names = list(GEARS)
    cols, cell = 5, 16 * scale + 12
    rows = (len(names) + cols - 1) // cols
    from PIL import ImageDraw
    sheet = Image.new("RGB", (cols * cell, rows * (cell + 14)), (70, 74, 82))
    d = ImageDraw.Draw(sheet)
    for i, gear in enumerate(names):
        comp = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for layer, role in GEARS[gear]:
            comp.alpha_composite(tinted(load_layer(layer, own), TINT[role]))
        big = comp.resize((16 * scale, 16 * scale), Image.NEAREST)
        sheet.paste(big, ((i % cols) * cell + 6, (i // cols) * (cell + 14) + 18), big)
        d.text(((i % cols) * cell + 6, (i // cols) * (cell + 14) + 2), gear, fill=(255, 255, 255))
    sheet.save(out_path)



LINING = (150, 105, 75)    # the cloth layer's fixed color, a leather brown; the plating and mail layers are dyed with the core's material color


def write_worn_armor():
    """Worn armor: one equipment definition for every modular armor piece. The plating and mail layers are dyeable (the stack's dye color is
    the core part's material color); the cloth lining is a fixed color."""
    root = ASSETS / "textures" / "entity" / "equipment"
    for model, plating, mail, cloth in (("humanoid", "worn__plating_armor", "worn__maille_armor_metal", "worn__maille_armor_cloth"),
                                         ("humanoid_leggings", "worn__plating_leggings", "worn__maille_leggings_metal", "worn__maille_leggings_cloth")):
        d = root / model
        d.mkdir(parents=True, exist_ok=True)
        shutil.copy(TIC / f"{plating}.png", d / "modular_plating.png")
        shutil.copy(TIC / f"{mail}.png", d / "modular_mail.png")
        lining = Image.open(TIC / f"{cloth}.png").convert("RGBA")
        out = Image.new("RGBA", lining.size, (0, 0, 0, 0))
        for y in range(lining.height):
            for x in range(lining.width):
                r, g, b, a = lining.getpixel((x, y))
                if a:
                    out.putpixel((x, y), (min(255, r * LINING[0] // 160), min(255, g * LINING[1] // 160), min(255, b * LINING[2] // 160), a))
        out.save(d / "modular_lining.png")
    layers = [{"texture": "barelytinkered:modular_plating", "dyeable": {"color_when_undyed": -1}},
              {"texture": "barelytinkered:modular_mail", "dyeable": {"color_when_undyed": -1}},
              {"texture": "barelytinkered:modular_lining"}]
    write_json(ASSETS / "equipment" / "modular.json", {"layers": {"humanoid": layers, "humanoid_leggings": layers}})
    old = ASSETS / "textures" / "models" / "armor"
    if old.exists():
        shutil.rmtree(old)                      # the pre-26 armor layer files are no longer used


# Default 24-bit RGB tints when minecraft:custom_model_data is absent (bare item IDs in quests, loot tables, /give, viewers).
DEFAULT_TINT = {"H": 15251576, "B": 12089942, "G": 15779970, "HD": 13688560, "HDA": 13688560, "HDS": 13688560, "S": 15461345, "F": 15790320}


def write_all():
    own = own_layers()
    for old in (ASSETS / "textures" / "item" / "gear", ASSETS / "models" / "item" / "toollayer", ASSETS / "models" / "item" / "gear"):
        if old.exists():
            shutil.rmtree(old)
    OWN.mkdir(parents=True, exist_ok=True)
    for k, im in own.items():
        im.save(OWN / f"{k}.png")
    for gear, layers in GEARS.items():
        parent = "handheld" if gear in HANDHELD else "generated"
        models = []
        for n, (layer, role) in enumerate(layers):
            tex_name = f"{n}_{layer.replace('own:', '')}"
            tex_dir = ASSETS / "textures" / "item" / "gear" / gear
            tex_dir.mkdir(parents=True, exist_ok=True)
            load_layer(layer, own).save(tex_dir / f"{tex_name}.png")
            model_id = f"barelytinkered:item/toollayer/{gear}_{tex_name}"
            write_json(ASSETS / "models" / "item" / "toollayer" / f"{gear}_{tex_name}.json",
                       {"parent": f"minecraft:item/{parent}", "textures": {"layer0": f"barelytinkered:item/gear/{gear}/{tex_name}"}})
            idx = ROLE[role]
            tinted_model = {"type": "minecraft:model", "model": model_id,
                            "tints": [{"type": "minecraft:custom_model_data", "index": idx, "default": DEFAULT_TINT[role]}]}
            # Crafted stacks explicitly write "" for omitted optional roles so those stay hidden; bare stacks (no custom_model_data) hit fallback.
            models.append({"type": "minecraft:select", "property": "minecraft:custom_model_data", "index": idx,
                           "cases": [{"when": ROLE_PARTS[role], "model": tinted_model},
                                     {"when": "", "model": {"type": "minecraft:empty"}}],
                           "fallback": tinted_model})
        item_def = {"model": {"type": "minecraft:composite", "models": models}}
        write_json(ASSETS / "items" / f"{gear}.json", item_def)
        write_json(ASSETS / "items" / f"modular_{gear}.json", item_def)
    write_worn_armor()
    print(f"wrote {len(GEARS)} gear definitions from {sum(len(v) for v in GEARS.values())} layers")


if __name__ == "__main__":
    if len(sys.argv) > 1 and sys.argv[1] == "preview":
        preview(os.environ.get("BT_PREVIEW") or os.path.join(os.environ.get("TEMP", "."), "bt_gear_art_preview.png"))
        print("preview written")
    else:
        write_all()
