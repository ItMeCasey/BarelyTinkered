#!/usr/bin/env python3
"""Writes the itmecasey.com wiki for Barely Tinkered from the mod's own data files.

  python scripts/make_wiki.py "<site folder>/wiki/barelytinkered"

Materials, augments and alloys come straight from common/src/main/resources so the tables cannot drift from the game.
"""
import json
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "common/src/main/resources/data/barelytinkered/barely_tinkered"
OUT = Path(sys.argv[1])
(OUT / "pages").mkdir(parents=True, exist_ok=True)
(OUT / "images").mkdir(exist_ok=True)

shutil.copy(ROOT / "branding/icon/icon_256.png", OUT / "images/icon.png")
shutil.copy(ROOT / "branding/banners/banner.png", OUT / "images/header.png")
for n in ("features", "materials", "augments"):
    shutil.copy(ROOT / f"branding/banners/{n}.png", OUT / f"images/{n}.png")


def load(kind):
    return {p.stem: json.load(open(p, encoding="utf8")) for p in sorted((DATA / kind).glob("*.json"))}


def title(s):
    return s.replace("_", " ").title()


def page(slug, front, body):
    head = "---\n" + "\n".join(f"{k}: {v}" for k, v in front.items() if k != "infobox")
    if "infobox" in front:
        head += "\ninfobox:\n" + "\n".join(f"  {k}: {v}" for k, v in front["infobox"].items())
    (OUT / "pages" / f"{slug}.md").write_text(head + "\n---\n" + body.strip() + "\n", encoding="utf8", newline="\n")


materials, augments, alloys, parts = load("materials"), load("augments"), load("alloy_recipes"), load("parts")

page("home", {
    "title": "Barely Tinkered",
    "summary": "Build tools, weapons, ranged weapons, ammo and armor from parts made of different materials, then socket augments.",
    "image": "images/icon.png",
    "infobox": {
        "Loaders": "NeoForge, Forge",
        "Minecraft": "1.21.1, 26.1.2, 26.2, 26.3",
        "Side": "Both (install on the server and the client)",
        "Required mods": "None",
        "License": "MIT",
    },
}, """
![Barely Tinkered](images/header.png)

**Barely Tinkered** builds every tool, weapon, ranged weapon, ammo and armor piece from parts. The material of each part sets how the finished piece performs and what color it is. Parts are made at the [[stations|Forging Anvil, Sewing Machine and Part Bench]], the Assembly Table puts them together, and finished gear takes socketed [[augments]].

![Gear](images/features.png)

## Where to start

1. [[stations]] lists what each station makes.
2. [[gear]] shows which parts every gear type needs and what each part adds.
3. [[materials]] and [[alloys]] cover the 28 materials and how to make the alloys.
4. [[augments]] and [[armor]] cover the abilities you socket into gear.
5. [[interface]] covers the screen themes, the station sounds and Tinker's Guide, the in-game book.
6. [[datapacks]], [[scripting]] and [[compatibility]] are for pack makers.
""")

page("stations", {"title": "Stations", "summary": "The five crafting stations and what each one makes."}, """
Parts come from three stations, alloys at a fourth, and everything is put together at the fifth. Each station has its own screen and takes the material in the slot you give it.

## Forging Anvil

Heads, blades, tips and armor cores from metal and other hard materials, with the Forging Hammer.

| Category | Parts |
|---|---|
| Tool heads | pickaxe head, axe blade, shovel head, heavy plate (hammer) |
| Blades and heads | sword blade, scimitar blade, cleaver blade, spear tip, warhammer head, warhammer heavy head |
| Projectile tips | arrow tip, bolt tip, javelin head, throwing blade, throwing knife head |
| Armor | helmet core, chest core, leggings core, boots core, armor plate |

## Smeltry

Melts two kinds of ingot together into an alloy (see [[alloys]]). Put the two ingots in the top slots and a fuel (coal, blaze powder or redstone) in the slot below them. There is no list to pick from: when the ingots match an alloy it starts by itself, an arrow fills while it works, and the alloy appears in the output slot. No hammer is needed.

## Sewing Machine

Bindings, bowstrings and armor linings from leather, string, wool, paper and phantom membrane: binding collar, bowstring, armor lining.

## Part Bench

Handles, shafts and the wooden parts of ranged weapons: tool handle, long shaft, sword crossguard, arrow shaft, bolt shaft, bow limb, crossbow stock, crossbow prod.

## Assembly Table

Combines the parts into finished gear and shows the stats before you take it. Its five part slots sit on a ring, clockwise from the top; the fifth takes an optional binding collar for the Trinity Tool, the bow and the other tools. It also sockets and extracts [[augments]], repairs gear, takes gear apart and swaps one part for another. A Resonance Extraction Catalyst takes an augment back out.

In the Assemble tab a list on the left holds every tool, weapon, ranged weapon, ammo and armor piece. Pick one and faded part icons appear in the empty input slots, showing which part goes where; a fainter icon is an optional part. Pick the same row again to clear it. Parts are quick-moved into the inputs with Shift-click, and Shift-click on the output takes the result.
""")

