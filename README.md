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
- Everything is data: materials, parts, gear types, assembly recipes, augments and alloy recipes are datapack JSON, so datapacks, scripts and addon mods can add, change and remove them.
- **Addon & Scripting APIs:** Java mods can compile against `com.itmecasey:barelytinkered-api` (`docs/api.md`), and ModJS/KubeJS packs can script everything via `BarelyTinkered` (`docs/scripting.md`).

## Layout

| Folder | Holds |
|---|---|
| `common/` | loader-free logic and the bundled data and assets |
| `version-<mc>/` | Minecraft code shared by Forge and NeoForge for one Minecraft version |
| `neoforge-<mc>/`, `forge-<mc>/` | the loader entry points and Gradle builds |
| `scripts/` | generators for data, art and the headless server check |

Builds exist for NeoForge and Forge on Minecraft 1.21.1, 26.1.2, 26.2 and 26.3. Progress is tracked in `PROJECT_STATUS.md`.

## Item IDs and Data Components

- **Assembled gear:** unprefixed IDs such as `barelytinkered:pickaxe`, `barelytinkered:sword`, and `barelytinkered:helmet`. Parts and upgrades live in the `barelytinkered:gear_data` component (`gear_type` is optional and IDs accept shorthand without `barelytinkered:`). Stacks created via `/give`, loot tables, or quest rewards automatically hydrate their colors, durability, mining rules, and attributes.
  ```mcfunction
  /give @s barelytinkered:pickaxe[barelytinkered:gear_data={parts:[{part_id:"pickaxe_head",material_id:"damascus_steel"},{part_id:"tool_handle",material_id:"wood"},{part_id:"binding_collar",material_id:"leather"}],augments:{thermal_core:1}}]
  ```
- **Parts:** 31 shape-based item IDs such as `barelytinkered:pickaxe_head`, `barelytinkered:sword_blade`, `barelytinkered:tool_handle`, and `barelytinkered:helmet_core`. The material lives in the `barelytinkered:material` data component:
  ```mcfunction
  /give @s barelytinkered:pickaxe_head[barelytinkered:material="damascus_steel"]
  ```
- **Automatic migration:** Existing tools, weapons, armor, and loose parts saved in pre-2026.12.8 worlds migrate automatically on both NeoForge (registry aliases) and Forge (transmuted on player tick and container open), preserving custom names, enchantments, damage, augments, and stats. Custom script-added parts use `barelytinkered:modular_part`.

## Credits and licenses

Code is MIT. The tool and weapon layer textures are from Tinkers' Construct (MIT); see `common/src/main/resources/THIRD_PARTY_NOTICES.txt`.
