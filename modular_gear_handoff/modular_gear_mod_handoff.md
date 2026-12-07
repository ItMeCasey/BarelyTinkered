# Modular Gear Mod — Agent Handoff & Architecture Brief

## Project Overview
A Tinkers'-style modular armor, weapon, and tool mod **without** multiblock smelteries, liquid casting, or custom worldgen—relying instead on station-crafted parts, material traits, socketed augments, and gear assembly.

* **Target Loaders:** Forge and NeoForge
* **Target Minecraft Versions:** `26.1.2`, `26.2`, and `26.3`
* **Architecture Pattern:** Multi-loader (`common`, `forge`, `neoforge`) with versioned client/rendering/input adapters where `26.1.2`, `26.2`, and `26.3` differ.

---

## Included Data & Asset Files

### Data Files
* `common/src/main/resources/data/modulargear/modular_gear/materials/steel.json`
* `common/src/main/resources/data/modulargear/modular_gear/augments/blasting_charge.json`
* `common/src/main/resources/data/modulargear/modular_gear/augments/silken_mesh.json`
* `common/src/main/resources/data/modulargear/modular_gear/parts/heavy_plate.json`
* `common/src/main/resources/data/modulargear/modular_gear/parts/chest_core.json`

### Transparent PNG Assets (`assets/transparent_pngs/`)
* `01_tool_weapon_parts_3x3.png` — 3x3 greyscale tool & weapon parts (tool handle, long shaft, binding collar, sword crossguard, pickaxe head, axe blade, shovel head, sword blade, heavy hammer plate)
* `02_armor_parts_3x2.png` — 3x2 greyscale modular armor parts (helmet core, chestplate core, leggings core, boots core, armor plate, armor lining)
* `03_ranged_throwable_parts_3x3.png` — Greyscale ranged & throwable weapon parts (bow limbs, bowstring, crossbow stock/prod, arrows/bolts, throwing knife/javelin)
* `04_melee_blades_projectile_tips_3x3.png` — Greyscale broad blades & tips (cleaver blade, curved scimitar blade, spear tip, warhammer head, barbed bolt tips, throwing blade)
* `05_socket_augments_4x3.png` — 4x3 colored socket augment icons (Silken Mesh, Prospector Lens, Thermal Core, Blasting Charge, Vein Resonator, Telescopic Shaft, Serrated Edge, Siphoning Fang, Kinetic Capacitor, Soul Snare, Night Optics, Magnet Coil)
* `06_gui_assembly_table.png` — Assembly Table GUI background with top tabs and side stat drawer
* `07_gui_part_bench.png` — Part Bench GUI background with part selector panel and input/output slots

---

## Workstation Roles & Parts Made by Each Station

| Workstation | Primary Role | Parts & Components Produced |
| :--- | :--- | :--- |
| **Forging Anvil** | Hot/heavy metal shaping for blades, tool heads, armor plates, and metal projectile tips | Pickaxe head, axe blade, shovel head, sword blade, heavy hammer plate, cleaver blade, curved scimitar blade, spear tip, warhammer head, barbed bolt tips, throwing blade, armor plate, helmet/chest/leggings/boots cores |
| **Sewing Machine (Tailor Table)** | Cutting, stitching, and weaving cloth, fiber, leather, and cordage components | Bowstring, armor lining, padded/silken bindings, quiver/strap fittings, cloth/fiber backing layers |
| **Part Bench** | Precision shaping and sizing of hafts, shafts, bow/crossbow frames, and standard/composite parts | Tool handle, long shaft, binding collar, sword crossguard, bow limbs, crossbow stock/prod, arrow/bolt shafts, selectable modular parts |
| **Assembly Table** | Combining modular parts into functional gear and socketing augments | Completed tools, melee/ranged/thrown weapons, modular armor pieces, and augment-socketed gear |

---

## Pseudo Recipes by Station

### 1. Forging Anvil (Metal Parts & Armor Cores)
* **Pickaxe Head / Axe Blade / Shovel Head / Heavy Hammer Plate:**
  * `INPUT: <metal_ingot_or_block_by_cost> + (optional) <hammer_or_flux_catalyst> -> OUTPUT: modular_part(category="head", part=<head_type>, material=<mat>)`
* **Sword Blade / Cleaver Blade / Scimitar Blade / Spear Tip / Warhammer Head:**
  * `INPUT: <metal_ingot_or_block_by_cost> -> OUTPUT: modular_part(category="blade_or_head", part=<weapon_head>, material=<mat>)`
* **Armor Core (Helmet, Chestplate, Leggings, Boots) & Armor Plate:**
  * `INPUT: <metal_ingot_or_block_by_cost> -> OUTPUT: modular_part(category="armor_core" | "armor_plate", part=<armor_part>, material=<mat>)`

### 2. Sewing Machine (Cloth, Fiber & Cordage Parts)
* **Bowstring:**
  * `INPUT: <string_or_fiber_bundle> x2..3 + <wax_or_resin_thread> (optional) -> OUTPUT: modular_part(category="bowstring", part="bowstring", material=<fiber_mat>)`