page("gear", {"title": "Gear", "summary": "Every gear type, the parts it is made from and what the parts decide."}, """
A tool or weapon is a head or blade and a handle, with an optional binding for extra durability and traits. Which gear you get depends on the head you use.

| Gear | Head part | Handle |
|---|---|---|
| Pickaxe | pickaxe head | tool handle |
| Axe | axe blade | tool handle |
| Shovel | shovel head | tool handle |
| Hammer | heavy plate | tool handle |
| Trinity Tool | pickaxe head, axe blade and shovel head | tool handle |
| Cleaver | cleaver blade | tool handle |
| Spear | spear tip | long shaft |
| Javelin | javelin head or spear tip | tool handle |
| Warhammer | warhammer head or heavy head | tool handle |
| Throwing knife | throwing knife head or blade | tool handle |
| Sword and scimitar | sword blade or scimitar blade, with a crossguard | tool handle |
| Bow | bow limbs and a bowstring | |
| Crossbow | crossbow prod, stock and a bowstring | |
| Arrow and bolt | arrow or bolt tip and shaft | |
| Armor | a core, a plate and a lining ([[armor]]) | |

## What the parts decide

- Durability, mining speed and mining level come from the head, adjusted by the handle and binding.
- Attack damage and attack speed come from the head or blade.
- Draw speed and projectile velocity come from bowstrings and limbs.
- Armor and toughness come from the armor core and plate.
- Traits (Sturdy, Sharp, Tempered, Reinforced, Flexible, Insulated, Lightweight, Padded, Bulwark, Conductive) come from materials.
- Upgrade slots decide how many [[augments]] a piece can hold.

Hold Shift on a piece to see what each part contributes. A part item shows what it adds on its own tooltip, and parts do not stack: each one is a single item.

The creative tab lists every part in every material it can be made of, and one finished sample of every gear type.
""")

rows = []
for stem, m in sorted(materials.items(), key=lambda kv: (kv[1]["tier"], kv[0])):
    h = m["parts"].get("head")
    stats = f'{h["durability"]} | {h["mining_speed"]} | {h["mining_level"].split(":")[1]} | {h["attack_damage"]}' if h else "- | - | - | -"
    made = ", ".join(sorted(k.replace("_", " ") for k in m["parts"]))
    need = " (needs another mod's ingots)" if m.get("requires_external_tag") else ""
    rows.append(f'| {title(stem)}{need} | {m["tier"]} | {stats} | {made} |')
page("materials", {"title": "Materials", "summary": "All 28 materials with tier and head stats."}, """
![Materials](images/materials.png)

Every part is made of a material, which sets its stats and color. Head stats below are the base values for a head or blade of that material.

| Material | Tier | Durability | Mining speed | Mining level | Attack damage | Part kinds |
|---|---|---|---|---|---|---|
""" + "\n".join(rows) + """

Materials without a head (leather, string, wool, phantom membrane) make bindings, bowstrings and armor linings. Tin, silver, lead, nickel, zinc, aluminum, invar, constantan, cobalt and osmium need another mod that adds those ingots (the usual c:ingots tags). Steel, bronze, brass, electrum, damascus steel and nethersteel are [[alloys]].
""")

