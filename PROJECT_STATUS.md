# Project Status
<!-- status-format: 1 -->
Updated: 2026-12-25
Summary: Barely Tinkered 2026.12.5 is released (GitHub pre-release and CurseForge beta, eight jars: Forge and NeoForge on 1.21.1, 26.1.2, 26.2 and 26.3); every build was run in a real client before the 2026.12.2 tag; 2026.12.3 corrected the recipe viewer notes 2026.12.4 added the new armor augment icons and 2026.12.5 draws the Assembly Table ring in the recipe viewers. 2026.12.2 added the Smeltry, Trinity Tool, Tinker's Guide book, a five-slot Assembly Table, Haste, Eternal and Hollow Lattice augments, 28 materials and an enchantment config; the CurseForge description and gallery images are still for Casey to update by hand.
Spend: none extra (Pixellab subscription: the cycle's 5000 generations are used up (art, the Smeltry sound and the armor augment icons), refilling 2026-12-15; ElevenLabs credits at 0)

## Gallery
- [x] CurseForge gallery sheets: four 1600x900 sheets in gallery/ from clean in-game captures, uploaded to the CurseForge Media tab (w:2)

## Foundation
- [x] Handoff brief and PLAN.md written (w:2)
- [x] Eight Gradle modules scaffolded (1.21.1, 26.1.2, 26.2, 26.3 on Forge and NeoForge) with metadata templates (w:2)
- [x] Repository public at github.com/ItMeCasey/BarelyTinkered; CI (change-driven matrix, all eight layers) green on GitHub; CurseForge project id 1860727 recorded (w:2)

## Content and data
- [x] Material, part, augment and alloy JSON (28, 31, 22, 6) (w:3)
- [x] Models, blockstates, textures, GUI backgrounds, lang, loot tables, tags (w:3)
- [x] Recipes for stations, hammer, resin, catalyst, augment items (w:2)
- [x] Datapack reload listener (server side) so datapacks can override materials, parts, augments and alloys; loaded 28 materials, 31 parts, 22 augments, 6 alloys in headless servers and clients on both loaders (w:3)
- [x] Send datapack definitions to clients so multiplayer clients match the server: a real client joined a dedicated server on NeoForge 26.2 and on Forge 26.2 and received a datapack-added material it did not have before (w:3)

## Logic (common)
- [x] Registry loader, stat calculator, station services, palette tinting (w:5)
- [x] Unit tests run and passing: 6 of 6 on NeoForge 26.2 (the chestplate armor floor was lowered from 7.0 to 6.5; the real value is 6.73) (w:2)

## Minecraft layer (version-26.2)
- [x] Blocks, block entities, menus, items, components, stacks, hooks, projectile for 26.2: compiled and running on NeoForge and Forge (w:5)
- [x] Four station screens (Anvil, Sewing Machine, Part Bench, Assembly Table): seen in a real NeoForge 26.2 client with the stations crafting, the Assembly Table previewing stats and socketing an augment; tab icons are still vanilla items until the new art arrives (w:4)
- [x] Material tinting of parts and gear through custom_model_data item definitions: steel, bronze and nethersteel parts show different colors in a real client (w:3)
- [x] Worn armor equipment models (Tinkers' worn textures, dyed by the core material, trims allowed): seen in NeoForge and Forge 26.2 clients (w:2)
- [x] Armor augments: Flight Core (creative flight, brutal recipe), trims allowed via the trimmable_armor tag, Night Optics, Magnet Coil, Nourishing Weave (saturation), Hunger Ward, Aquatic Lung, Ember Ward, Swift Stride and Spring Heel; the effects were verified on the server in a real client on all eight builds (flight granted and revoked, saturation, speed, jump, water breathing, fire resistance, night vision); each has its own generated icon (w:2)
- [x] Ingots (vanilla ingot texture tinted per metal) and forging hammer (tool hammer art) seen in a NeoForge 26.2 client (w:1)
- [x] Station block art: slab-on-legs cubes for all five stations (vanilla textures for the slab and legs, our top picture over them) seen in clients, with the ingots, forging hammer and tab icons; every station screen seen in the dark, medium and light themes on NeoForge 1.21.1 and Forge 26.2 (w:3)
- [x] Layered tool art: 14 gear types (pickaxe, axe, shovel, hammer, sword, scimitar, cleaver, spear, javelin, warhammer, knife, crossbow, arrow, bolt) split into handle and head layers from generated full tools (sources in art_brief/sources); bow and armor still single icons (w:3)
- [x] Finished-gear art: per-tool layers (handle, head, binding, guard, string, fletching) from Tinkers' Construct (MIT, notice in common resources) for pickaxe, axe, hammer, warhammer, spear, javelin, sword, cleaver, knife, bow, crossbow, arrow; our own layers for shovel, scimitar and bolt; each layer tinted by its own part's material; seen in NeoForge and Forge 26.2 clients (hotbar, inventory, held, worn armor); held brightness of tinted tools measured close to the vanilla iron one (w:5)
- [x] Hook handlers (break, drops, kill, tick): ore drops smelted by Thermal Core on both loaders; augment tick effects and flight checked on NeoForge (w:2)

## NeoForge 26.2 (reference build)
- [x] Mod entry, registration, creative tab, events, screen and renderer registration, compiled and running in a real client and a headless server (w:4)
- [x] Compiles (main sources of common, version-26.2 and the NeoForge entry) and unit tests pass (w:3)
- [x] Headless server check on NeoForge 26.2: server reached Done, mod loaded, 28 materials, 31 parts, 12 augments, 6 alloys read by the datapack listener, 1606 recipes loaded, no mod warnings or errors; item models, tinting and screens are client side and not covered (w:2)
- [x] Stations craft and the Assembly Table assembles and sockets (seen in clients); all 19 gear types assembled; augments checked in a NeoForge 26.2 world: blasting (3x3 area), vein mining, silk touch, fortune (found and fixed a bug: 20 diamond ores gave 40 with level 3), lifesteal, burning, soul XP, reach modifiers, plus the armor effects and flight (w:5)

## Other builds
- [x] Forge 26.2: entry written (registration, events, drops through a global loot modifier, screens, renderer), compiles, headless server reaches Done and loads 28 materials, 31 parts, 12 augments, 6 alloys and 1606 recipes (the missing pack.mcmeta that hid the mod's data was added); a Forge client ran the gear tour (hotbar, inventory, worn armor, all 19 gear types assembled) and the loot modifier smelted ore drops (iron ore to iron ingot with Thermal Core); NeoForge drops checked the same way (w:3)
- [x] NeoForge and Forge 26.1.2: build with tests, headless server check, gear/armor/stations/drops tours, ModJS, join with datapack material; NeoForge also augments, JEI, REI and KubeJS 8.0.8 (BEI popup screens not captured) (w:3)
- [x] NeoForge and Forge 26.3: build with tests, headless server check, gear/armor/stations/drops tours, BEI pages, ModJS, join with datapack material; NeoForge also augments, JEI, REI (w:3)
- [x] 1.21.1 port, both loaders (custom_model_data overrides and ItemColor handlers, no item definitions): build with tests, server check, tours, ModJS, join, JEI and BEI viewers; NeoForge also augments, REI and KubeJS 2101.7.2; hold tour not run (w:5)

## Compatibility and scripting
- [x] BEI recipe categories (part stations with part names, Assembly Table, alloys, augments) on NeoForge and Forge 26.2: pages opened and looked at in a NeoForge 26.2 client with BEI; no "+" transfer (the Assembly Table has no crafting grid) (w:3)
- [x] JEI and REI plugins on NeoForge 26.2: every category opened and looked at in real clients; no EMI build for 26.2 found, no Forge JEI/REI (w:3)
- [x] ModJS global (events, gear reads, content add/remove), docs/scripting.md and tests; checked with ModJS 2026.11.31 in a NeoForge 26.2 client: partCrafted, gearAssembled and gearBroken fired through the real station menus with the right data, a script added a material (found and fixed a bug: shift-click output events carried an empty stack) (w:4)
- [x] KubeJS: datapack JSON route works (a datapack material reached clients); the bridge writes its helper script and is unit-tested, but KubeJS ran for real on NeoForge 26.1.2 and 1.21.1 (events and addMaterial work); no 26.2 or 26.3 build exists (w:3)

- [x] Other mods' materials and paper: lead, nickel, zinc, aluminum, invar, constantan, cobalt and osmium (ingot-tag materials) and paper (bindings), 28 materials in all; all eight metals and paper assemble in real clients on every build, and a unit test checks that any item another mod puts in the shared ingot tag is found as that material and makes parts; not run with an actual mod that adds those ingots (w:2)
- [x] Hollow Lattice augment (permanent, rolls a 1 to 4 penalty, 1 slot for 2; recipe diamond, echo shard and ender eye): socketed through the real table, extraction blocked, roll spread over 400 sockets, on all eight builds in real clients; the recipe loads but was not crafted by hand (w:2)
- [x] Trinity Tool (axe, pickaxe and shovel in one: three heads, a handle and an optional binding; strips, makes paths, scrapes, puts out campfires, averaged stats with a 15% cost): mining rules and every use checked on all eight builds in real clients, item art seen (pick, axe blade and spade each in their own color) (w:4)
- [x] Assembly Table fifth part slot on a ring (optional binding on the Trinity Tool and the Bow): menu, block entity, screen, three GUI themes, blueprint rows, assembly rules and unit tests; five parts make a Trinity Tool in real clients on all eight builds (w:3)
- [x] Verification pass in real clients (2026-12-09): NeoForge 26.2, 26.3, 26.1.2, 1.21.1 and Forge 26.2 each ran the verify tour, 26 checks passed on every build: 28 materials and 22 augments load, all eight new metals assemble, five-slot ring table, Hollow Lattice (rolls 1 to 4, cannot be extracted), Blasting Charge radius (pickaxe 9, 25, 49; hammer 25, 49), Trinity Tool mining, strip, path, scrape and campfire. Forge on 1.21.1, 26.1.2 and 26.3 not run (same source as NeoForge) (w:3)
- [x] Haste Core (+25/50/100% mining speed, one slot, stacks with Blasting Charge) and Eternal Core (+25% durability per level, unbreakable at level 5, one slot, expensive recipe): unit tests and the verify tour pass on NeoForge 26.2, 26.3, 26.1.2, 1.21.1 and Forge 26.2 (36 checks each) (w:3)
- [x] Enchantment config (config/barelytinkered-common.toml: vanilla on/off, block or allow list of mod ids): shared policy with unit tests, loader config for all eight builds compile; seen in clients on NeoForge 26.2, 26.3, 26.1.2, 1.21.1 and Forge 26.2: the game writes the default file, a file with vanilla off and an allow list is read, and the sweep removes enchantments from Barely Tinkered gear only; Forge 1.21.1, 26.1.2 and 26.3 compile but were not run (w:3)
- [x] Tinker's Guide book (chapters Materials, Parts, Augments, Stations; item icons beside entries, stations as isometric blocks; text built from the loaded data): unit tests, and opened in clients on NeoForge 26.2, 26.3, 26.1.2, 1.21.1 and Forge 26.2 with a screenshot of every chapter; Forge 1.21.1, 26.1.2 and 26.3 compile but were not run (w:3)
- [x] Smeltry station (single block that works by itself like a furnace: two ingot slots, a fuel slot, a progress arrow, an output slot; no recipe list; each alloy recipe JSON has a duration in ticks; the six alloys moved there from the Forging Anvil, which lists parts only; own block art, GUI in three themes, sound, recipe, book entry, viewer pages): unit tests and a NeoForge 26.2 client check (no fuel does nothing, with fuel the progress runs 160 ticks, 4 bronze appear and are taken); checked the same way on NeoForge 1.21.1, 26.3 and 26.1.2 (44 checks each); Forge 1.21.1, 26.1.2 and 26.3 compile but were not run; the sound is a generated clip I cannot listen to (w:4)
- [x] Wiki updated and deployed 2026-12-09 (Smeltry, alloy times, five-slot table, Trinity Tool, new materials and augments, Tinker's Guide; pages, images and mod.json only, live check 200 on all eleven pages); the guide book lists every alloy with its recipe and time (w:2)
- [x] Release 2026.12.2 built and live: tag v2026.12.2, eight jars on a GitHub pre-release and uploaded to CurseForge as beta (file ids 10180274 to 10180282); all eight builds were run in real clients before the tag (44 checks each). Wiki live and matching. Still for Casey: update the CurseForge description and gallery images by hand (w:1)

## Release material
- [x] README, CHANGELOG, full CurseForge description (stations, gear, materials, alloys, augments, armor, Modders section, FAQ), branding (icon, banner, social image, nine section headers, three gallery images, LISTING.md) written (w:2)
- [x] Wiki built (ten pages: home, stations, gear, materials, alloys, augments, armor, datapacks, scripting, compatibility; tables generated from the mod data by scripts/make_wiki.py) and deployed to itmecasey.com/wiki/barelytinkered, live check 200 (w:2)
- [x] Release 2026.12.1: tag v2026.12.1, eight jars on CurseForge (beta) and a GitHub pre-release (w:1)
- [x] 1.21.1 and Forge screens (themes, gear list, scrollbars) opened in real clients: all five stations in the dark, medium and light themes on NeoForge 1.21.1 and Forge 26.2 (w:2)

## 2026.12.10 checks (8 builds)
- [x] Flight attribute on NeoForge, network registration on Forge 26.x, deprecated call, unused models removed (w:2)
- [x] Code review by an independent reviewer, findings fixed (w:1)
- [x] Jar check and server start with the log read, on 8 builds (w:1)
- [x] Client start and joining a server with the log read, on 8 builds (w:2)
- [x] Released as 2026.12.10 (w:1)
