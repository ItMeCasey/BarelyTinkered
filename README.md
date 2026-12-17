# Barely Tinkered

[![Discord](https://img.shields.io/badge/Discord-Join-5865F2?logo=discord&logoColor=white)](https://discord.gg/MjJqA9mheX)

Modular tools, weapons, ranged weapons, ammo and armor. Every piece is built from parts, and every part is made from a material. The material sets the stats and the color. Put the parts together at the Assembly Table and you get one finished piece of gear, then socket augments into it for extra abilities.

## What it adds

- **Five stations:** Forging Anvil (heads, blades, plates, cores), Smeltry (alloys), Sewing Machine (linings, strings, fletching), Part Bench (handles, shafts, limbs, stocks) and Assembly Table (puts the parts together and sockets augments).
- **28 materials** from wood, flint and leather to steel, bronze, damascus steel and nethersteel, plus alloys you smelt together.
- **31 parts** shared across gear types: a handle is the same handle for stats whether it ends up on a pickaxe or a sword, but each tool draws its own version.
- **20 gear types:** pickaxe, axe, shovel, hammer, Trinity Tool (axe, pickaxe and shovel in one), warhammer, spear, javelin, sword, scimitar, cleaver, throwing knife, bow, crossbow, arrows, bolts, and helmet, chestplate, leggings and boots.
- **22 augments** socketed into gear: mining area and vein mining, silk touch, fortune, auto smelt, lifesteal, reach, magnet, night vision, water breathing, fire resistance, speed, jump boost, saturation, slower hunger, creative flight on a chestplate, a mining speed bonus, extra durability up to unbreakable, and a permanent slot-for-stats trade.
- **Tinker's Guide:** an in-game book with chapters for Materials, Parts, Augments and Stations, built from the loaded data.
- Armor takes armor trims and is dyed by its core material.
- Everything is data: materials, parts, augments and alloy recipes are datapack JSON, so datapacks and KubeJS can add, change and remove them.

## Layout

| Folder | Holds |
|---|---|
| `common/` | loader-free logic and the bundled data and assets |
| `version-<mc>/` | Minecraft code shared by Forge and NeoForge for one Minecraft version |
| `neoforge-<mc>/`, `forge-<mc>/` | the loader entry points and Gradle builds |
| `scripts/` | generators for data, art and the headless server check |

Builds exist for NeoForge and Forge on Minecraft 1.21.1, 26.1.2, 26.2 and 26.3. Progress is tracked in `PROJECT_STATUS.md`.

## Part IDs for recipes

Each supported bundled material and part combination has an item ID of the form `barelytinkered:parts/<material>/<part>` on all supported Minecraft versions. Enable advanced tooltips with F3+H and hover over a part to see its ID. Use `barelytinkered:parts/iron/pickaxe_head` to require an iron pickaxe head. In a vanilla crafting recipe, the ingredient is `{"item": "barelytinkered:parts/iron/pickaxe_head"}` on 1.21.1 and `"barelytinkered:parts/iron/pickaxe_head"` on 26.x. To produce one, use `"result": {"id": "barelytinkered:parts/iron/pickaxe_head"}`. The result already has the correct part and material.

Existing bundled parts convert when carried in a player's inventory. Material and part combinations added through datapacks or scripts use the generic `barelytinkered:modular_part` item with part data.

## Credits and licenses

Code is MIT. The tool and weapon layer textures are from Tinkers' Construct (MIT); see `common/src/main/resources/THIRD_PARTY_NOTICES.txt`.