arows = []
for stem, a in sorted(alloys.items()):
    ins = " + ".join(f'{i["count"]} {(i.get("tag") or i.get("item")).split(":")[1].replace("ingots/", "").replace("_", " ")}' for i in a["inputs"])
    arows.append(f'| {title(stem.replace("_ingot", ""))} | {ins} | {a["result_count"]} | {a["duration"] // 20} s |')
page("alloys", {"title": "Alloys", "summary": "The six alloys made at the Smeltry."}, """
Alloys are made at the Smeltry from ingots you already have, and burn a piece of fuel (coal, blaze powder or redstone) for each batch.

| Alloy | Inputs | Makes | Time |
|---|---|---|---|
""" + "\n".join(arows) + "\n")

CAT = {"harvest_tools": "tools", "melee_weapons": "melee", "ranged_weapons": "ranged", "throwable_weapons": "thrown", "helmet": "helmet",
       "chestplate": "chestplate", "leggings": "leggings", "boots": "boots", "pickaxe": "pickaxe", "shovel": "shovel"}
EFFECT = {
    "aoe_mining": "widens the mined area by one block on every side per level", "vein_mining": "breaks a connected vein (12, 24, 40 blocks)",
    "fortune": "fortune", "silk_touch": "silk touch", "auto_smelt_fire": "smelts what you mine", "magnet": "pulls drops to you",
    "reach": "extra reach", "bleed_pierce": "bleeding and armor piercing", "lifesteal": "heals you when you hit",
    "looting_xp": "more experience from kills", "kinetic_boost": "extra damage while you are moving", "night_vision": "night vision",
    "water_breathing": "water breathing", "fire_resistance": "fire resistance", "saturation": "restores food and saturation over time",
    "slow_hunger": "slows hunger", "speed": "speed", "jump_boost": "jump boost", "creative_flight": "creative flight", "durability": "more durability, unbreakable at level 5", "mining_speed": "mining speed bonus", "expansion": "gives 2 slots for 1, permanently lowers base stats by a rolled amount",
}
grows = []
for stem, a in sorted(augments.items()):
    fits = ", ".join(sorted({CAT.get(c.split(":")[1], c.split(":")[1]) for c in a["applicable_categories"]}))
    excl = ", ".join(title(x.split(":")[1]) for x in a["incompatible_with"]) or "-"
    eff = EFFECT.get(a["effect"]["type"].split(":")[1], a["effect"]["type"])
    grows.append(f'| {title(stem)} | {eff} | {a["max_level"]} | {a["slot_cost_per_level"]} | {fits} | {excl} |')
page("augments", {"title": "Augments", "summary": "All 22 augments, what they do, where they fit and what they cost."}, """
![Augments](images/augments.png)

Augments are crafted items you socket at the Assembly Table. Each one costs slots per level, and a piece only has as many slots as its parts give it. Some cannot share a piece.

| Augment | Effect | Levels | Slots per level | Fits | Cannot be combined with |
|---|---|---|---|---|---|
""" + "\n".join(grows) + """

Flight Core needs a very hard recipe. Armor augments work while the piece is worn.
""")

page("armor", {"title": "Armor", "summary": "Helmets, chestplates, leggings and boots built from parts."}, """
Armor is built from a core, a plate and a lining, at the [[stations]]. It renders on the player in the colors of its materials and takes armor trims like vanilla armor.

Armor [[augments]] (Night Optics, Aquatic Lung, Ember Ward, Nourishing Weave, Hunger Ward, Swift Stride, Spring Heel and Flight Core) work while the piece is worn.
""")

