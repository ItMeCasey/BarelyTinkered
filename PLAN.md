# Barely Tinkered plan

A smeltery-free, worldgen-free modular gear mod in the Barely family: tools, melee, ranged and thrown weapons, ammo and armor are built from material parts made at four workstations, then combined on an Assembly Table and upgraded with socketed augments. This file is how it is built; the original idea brief from the first agent is [modular_gear_handoff/modular_gear_mod_handoff.md](modular_gear_handoff/modular_gear_mod_handoff.md).

## Decisions

- **Name and id:** Barely Tinkered, mod id `barelytinkered`, group `com.itmecasey.barelytinkered`, repo `ItMeCasey/BarelyTinkered`.
- **License:** MIT. **Version:** `YYYY.M.n`, first release `2026.12.1` (already in every `gradle.properties`).
- **Targets:** Forge and NeoForge on 1.21.1 (Java 21), 26.1.2, 26.2, 26.3 (Java 25): eight modules, eight jars `barelytinkered-<loader>-mc<version>-<mod version>.jar`. (The first agent's brief named only the three 26.x versions; the scaffold added 1.21.1. It stays unless Casey says otherwise.)
- **Reference build:** NeoForge 26.2. Everything is written and checked there first, then ported.
- **No Modrinth.** Release is CurseForge and GitHub only, and only when Casey says so.
- **Hints:** the Tinker's Field Manual item and screen were added by the first agent. Casey's no-hints rule applies to hint text in screens and tooltips; the manual is a reference book. Ask Casey whether it stays before release.

## Layout (as scaffolded)

```
common/src/main/java        Minecraft-free logic (JDK + Gson): defs, registry loader, stat calculator, station rules, palette tinting
common/src/main/resources   assets (models, textures, lang, blockstates) and the data/barely_tinkered defs (materials, parts, augments, alloys)
common/src/test/java        JUnit tests for the logic
version-<mc>/src/main/java  everything that touches Minecraft classes, loader-agnostic (blocks, menus, items, stacks, hooks, client)
version-<mc>/src/main/resources  recipes for that version
forge-<mc>/ neoforge-<mc>/  Gradle build, mod entry class, loader events and registration, mods.toml
scripts/                    generate_data.py, make_assets.py, scaffold_modules.py
```

The version folders hold plain-Minecraft code that calls no loader API. Each loader module only wires registration, events, screens and renderers into it.

## State when this plan was written

Done by the first agent (read from the code, nothing has been compiled or run):

- Logic layer in `common`: 19 materials, 31 parts, 12 augments, 6 alloy recipes as JSON; `GearStatCalculator`, `StationServices` (part craft, alloy, assemble, socket, extract, repair, disassemble, swap part), `PaletteRampGenerator`, six unit tests.
- `version-26.2` Minecraft layer: `ModContent` registry holder with register callbacks, four station blocks and block entities, four menus, all item classes (parts, gear, bow, crossbow, ammo, armor, augment, hammer, manual), `TinkerStacks` (components, tool and attribute builder), `TinkerHooks` (durability and break, AOE and vein mining, drops, combat augments, kill XP, player tick), projectile entity and renderer, tint texture cache, manual screen.
- Assets: block, item and GUI textures, part and augment icons, models, blockstates, lang, loot tables, tags, recipes.
- Eight Gradle modules scaffolded, with `mods.toml` templates only.

Missing (this is the work):

1. **No loader code at all.** No `@Mod` entry, registration, creative tab, event subscribers, config, or networking in any of the eight modules.
2. **No station screens.** The four menus exist but nothing draws them (Forging Anvil, Sewing Machine, Part Bench, Assembly Table), and none are registered.
3. **Hooks are not subscribed.** `TinkerHooks` is never called from block break, drops, kill or player tick events.
4. **Client rendering is incomplete.** Parts and gear are not tinted by material in item models, modular armor has no equipment model wiring, the tint cache is never cleared on resource reload, the projectile renderer is not registered.
5. **Data is classpath-only.** `ensureLoadedFromClasspath` reads the bundled JSON; it does not follow datapack reloads, so datapacks and KubeJS cannot change materials, parts or augments.
6. **`version-26.1.2`, `version-26.3` and `version-1.21.1` have resources only, no Java.** The 26.x builds need the 26.2 sources checked against their API differences; 1.21.1 needs a real port (`ResourceLocation`, no `GuiGraphicsExtractor`, older component, tool and item property APIs).
7. **Required for every new mod and not started:** recipe viewers (BEI first, then JEI, REI, EMI), ModJS then KubeJS, wiki pages, CurseForge description, README, changelog, branding, GitHub CI, tests for the Minecraft layer.
8. **Never built.** The sources have never been compiled, so expect compile errors in every `version-*` folder. Compile errors are fixed in step 2 below, not hunted ahead of writing the missing code.

## Step 1 progress (written, nothing compiled)

- `version-26.2/.../client/screen`: `SelectorStationScreen` (shared scrolling list), `StationScreens` (Anvil, Sewing, Part Bench), `AssemblyTableScreen` (mode tabs, stat drawer). No title or caption text.
- `version-26.2/.../hook/TinkerEvents`: loader-neutral bodies for break, drops, death, player tick.
- `version-26.2/.../data/TinkerDataReloadListener`: reads `barely_tinkered/<group>/*.json` from datapacks on reload. Still open: sending those definitions to multiplayer clients (clients read the bundled defaults today).
- Tinting: `scripts/generate_data.py` now writes item definitions that multiply the greyscale texture by `custom_model_data` color 0, and a `select` on string 0 for the 31 part models; `TinkerStacks` sets that data on part and gear stacks. The existing dynamic-texture code (`PartTextureCache`, `PaletteRampGenerator` use in client) is no longer needed by this path and can be removed once the in-game look is confirmed. Colors may need tuning after a real look.
- `neoforge-26.2/.../NeoForgeBarelyTinkered` and `NeoForgeClientSetup`: registration through `RegisterEvent`, creative tab, game-bus events, server reload listener, menu screens, projectile renderer.
- Known gaps: worn armor still uses the static `modular_layer_*` textures, not material tint; the Tinker's Field Manual screen is unchanged.

## Build order

Each step ends with the status file updated. Builds run only for the module a step touches, through the Gradle slot wrapper, at most two at a time.

1. **Write the missing code on NeoForge 26.2** (no builds yet):
   - Shared in `version-26.2`: four station screens (`AbstractContainerScreen` subclasses using the GUI textures: part list and scroll for the Part Bench, mode tabs and stat drawer for the Assembly Table, alloy and part slots for the Anvil and Sewing Machine), a `TinkerEvents` class holding the handler bodies as plain methods so each loader only forwards to them, a client setup class for tinting and cache clearing.
   - `neoforge-26.2`: `@Mod` entry; `RegisterEvent` for blocks, items, data components, block entities, menus, entities; creative tab; `RegisterMenuScreensEvent`; renderer registration; game-bus events (`BlockEvent.BreakEvent`, `BlockDropsEvent`, `LivingDeathEvent`, `PlayerTickEvent.Post`, reload listener for tint cache).
   - Datapack reload listener so `data/<ns>/barely_tinkered/*` follows `/reload` and datapack overrides; the classpath loader stays as the fallback for tests.
2. **Compile and fix NeoForge 26.2.** Then unit tests, then a headless `runServer` check (registries load, recipes parse, loot tables parse), then one real-client look at each station and an assembled tool, armor piece, bow, crossbow and thrown weapon. Clients launch through `launch-isolated.ps1` and go to DISPLAY6.
3. **Gameplay checks in a world on NeoForge 26.2:** each station crafts its parts; every assemble recipe in the brief; all 12 augments; AOE mining without re-entrancy; broken state; armor stats and Night Optics; ammo propagation to projectiles; menu state survives closing and reopening.
4. **Forge 26.2 entry.** Same shared code, Forge event bus and registration. Build, headless check, one client look.
5. **26.1.2 and 26.3.** Copy the 26.2 Java into `version-26.1.2` and `version-26.3` and fix only real API differences; both loaders each. Build and headless check each.
6. **1.21.1 port** (`version-1.21.1` Java, both loaders): the same content on the older APIs. Build and headless check each.
7. **Compatibility:** BEI via `bei-api` (categories for the four stations, alloys, augment socketing, part recipes, "+" transfer), then JEI, REI, EMI where that version and loader has them; ModJS global per `Mod-Playbook\ROUND_MODJS_AND_HINTS.md` Part A (events, reads, content hooks, typed API, docs, tests); then the KubeJS bridge (recipes and defs are already datapack JSON after step 1). All optional by reflection or soft integration, with a test that the mod runs without each.
8. **Release material, none uploaded until Casey says:** README, CHANGELOG, `curseforge/DESCRIPTION.md` (mod description only: what it does, features, compatibility, FAQ; no install or test notes), branding, wiki Compatibility and Scripting pages, GitHub CI with a change-driven matrix like `SkyblockResources2-Port\.github\scripts\plan_matrix.py`.

## Rules this project follows

- Only the builds a change touches are compiled, tested or version-bumped; say which before pushing.
- `PROJECT_STATUS.md` is kept current in the same session as any change in state.
- No agent playthrough of the finished mod unless Casey asks; "done" means the code is finished and the evidence says so.
- Worktrees and scratch live outside the Desktop.
