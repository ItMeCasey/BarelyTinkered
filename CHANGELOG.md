# Changelog

## 2026.12.10

- On NeoForge, the Flight Core gives flight through NeoForge's flight attribute, so it no longer conflicts with other mods that give flight.
- On Forge 26.1.2, 26.2 and 26.3, the mod's sync message uses Forge's current network registration.
- Replaced a call that Minecraft has deprecated.
- Removed 49 model files that nothing used.

## 2026.12.9

- **Visible fallback icons for bare gear IDs:** Updated all 20 canonical and 20 legacy 26.x gear item definitions (`assets/barelytinkered/items/*.json`) so layers without `minecraft:custom_model_data` fall back to visible default-tinted models (wood handle, steel/iron head/armor, bronze guard, leather binding, bowstring) instead of `minecraft:empty`. Bare item IDs in Barely Questing, loot tables, recipe viewers, and `/give` now render properly while crafted gear with omitted optional roles (e.g., no binding collar) keeps those layers hidden.
- **1.21.1 base models:** Updated all 32 non-armor base item models (`models/item/<gear>.json` and `modular_<gear>.json`) to draw all layers instead of only `layer0` when `custom_model_data` is absent.

## 2026.12.8

- **Clean item IDs (Tinkers' layout):** Dropped the `modular_` prefix on all 20 gear items (`barelytinkered:pickaxe`, `barelytinkered:sword`, `barelytinkered:helmet`, etc.) and switched to 31 part-shape items (`barelytinkered:pickaxe_head`, `barelytinkered:sword_blade`, `barelytinkered:tool_handle`, etc.) with the material stored in the `barelytinkered:material` data component.
- **Automatic zero-loss migration:** All existing tools, weapons, armor, and loose parts from earlier versions (`2026.12.1`–`2026.12.7`) migrate automatically across both NeoForge (via registry aliases) and Forge (via hidden legacy shims transmuted on player tick and container open). Custom names, enchantments, durability, augments, stats, and pre-2026.12.7 armor attribute fixes are all preserved.
- **Clean Creative Tab & recipe viewers:** The creative tab and BEI/JEI/REI now show the clean unprefixed gear and one representative entry per part shape (~89 items instead of 751). Legacy shim items are tagged in `#barelytinkered:legacy_items` and hidden from BEI and JEI.
- **Shorthand `barelytinkered:gear_data` & auto-hydration:** `gear_type` is now optional (inferred from the item ID), and `part_id`, `material_id`, and `augment` keys accept unprefixed shorthand. Gear spawned via `/give`, loot tables, datapack recipes, or quest rewards automatically hydrates its textures/colors, durability, mining rules, and attribute modifiers.
- **Full ModJS & KubeJS extensibility:** Added `addGearType` (custom weapons, tools, ranged gear, and armor backed by any base gear shell), data-driven Assembly Table recipes (`addAssembly`, with all 20 built-in recipes moved to `data/barelytinkered/barely_tinkered/assemblies/`), `model_template` for custom parts, any-item `display_item` augments with generic stat bonus keys, trait/augment gameplay hooks (`onTrait`/`onAugment` for `attack`, `mine`, `kill`, `tick`, and `hurt`), and stack builders (`makePart`, `makeAugment`, `makeGear`, `makeGearFromJson`). All 6 definition groups sync to multiplayer clients and update recipe viewer caches automatically.
- **Public Java Modder API (`com.itmecasey:barelytinkered-api`):** Added a self-contained API jar (`com.itmecasey.barelytinkered.api`) across all 8 builds with fluent builders (`MaterialBuilder`, `PartBuilder`, `GearTypeBuilder`, `AssemblyBuilder`, `AugmentBuilder`, `AlloyBuilder`), load-order safe registration, `ServiceLoader` plugin discovery (`BarelyTinkeredPlugin`), typed `ItemStack` helpers (`TinkerStackApi`), and `docs/api.md`.

## 2026.12.7

- Fixed worn modular armor pieces sharing the same attribute modifier IDs, which caused only one piece's armor, toughness, knockback resistance, and movement speed to apply and unequipping one piece to drop the rest. Each armor slot now uses its own modifier IDs so full sets stack properly.
- Existing modular armor crafted in earlier versions automatically migrates its attribute modifier IDs when carried or worn.
- Fixed missing item definitions for bundled modular parts (`barelytinkered:parts/<material>/<part>`) on Minecraft 26.1.2, 26.2, and 26.3 so they render with their part sprites instead of missing textures in inventories and recipe viewers.

## 2026.12.6

- Modular helmets, chestplates, leggings, and boots now have their equipment slots by default on Minecraft 26.x.
- Bundled parts have material-specific item IDs on all supported Forge and NeoForge versions. Use IDs such as `barelytinkered:parts/iron/pickaxe_head` in recipes or press F3+H and hover over a part to find its ID.
- Existing bundled parts convert when carried in a player's inventory.

## 2026.12.5

- Recipe viewer pages (JEI, REI, BEI): the Assembly Table pages now draw the five part slots in the same ring as the table's screen, with the arrow and output level with it. Slots a gear type does not use show empty. The other categories keep their row.

## 2026.12.4

- New icons for the eight armor augments: an eye for Night Optics, bubbles for Aquatic Lung, a flame in a shield for Ember Ward, a wheat wreath for Nourishing Weave, a drumstick for Hunger Ward, a winged boot for Swift Stride, a coil spring for Spring Heel and a purple feather for Flight Core. They replace the recolored orbs everywhere the icons show: inventories, the Tinker's Guide and recipe viewers.

## 2026.12.3

- Recipe viewer pages (BEI, JEI, REI): the augment notes now match each augment. Augments that cost one slot in total say "slot in total", permanent ones say "permanent", and Hollow Lattice says "Random 1 to 4, permanent". Its page always shows level 1 instead of a different roll each time. The alloy note ("Smelts for N seconds") is now a language entry.

## 2026.12.2

- Smeltry: a new station block that makes the six alloys. Put two kinds of ingot in the top slots and a fuel (coal, blaze powder or redstone) below, and it works by itself like a furnace: no list to pick from, an arrow fills for the alloy's duration, then the alloy appears in the output slot and the ingots and one fuel are used up. Each alloy recipe has a `duration` in ticks in its JSON (bronze 8 seconds up to nethersteel 15). No hammer is needed. The Forging Anvil no longer makes alloys: its list shows parts only, and its second ingot slot is gone (anything left in it from an older save is handed back when the anvil is opened). The Smeltry has its own sound, GUI in the three themes, block and recipe (stone bricks, a furnace and iron ingots).
- Tinker's Guide: a book (crafted from a book and an iron ingot) with four chapters, Materials, Parts, Augments and Stations. Every entry has its item icon beside it, and the stations are drawn as isometric blocks. The text is built from the loaded data, so materials, parts and augments added by a datapack or script appear in it. Its icon is the vanilla book in our colors.
- A standard config file, `config/barelytinkered-common.toml`, for enchantments on Barely Tinkered gear: a switch for vanilla enchantments, and a block list or allow list of mod ids for the enchantments other mods add. Disallowed enchantments are removed from gear a player carries.
- Haste Core augment: +25%, +50% and +100% mining speed at levels 1 to 3. It takes one slot however many levels it has, so each extra core only raises the bonus, and it stacks with Blasting Charge. Fits harvest tools.
- Eternal Core augment: +25% durability per level up to +100% at level 4, and at level 5 the gear cannot lose durability. One slot at every level. Fits tools, weapons and armor. It is expensive on purpose: a nether star pair, five diamond blocks, a netherite block and a heart of the sea for each core.
- The Assembly Table has a fifth part slot, between the four and the output. The Trinity Tool and the Bow take an optional binding collar in it, like the other tools. Tables already in a world keep their items.
- Trinity Tool: an axe, pickaxe and shovel in one, built at the Assembly Table from a pickaxe head, an axe blade, a shovel head and a tool handle. It mines everything those three tools mine, strips logs, scrapes and unwaxes copper, makes paths and puts out campfires. Its base stats are the average of the three heads, and covering three jobs costs it 15% durability and mining speed. Each head keeps its own material color.
- Blasting Charge now adds one block of radius per level on every side of the tool's own area: pickaxes and shovels go 3x3, 5x5, 7x7 and hammers 5x5, 7x7, 9x9. It no longer digs two blocks deep.
- Hollow Lattice augment: costs 1 slot and gives 2, so the gear nets one more free slot. When it is socketed it rolls a penalty level from 1 to 4 that lowers the gear's base stats (durability, mining speed, damage, armor, toughness) by 8% per level. It is permanent and cannot be extracted. One per item.
- Paper, a tier 1 binding material, and eight more materials from other mods' ingots: lead, nickel, zinc, aluminum, invar, constantan, cobalt and osmium (28 in all). Each one uses the shared `c:ingots/<name>` tag, so it works with any mod that adds those ingots and stays uncraftable when none does.

## 2026.12.1

First release (Minecraft 1.21.1, 26.1.2, 26.2 and 26.3, NeoForge and Forge).

- Four crafting stations and 31 parts across 19 materials.
- 19 gear types built at the Assembly Table, with stats from the parts' materials.
- 19 socketed augments, including worn-armor effects and creative flight.
- Armor renders on the player, dyed by its core material, and accepts armor trims.
- Materials, parts, augments and alloy recipes are datapack JSON and are sent to multiplayer clients.
- Flat station screens in dark, medium and light, switched with a mode button on each title line; the choice is saved.
- The Assembly Table lists every tool, weapon, ranged weapon, ammo and armor piece; picking one shows faded part icons in the inputs.
- A sound for each station when a finished item is taken from its output slot.
- Part icons from Tinkers' Construct part textures and tool layers, and a quilted pad for the armor lining.
- Part tooltips show what the part adds; parts are single items; the creative tab lists every part and one sample of every gear type.
- JEI and REI treat each part and material as its own ingredient, so a click shows only that part's recipe.
- Draggable scrollbars on the station lists.