page("interface", {"title": "Interface", "summary": "The three screen themes, the mode button and the station sounds."}, """
Every station screen has a flat look in three themes: dark, medium and light.

## Mode button

A small square button with a gradient glyph sits on the title line of each station, at the right. Click it to switch to the next theme (dark, then medium, then light, then dark again). Hover it to see the name of the current theme. The choice is shared by all four stations and is saved in `config/barelytinkered-gui.txt` in the game folder, so it is kept between sessions. Delete that file to go back to dark.

## Tinker's Guide

An in-game book, crafted from a book and an iron ingot. Use it to open a screen with four chapters on tabs: Materials, Parts, Augments and Stations. Every entry has its icon beside it, the stations are drawn as blocks, and the text is built from what is loaded, so materials, parts and augments added by a datapack or script appear in it. Scroll with the mouse wheel.

## Sounds

Each station has its own sound, played when you take a finished item from its output slot:

| Station | Sound |
|---|---|
| Forging Anvil | a hammer strike on the anvil with a short quench hiss |
| Smeltry | a roar of furnace fire, molten metal poured into a mold, a hiss and a stone clink |
| Sewing Machine | a soft run of stitches and a thread snip |
| Part Bench | a chisel tap, a plane stroke and a clamp click |
| Assembly Table | parts clicking together with a bright final clink |

The Assembly Table plays its sound for every result it gives you, not only when it builds new gear. Everyone nearby hears it. The sounds are in the mod's `sounds.json`, so a resource pack can replace them.
""")

page("datapacks", {"title": "Datapacks", "summary": "Add, change or remove materials, parts, augments and alloys with a datapack."}, """
Everything the mod adds is data in `data/<namespace>/barely_tinkered/`:

| Folder | Holds |
|---|---|
| `materials` | a material: tier, color palette, ingredient and the stats it gives each part kind |
| `parts` | a part: the station that makes it, its category, material cost and stat weights |
| `augments` | an augment: levels, slot cost, the gear categories it fits and its effect |
| `alloy_recipes` | an alloy: inputs, result, whether it needs fuel and its `duration` in ticks |

A new file adds a definition, and a file with the same id replaces one. A multiplayer server sends its definitions to every client when it joins and after a reload, so a modded server needs no matching resource pack.

## A material

```json
{
  "id": "mypack:ruby",
  "tier": 3,
  "color_palette": { "shadow": "#5a0a14", "primary": "#c0182c", "highlight": "#ff6a78" },
  "ingredients": [{ "item": "minecraft:amethyst_shard" }],
  "craftable": true,
  "parts": {
    "head": { "durability": 520, "mining_speed": 7.0, "mining_level": "minecraft:iron", "attack_damage": 3.0, "attack_speed": -0.1 }
  }
}
```

## An augment

```json
{
  "id": "mypack:deep_core",
  "display_item": "minecraft:diamond",
  "max_level": 3,
  "slot_cost_per_level": 1,
  "flat_slot_cost": true,
  "applicable_categories": ["barelytinkered:harvest_tools"],
  "incompatible_with": [],
  "effect": {
    "type": "barelytinkered:durability",
    "levels": [
      { "durability_multiplier": 1.25 },
      { "durability_multiplier": 1.5 },
      { "durability_multiplier": 2.0, "unbreakable": 1 }
    ]
  }
}
```

| Key | What it does |
|---|---|
| `max_level`, `slot_cost_per_level` | how many levels it has and how many slots each level takes |
| `flat_slot_cost` | `true` makes it take its slots once however high the level goes, so each extra copy only raises the level (Haste Core and Eternal Core) |
| `permanent` | `true` means it can never be taken out (Hollow Lattice) |
| `random_level` | `true` rolls the level from 1 to `max_level` when it is socketed, and only one can be socketed (Hollow Lattice) |
| `bonus_slots` | slots it adds to the gear (Hollow Lattice adds 2) |
| `applicable_categories`, `incompatible_with` | the gear categories it fits and the augments it cannot share a piece with |
| `effect.levels` | one object for each level; the keys the mod reads are `mining_speed_multiplier`, `durability_multiplier`, `unbreakable` (any value above 0), `base_stat_multiplier` (lowers durability, mining speed, damage, armor and toughness) and `radius` (read for Blasting Charge only) |

The mining speed, durability, unbreakable and base stat keys work on any augment you define, as do the slot keys. Abilities such as flight, lifesteal or area mining are built into the mod and tied to its own augments, so a new augment adds numbers, not a new ability. `display_item` must be an item that exists: a datapack cannot add the augment item itself.

## An alloy

```json
{
  "id": "mypack:glass_steel",
  "result_item": "minecraft:iron_ingot",
  "result_count": 3,
  "result_material": "barelytinkered:steel",
  "inputs": [ { "tag": "c:ingots/iron", "count": 1 }, { "item": "minecraft:quartz", "count": 1 } ],
  "requires_flux": true,
  "duration": 300
}
```

The Smeltry makes alloys. `requires_flux` means it burns a piece of fuel for the batch, and `duration` is how long the batch takes in ticks (20 to a second, at least 20, 200 when left out).

Look at the files in the mod jar for every field: they are the same format the mod uses itself. For scripts see [[scripting]].
""")

