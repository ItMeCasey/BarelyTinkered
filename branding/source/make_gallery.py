#!/usr/bin/env python3
"""Section headers and gallery images for the CurseForge page, in the same look as banner.png.

  python branding/source/make_gallery.py

Writes branding/banners/h_<name>.png (description section headers, 1600x92) and the gallery images
features.png, materials.png, augments.png and parts.png (1920x1080). Sprites are the mod's own icons.
"""
import json
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent
sys.path.insert(0, str(HERE))
import make_branding as mb  # noqa: E402


def g_tinted(img, rgb):
    return mb.g.tinted(img, rgb)

DATA = ROOT / "common/src/main/resources/data/barelytinkered/barely_tinkered"
AUG_ICONS = ROOT / "common/src/main/resources/assets/barelytinkered/textures/item/augment"
OUT = ROOT / "branding" / "banners"
BODY = "bahnschrift.ttf"


def font(size):
    return ImageFont.truetype(str(mb.FONTS / BODY), size)


def hexrgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def header(label):
    w, h = 1600, 92
    im = mb.backdrop(w, h).convert("RGBA")
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, w, 3), fill=mb.GOLD)
    icon = mb.frame_icon(60)
    im.alpha_composite(icon, (32, (h - 60) // 2 + 1))
    title = mb.pixel_title(label, 6)
    im.alpha_composite(title, (118, (h - title.height) // 2 + 2))
    return im.convert("RGB")


def title_block(im, text, tagline):
    icon = mb.frame_icon(130)
    title = mb.pixel_title(text, 9)
    tag_font = font(30)
    d = ImageDraw.Draw(im)
    tag_w = int(d.textlength(tagline, font=tag_font))
    total = icon.width + 36 + max(title.width, tag_w)
    x = (im.width - total) // 2
    im.alpha_composite(icon, (x, 40))
    im.alpha_composite(title, (x + icon.width + 36, 40))
    d.text((x + icon.width + 36, 40 + title.height + 14), tagline, font=tag_font, fill=mb.MUTED)


def centered(d, x, y, text, fnt, fill):
    d.text((x - d.textlength(text, font=fnt) / 2, y), text, font=fnt, fill=fill)


def pills(im, y, labels):
    f = font(22)
    d = ImageDraw.Draw(im)
    widths = [int(d.textlength(t, font=f)) + 28 + 12 for t, _ in labels]
    x = (im.width - sum(widths) + 12) // 2
    for (t, on), _ in zip(labels, widths):
        x = mb.pill(im, x, y, t, f, on)


GEAR_LABELS = [
    ("pickaxe", "Pickaxe"), ("axe", "Axe"), ("shovel", "Shovel"), ("hammer", "Hammer"), ("warhammer", "Warhammer"),
    ("sword", "Sword"), ("scimitar", "Scimitar"), ("cleaver", "Cleaver"), ("spear", "Spear"), ("javelin", "Javelin"),
    ("throwing_knife", "Throwing knife"), ("bow", "Bow"), ("crossbow", "Crossbow"), ("arrow", "Arrow"), ("bolt", "Bolt"),
]


def features():
    im = mb.backdrop(1920, 1080).convert("RGBA")
    title_block(im, "BARELY TINKERED", "Build gear from parts. Pick every material.")
    d = ImageDraw.Draw(im)
    f = font(28)
    cols, cell_w, cell_h = 5, 300, 250
    x0 = (1920 - cols * cell_w) // 2
    y0 = 250
    for i, (key, label) in enumerate(GEAR_LABELS):
        cx = x0 + (i % cols) * cell_w + cell_w // 2
        cy = y0 + (i // cols) * cell_h
        spr = mb.outlined(mb.sprite(key), 8)
        im.alpha_composite(spr, (cx - spr.width // 2, cy))
        centered(d, cx, cy + spr.height + 8, label, f, mb.TEXT)
    pills(im, 1000, [("Forge", True), ("NeoForge", True), ("Five crafting stations", False), ("28 materials", False), ("22 augments", False), ("Worn armor", False)])
    return im.convert("RGB")


ICON_H = 140
VANILLA_ITEMS = {"leather": "item/leather", "paper": "item/paper", "string": "item/string",
                 "wool": "block/white_wool", "phantom_membrane": "item/phantom_membrane"}
VANILLA_JAR = Path.home() / ".gradle/caches/fabric-loom/26.2/minecraft-client.jar"


def vanilla_texture(path):
    """A vanilla texture read straight from the Minecraft client jar (nothing from it is stored in the repo)."""
    import io
    import zipfile
    with zipfile.ZipFile(VANILLA_JAR) as z:
        return Image.open(io.BytesIO(z.read(f"assets/minecraft/textures/{path}.png"))).convert("RGBA")



def materials():
    mats = []
    for p in sorted((DATA / "materials").glob("*.json")):
        j = json.load(open(p, encoding="utf8"))
        parts = j["parts"]
        # Head materials show a pickaxe; the others show the vanilla item they are made from.
        shown = "pickaxe" if "head" in parts else VANILLA_ITEMS[p.stem]
        mats.append((j["tier"], p.stem.replace("_", " ").title(), hexrgb(j["color_palette"]["primary"]), shown))
    mats.sort(key=lambda m: (m[0], m[1]))
    im = mb.backdrop(1920, 1080).convert("RGBA")
    title_block(im, "MATERIALS", "28 materials. Every part takes the color and stats of its material.")
    d = ImageDraw.Draw(im)
    name_f, tier_f = font(21), font(19)
    cols, cell_w, cell_h = 10, 190, 255
    x0 = (1920 - cols * cell_w) // 2
    y0 = 250
    for i, (tier, name, rgb, shown) in enumerate(mats):
        cx = x0 + (i % cols) * cell_w + cell_w // 2
        cy = y0 + (i // cols) * cell_h
        if shown == "pickaxe":
            spr = mb.outlined(mb.sprite("pickaxe", head=rgb), 8)
        else:
            spr = mb.outlined(vanilla_texture(shown), 7)
        im.alpha_composite(spr, (cx - spr.width // 2, cy + (ICON_H - spr.height) // 2))
        centered(d, cx, cy + ICON_H + 6, name, name_f, mb.TEXT)
        centered(d, cx, cy + ICON_H + 40, f"Tier {tier}", tier_f, mb.MUTED)
    return im.convert("RGB")


PART_ICONS = ROOT / "common/src/main/resources/assets/barelytinkered/textures/item/part"
WOODEN = {"tool_handle", "long_shaft", "arrow_shaft", "bolt_shaft", "bow_limb", "crossbow_stock"}
PART_TINT = {"bowstring": (232, 230, 222), "binding_collar": (190, 120, 80), "armor_lining": (190, 120, 80)}


def part_tint(stem):
    if stem in PART_TINT:
        return PART_TINT[stem]
    return mb.HANDLE if stem in WOODEN else mb.HEAD


def parts():
    stems = sorted(p.stem for p in PART_ICONS.glob("*.png"))
    im = mb.backdrop(1920, 1080).convert("RGBA")
    title_block(im, "PARTS", f"{len(stems)} parts. Each one is made at a station, from one material.")
    d = ImageDraw.Draw(im)
    name_f = font(21)
    cols, cell_w, cell_h = 8, 238, 192
    x0 = (1920 - cols * cell_w) // 2
    y0 = 250
    for i, stem in enumerate(stems):
        cx = x0 + (i % cols) * cell_w + cell_w // 2
        cy = y0 + (i // cols) * cell_h
        tex = Image.open(PART_ICONS / f"{stem}.png").convert("RGBA")
        spr = mb.outlined(g_tinted(tex, part_tint(stem)), 7)
        im.alpha_composite(spr, (cx - spr.width // 2, cy))
        centered(d, cx, cy + spr.height + 6, stem.replace("_", " ").capitalize(), name_f, mb.TEXT)
    return im.convert("RGB")


# Augment fit icons: the vanilla item that stands for each kind of gear, in a fixed order.
FIT_ICONS = [("helmet", "item/iron_helmet"), ("chestplate", "item/iron_chestplate"), ("leggings", "item/iron_leggings"),
             ("boots", "item/iron_boots"), ("tool", "item/iron_pickaxe"), ("melee", "item/iron_sword"), ("ranged", "item/bow")]
CATEGORY_FIT = {"harvest_tools": "tool", "pickaxe": "tool", "shovel": "tool", "melee_weapons": "melee",
                "ranged_weapons": "ranged", "throwable_weapons": "ranged",
                "helmet": "helmet", "chestplate": "chestplate", "leggings": "leggings", "boots": "boots"}


AUGMENT_BLURB = {
    "aquatic_lung": "Breathe underwater", "blasting_charge": "Mines a wide area, slower",
    "ember_ward": "Resist fire", "flight_core": "Creative flight",
    "haste_core": "Faster mining, one slot", "eternal_core": "Tougher; level 5 unbreakable", "hollow_lattice": "+1 slot, lowers stats", "hunger_ward": "Hunger drains slower",
    "kinetic_capacitor": "Bonus hit while moving", "magnet_coil": "Pulls in nearby items",
    "night_optics": "Night vision", "nourishing_weave": "Restores food over time",
    "prospector_lens": "Fortune on blocks", "serrated_edge": "Extra damage",
    "silken_mesh": "Silk touch", "siphoning_fang": "Heals you on hit",
    "soul_snare": "Bonus XP from kills", "spring_heel": "Jump boost",
    "swift_stride": "Speed boost", "telescopic_shaft": "Extra reach",
    "thermal_core": "Smelts drops", "vein_resonator": "Mines whole veins",
}


def icon16(img):
    """A 32x32 icon reduced to 16x16 (each 2x2 block averaged; a block that is mostly empty stays empty)."""
    if img.size == (16, 16):
        return img
    small = img.resize((16, 16), Image.BOX)
    px = small.load()
    for yy in range(16):
        for xx in range(16):
            r, g, b, al = px[xx, yy]
            px[xx, yy] = (r, g, b, 255) if al >= 128 else (0, 0, 0, 0)
    return small


def augments():
    items = []
    for p in sorted((DATA / "augments").glob("*.json")):
        j = json.load(open(p, encoding="utf8"))
        fits = {CATEGORY_FIT[c.split(":")[1]] for c in j["applicable_categories"]}
        items.append((p.stem.replace("_", " ").title(), [path for key, path in FIT_ICONS if key in fits], p.stem))
    im = mb.backdrop(1920, 1080).convert("RGBA")
    title_block(im, "AUGMENTS", "22 augments. Socket extra abilities into finished gear.")
    d = ImageDraw.Draw(im)
    name_f, blurb_f = font(28), font(20)
    cols, cell_w, cell_h = 4, 440, 128
    x0 = (1920 - cols * cell_w) // 2
    y0 = 236
    for i, (name, fit_icons, stem) in enumerate(items):
        x = x0 + (i % cols) * cell_w
        y = y0 + (i // cols) * cell_h
        # Every icon is 16x16 and drawn at the same 3x scale, like items in the game.
        tile = Image.new("RGBA", (80, 80), (0, 0, 0, 0))
        td = ImageDraw.Draw(tile)
        td.rounded_rectangle((0, 0, 79, 79), radius=10, fill=(255, 255, 255, 14), outline=mb.EDGE, width=2)
        icon = icon16(Image.open(AUG_ICONS / f"{stem}.png").convert("RGBA")).resize((48, 48), Image.NEAREST)
        tile.alpha_composite(icon, (16, 16))
        im.alpha_composite(tile, (x, y + 8))
        d.text((x + 100, y + 2), name, font=name_f, fill=mb.TEXT)
        d.text((x + 100, y + 38), AUGMENT_BLURB[stem], font=blurb_f, fill=mb.MUTED)
        for n, path in enumerate(fit_icons):
            small = vanilla_texture(path).resize((48, 48), Image.NEAREST)
            im.alpha_composite(small, (x + 100 + n * 44, y + 68))
    return im.convert("RGB")


SHOTS = HERE / "shots"


def crop2x(name, box):
    """A crop of a real in-game frame at 2x, nearest neighbour."""
    im = Image.open(SHOTS / name).convert("RGBA").crop(box)
    return mb.big(im, 2)


def card(im, box, radius=14, width=2):
    """A translucent rounded card (drawn on its own layer so the fill blends instead of replacing)."""
    layer = Image.new("RGBA", im.size, (0, 0, 0, 0))
    ImageDraw.Draw(layer).rounded_rectangle(box, radius=radius, fill=(255, 255, 255, 14), outline=mb.EDGE, width=width)
    im.alpha_composite(layer)


def panel_frame(im, spr, x, y):
    card(im, (x - 10, y - 10, x + spr.width + 10, y + spr.height + 10), width=3)
    im.alpha_composite(spr, (x, y))


def arrow(d, x, y, fill):
    d.rectangle((x, y + 10, x + 30, y + 18), fill=fill)
    d.polygon([(x + 30, y), (x + 48, y + 14), (x + 30, y + 28)], fill=fill)


def ingot_icon(path_or_tag):
    """The vanilla item for an alloy input (a tag like c:ingots/copper or an item id)."""
    key = path_or_tag.split(":")[-1]
    key = {"coals": "coal"}.get(key, key)
    if key == "ingots/steel":
        # steel is this mod's own alloy: the iron ingot tinted with steel's color
        mat = json.load(open(DATA / "materials" / "steel.json", encoding="utf8"))
        return tinted_ingot(hexrgb(mat["color_palette"]["primary"]))
    if key.startswith("ingots/"):
        return vanilla_texture("item/" + key.split("/")[1] + "_ingot")
    return vanilla_texture("item/" + key)


def tinted_ingot(rgb):
    base = vanilla_texture("item/iron_ingot")
    px = base.load()
    for yy in range(base.height):
        for xx in range(base.width):
            r, g, b, a = px[xx, yy]
            px[xx, yy] = (r * rgb[0] // 255, g * rgb[1] // 255, b * rgb[2] // 255, a)
    return base


def smeltry():
    im = mb.backdrop(1920, 1080).convert("RGBA")
    title_block(im, "SMELTRY", "Two ingots and a fuel. It works by itself, like a furnace.")
    d = ImageDraw.Draw(im)
    gui = crop2x("smeltry_gui.png", (250, 75, 600, 400))
    panel_frame(im, gui, 110, 300)
    name_f, small_f = font(30), font(22)
    rows = []
    for p in sorted((DATA / "alloy_recipes").glob("*.json")):
        j = json.load(open(p, encoding="utf8"))
        mat = json.load(open(DATA / "materials" / (j["result_material"].split(":")[1] + ".json"), encoding="utf8"))
        rows.append((j, hexrgb(mat["color_palette"]["primary"])))
    rows.sort(key=lambda r: r[0]["duration"])
    x0, y0, rh = 900, 240, 118
    for i, (j, rgb) in enumerate(rows):
        y = y0 + i * rh
        card(im, (x0, y, x0 + 920, y + rh - 14))
        x = x0 + 24
        for n, spec in enumerate(j["inputs"]):
            icon = mb.outlined(ingot_icon(spec.get("tag") or spec.get("item")), 4)
            im.alpha_composite(icon, (x, y + 12))
            d.text((x + 70, y + 62), "x" + str(spec["count"]), font=small_f, fill=mb.TEXT)
            x += 104
            if n < len(j["inputs"]) - 1:
                d.text((x - 32, y + 34), "+", font=name_f, fill=mb.MUTED)
        arrow(d, x + 6, y + 26, mb.GOLD)
        out = mb.outlined(tinted_ingot(rgb), 4)
        im.alpha_composite(out, (x + 70, y + 12))
        d.text((x + 140, y + 58), "x" + str(j["result_count"]), font=small_f, fill=mb.TEXT)
        label = j["result_material"].split(":")[1].replace("_", " ").title()
        d.text((x + 200, y + 12), label, font=name_f, fill=mb.TEXT)
        d.text((x + 200, y + 52), f"{j['duration'] // 20} seconds", font=small_f, fill=mb.MUTED)
    pills(im, 1000, [("Coal, blaze powder or redstone as fuel", True), ("Six alloys", False), ("Each recipe is datapack JSON", False)])
    return im.convert("RGB")


def guide():
    im = mb.backdrop(1920, 1080).convert("RGBA")
    title_block(im, "TINKERS GUIDE", "An in-game book for every material, part, augment and station.")
    d = ImageDraw.Draw(im)
    book = crop2x("guide_stations.png", (107, 41, 730, 438))
    panel_frame(im, book, 90, 250)
    name_f, small_f = font(32), font(22)
    chapters = [("Materials", "Every material and its stats", vanilla_texture("item/iron_ingot")),
                ("Parts", "What each part is for", Image.open(PART_ICONS / "tool_handle.png").convert("RGBA")),
                ("Augments", "What each one does", icon16(Image.open(AUG_ICONS / "haste_core.png").convert("RGBA"))),
                ("Stations", "How each station works", Image.open(ROOT / "common/src/main/resources/assets/barelytinkered/textures/block/smeltry_top.png").convert("RGBA"))]
    x0, y0, rh = 1420, 270, 170
    for i, (name, blurb, icon) in enumerate(chapters):
        y = y0 + i * rh
        card(im, (x0, y, x0 + 420, y + rh - 20))
        ic = mb.outlined(g_tinted(icon, mb.HANDLE) if name == "Parts" else icon, 6)
        im.alpha_composite(ic, (x0 + 16, y + (rh - 20 - ic.height) // 2))
        d.text((x0 + 130, y + 36), name, font=name_f, fill=mb.TEXT)
        d.text((x0 + 130, y + 82), blurb, font=small_f, fill=mb.MUTED)
    return im.convert("RGB")


HEADERS = ["features", "stations", "gear", "materials", "augments", "armor", "alloys", "modders", "faq"]
LABELS = {"features": "Features", "stations": "Stations", "gear": "Gear", "materials": "Materials", "augments": "Augments",
          "armor": "Armor", "alloys": "Alloys", "modders": "Modders", "faq": "FAQ"}


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for key in HEADERS:
        header(LABELS[key]).save(OUT / f"h_{key}.png", optimize=True)
    features().save(OUT / "features.png", optimize=True)
    materials().save(OUT / "materials.png", optimize=True)
    augments().save(OUT / "augments.png", optimize=True)
    parts().save(OUT / "parts.png", optimize=True)
    smeltry().save(OUT / "smeltry.png", optimize=True)
    guide().save(OUT / "guide.png", optimize=True)
    print("wrote gallery")


if __name__ == "__main__":
    main()