* **Armor Lining:**
  * `INPUT: <wool_cloth_or_woven_fiber> x2..3 -> OUTPUT: modular_part(category="armor_lining", part="armor_lining", material=<cloth_mat>)`
* **Fiber/Cloth Binding Collar & Strap/Quiver Fittings:**
  * `INPUT: <leather_or_cloth_strip> + <thread_or_string> -> OUTPUT: modular_part(category="binding", part="binding_collar", material=<fiber_mat>)`

### 3. Part Bench (Hafts, Shafts, Ranged Frames & Selected Parts)
* **Tool Handle / Long Shaft:**
  * `INPUT: <wood_or_rod_material> (count = part.material_cost) + selected_part_id -> OUTPUT: modular_part(category="handle" | "shaft", part=<handle_or_shaft>, material=<mat>)`
* **Sword Crossguard:**
  * `INPUT: <handle_or_bar_material> (count = part.material_cost) + selected_part_id="sword_crossguard" -> OUTPUT: modular_part(category="guard", part="sword_crossguard", material=<mat>)`
* **Bow Limbs / Crossbow Stock & Prod:**
  * `INPUT: <wood_or_composite_material> (count = part.material_cost) + selected_part_id=<ranged_part> -> OUTPUT: modular_part(category="bow_limb" | "crossbow_stock" | "crossbow_prod", part=<ranged_part>, material=<mat>)`
* **Arrow / Bolt Shafts & Throwing Knife/Javelin Haft:**
  * `INPUT: <shaft_or_rod_material> (count = part.material_cost) + selected_part_id=<projectile_or_throw_part> -> OUTPUT: modular_part(category="shaft", part=<projectile_part>, material=<mat>)`

---

## Combining Parts into Functional Tools & Weapons (Assembly Table)

Staging slots accept modular parts, validate part compatibility, aggregate stats/traits from each part's material and weights, and emit a functional item stack with custom gear data components.

* **Standard Harvest Tool (Pickaxe / Axe / Shovel / Hammer):**
  * `head` (Anvil) + `tool_handle` or `long_shaft` (Part Bench) + `(optional) binding_collar` (Part Bench or Sewing Machine) -> **Functional Tool** (combines head durability/mining speed/tier/damage, handle/shaft multipliers, and binding flat durability/traits)
* **Melee Weapon — Sword / Scimitar:**
  * `sword_blade` or `curved_blade` (Anvil) + `sword_crossguard` (Part Bench) + `tool_handle` (Part Bench) + `(optional) binding_collar` -> **Functional Melee Sword**
* **Melee Weapon — Cleaver / Spear / Polearm:**
  * `cleaver_blade` or `spear_tip` or `axe_blade` (Anvil) + `binding_collar` (Part Bench or Sewing Machine) + `long_shaft` or `tool_handle` (Part Bench) -> **Functional Polearm / Cleaver / Spear**
* **Ranged Weapon — Bow:**
  * `bow_limb` x2 (Part Bench) + `bowstring` (Sewing Machine) + `tool_handle` (Part Bench) -> **Functional Bow**
* **Ranged Weapon — Crossbow:**
  * `crossbow_stock` (Part Bench) + `crossbow_prod` (Part Bench) + `binding_collar` (Part Bench or Sewing Machine) -> **Functional Crossbow**
* **Throwable Weapon — Throwing Knife / Javelin:**
  * `throwing_blade` or `spear_tip` (Anvil) + `tool_handle` or `long_shaft` (Part Bench) + `(optional) binding_collar` -> **Functional Throwable Weapon**
* **Modular Armor Piece (Helmet / Chestplate / Leggings / Boots):**
  * `armor_core` (Anvil) + `armor_plate` (Anvil) + `armor_lining` (Sewing Machine) + `(optional) binding_collar` -> **Functional Modular Armor**
* **Augment Socketing:**
  * `modular_gear_item` + `augment_item` + `(optional) extraction_catalyst` -> **Upgraded Modular Gear** (enforces `max_level`, `slot_cost_per_level`, `applicable_categories`, and `incompatible_with` rules)

---

## Remaining Implementation Tasks for Next Agent
1. Slice the sprite sheets into individual `16x16` (or `32x32`) part/augment textures and scale/crop the GUI panels to standard `176x166` / `248x166` Minecraft GUI dimensions.
2. Implement custom gear data components (`Codec` + `StreamCodec`), part assembly validation/stat aggregation (including anvil, sewing machine, and part bench rules), and augment socketing logic.
3. Implement virtual enchantment hooks (`Silk Touch`, `Fortune`, `Looting`), `Blasting Charge` AOE mining (with re-entrancy guard), and ranged/thrown projectile data propagation.
4. Wire `forge` and `neoforge` subprojects (`26.1.2`, `26.2`, `26.3`), block entity/menu registrations, client screens, and station network actions.