shutil.copy(ROOT / "docs/scripting.md", OUT / "pages/_scripting_src.md")
src = (OUT / "pages/_scripting_src.md").read_text(encoding="utf8")
(OUT / "pages/_scripting_src.md").unlink()
body = src.split("\n", 1)[1].lstrip("\n")
page("scripting", {"title": "Scripting with ModJS and KubeJS", "summary": "Listen to events, read gear and change materials, parts, augments and alloys from scripts."}, body)

page("compatibility", {"title": "Compatibility", "summary": "Recipe viewers and scripting mods that work with Barely Tinkered, by Minecraft version."}, """
None of these is required. Barely Tinkered runs the same without any of them.

## Recipe viewers

Pages come from the same data the game runs: one category for each station, the Assembly Table, alloys and augments. In JEI and REI each part and material is its own ingredient, so clicking one part shows only the recipe that makes it.

| Viewer | NeoForge, all versions | Forge 1.21.1 | Forge 26.1.2, 26.2, 26.3 |
|---|---|---|---|
| Barely Enough Items | yes | yes | yes |
| JEI | yes | yes | no |
| REI | yes | no | no |
| EMI | no | no | no |

No EMI build exists for 26.2 or 26.3, and REI and JEI do not exist for the Forge builds marked no.

## Scripting

| Mod | What it gets |
|---|---|
| ModJS | the `BarelyTinkered` global with events, reads and content changes, see [[scripting]]. Checked on NeoForge and Forge, all four versions |
| KubeJS | the same API as `global.BarelyTinkered`, and every definition and recipe as datapack JSON. Run for real on NeoForge 1.21.1 and 26.1.2; KubeJS has no 26.2 or 26.3 build yet, so the datapack route is the one there |

## Multiplayer

A server sends its materials, parts, augments and alloy recipes to each client when it joins and after a reload.
""")

nav = [
    {"title": "Getting started", "pages": [{"slug": "home", "title": "Barely Tinkered"}, {"slug": "stations", "title": "Stations"}]},
    {"title": "Building gear", "pages": [{"slug": s, "title": t} for s, t in (("gear", "Gear"), ("materials", "Materials"), ("alloys", "Alloys"), ("augments", "Augments"), ("armor", "Armor"))]},
    {"title": "Using it", "pages": [{"slug": "interface", "title": "Interface"}]},
    {"title": "Pack makers", "pages": [{"slug": s, "title": t} for s, t in (("datapacks", "Datapacks"), ("scripting", "Scripting with ModJS and KubeJS"), ("compatibility", "Compatibility"))]},
]
mod = {
    "name": "Barely Tinkered",
    "tagline": "Tools, weapons, ranged weapons, ammo and armor built from material parts at five stations, with socketed augments, for Forge and NeoForge.",
    "icon": "images/icon.png",
    "home": "home",
    "minecraft": "1.21.1, 26.1.2, 26.2, 26.3",
    "loaders": "NeoForge, Forge",
    "license": "Barely Tinkered is released under the MIT License.",
    "links": [
        {"label": "Source", "url": "https://github.com/ItMeCasey/BarelyTinkered"},
        {"label": "Issues", "url": "https://github.com/ItMeCasey/BarelyTinkered/issues"},
    ],
    "nav": nav,
}
(OUT / "mod.json").write_text(json.dumps(mod, indent=2) + "\n", encoding="utf8", newline="\n")
print("wrote", OUT)
