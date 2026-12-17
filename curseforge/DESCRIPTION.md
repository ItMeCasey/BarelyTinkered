![Barely Tinkered](https://raw.githubusercontent.com/ItMeCasey/BarelyTinkered/main/branding/banners/banner.png)

[![Discord](https://img.shields.io/badge/Discord-Join-5865F2?logo=discord&logoColor=white)](https://discord.gg/MjJqA9mheX) [![Wiki](https://img.shields.io/badge/Wiki-Read-2ea44f)](https://itmecasey.com/wiki/barelytinkered/)

**Build tools, weapons, ranged weapons, ammo and armor from parts made of different materials, then socket augments for extra abilities.**

Barely Tinkered turns every piece of gear into something you assemble yourself. Forge a head, carve a handle, sew a binding, then put the parts together at the Assembly Table. The material of each part sets how the finished piece performs and what color it is, so a steel head on a wooden handle with a leather binding is a different tool from a bronze head on a damascus handle. Finished gear takes socketed augments that add abilities: vein mining, fortune, lifesteal, night vision, and for the very patient, creative flight.

Docs and recipes: [itmecasey.com/wiki/barelytinkered](https://itmecasey.com/wiki/barelytinkered/)

![Features](https://raw.githubusercontent.com/ItMeCasey/BarelyTinkered/main/branding/banners/h_features.png)

- **Five crafting stations:** Forging Anvil, Smeltry, Sewing Machine, Part Bench and Assembly Table, each with its own job.
- **28 materials in five tiers:** from wood, flint and leather to steel, bronze, damascus steel and nethersteel, with alloys you smelt yourself.
- **16 kinds of tool, weapon and ammo, plus four armor pieces:** pickaxe, axe, shovel, hammer, Trinity Tool (an axe, pickaxe and shovel in one that strips logs and makes paths), warhammer, sword, scimitar, cleaver, spear, javelin, throwing knife, bow, crossbow, arrows and bolts.
- **Parts are shared:** the same handle counts the same wherever it is used, but every tool draws its own picture of it.
- **Every part is tinted by its material,** so you can read what a piece is made of at a glance, in the hotbar, in your hand and on your body.
- **22 augments** you socket into finished gear, from area mining to armor effects and flight.
- **Worn armor** that is dyed by its core material and takes armor trims.
- **Datapack driven:** materials, parts, augments and alloy recipes are JSON, and a multiplayer server sends its definitions to every client.
- **Scripting:** ModJS and KubeJS get events, reads and calls to add or remove content.

![Gallery](https://raw.githubusercontent.com/ItMeCasey/BarelyTinkered/main/branding/banners/features.png)

![Stations](https://raw.githubusercontent.com/ItMeCasey/BarelyTinkered/main/branding/banners/h_stations.png)

Parts are made at three stations, alloys at a fourth, and everything is put together at the fifth.

- **Forging Anvil:** heads, blades, tips and armor cores from metal and other hard materials (pickaxe head, axe blade, sword blade, warhammer head, javelin head, arrow tip, helmet core and more).
- **Smeltry:** melts two kinds of ingot into an alloy by itself, a few seconds for each batch, burning a piece of fuel (coal, blaze powder or redstone).
- **Sewing Machine:** bindings, bowstrings and armor linings from leather, string, wool and phantom membrane.
- **Part Bench:** handles, long shafts, crossguards, bow limbs and the crossbow stock and prod.
- **Assembly Table:** combines the parts into finished gear, shows the stats before you take it, sockets and extracts augments, repairs, takes gear apart and swaps one part for another.

![Gear](https://raw.githubusercontent.com/ItMeCasey/BarelyTinkered/main/branding/banners/h_gear.png)

Each gear type is a short list of parts. A pickaxe is a head and a handle, with an optional binding. A sword adds a crossguard. Bows and crossbows use limbs, a string and a stock, and armor uses a core, a plate and a lining. What the finished piece can do comes from the parts you chose:

- **Durability, mining speed and mining level** come from the head, with the handle and binding adjusting them.
- **Attack damage and attack speed** come from the head or blade.
- **Draw speed and projectile velocity** come from bowstrings and limbs.
- **Armor and toughness** come from the armor core and plate.
- **Traits** such as Sturdy, Sharp, Tempered, Reinforced, Flexible and Insulated come from materials and show on the tooltip.
- **Upgrade slots** decide how many augments a piece can hold.

Hold Shift on any piece to see what each part contributes.

![Materials](https://raw.githubusercontent.com/ItMeCasey/BarelyTinkered/main/branding/banners/h_materials.png)

![Materials](https://raw.githubusercontent.com/ItMeCasey/BarelyTinkered/main/branding/banners/materials.png)

- **Tier 1:** flint, leather, paper, string, wood and wool.
- **Tier 2:** aluminum, brass, bronze, copper, gold, iron, lead, nickel, tin and zinc.
- **Tier 3:** constantan, electrum, invar, phantom membrane, silver and steel.
- **Tier 4:** cobalt, damascus steel, diamond and osmium.
- **Tier 5:** netherite and nethersteel.

Each material only works for the parts it makes sense for: wool and leather make bindings and armor linings, metals make heads, blades and cores, and wood makes handles. Tin, silver, lead, nickel, zinc, aluminum, invar, constantan, cobalt and osmium use the ingots of other mods, so they only appear in your world when a mod adds those ingots.

![Alloys](https://raw.githubusercontent.com/ItMeCasey/BarelyTinkered/main/branding/banners/h_alloys.png)

Six alloys are made at the Smeltry, from ingots you already have:

- **Steel:** 2 iron and 2 coal make 2 steel.
- **Bronze:** 3 copper and 1 iron make 4 bronze.
- **Brass:** 2 copper and 1 gold make 3 brass.
- **Electrum:** 1 gold and 1 copper make 2 electrum.
- **Damascus steel:** 2 steel and 1 iron make 2 damascus steel.
- **Nethersteel:** 2 steel and 1 netherite scrap make 2 nethersteel.

![Augments](https://raw.githubusercontent.com/ItMeCasey/BarelyTinkered/main/branding/banners/h_augments.png)

![Augments](https://raw.githubusercontent.com/ItMeCasey/BarelyTinkered/main/branding/banners/augments.png)

Augments are crafted items you socket at the Assembly Table. Each one lists the gear it fits, how many levels it has and how many slots a level costs. Some cannot share a piece: Blasting Charge and Vein Resonator exclude each other, and Silken Mesh excludes Prospector Lens and Thermal Core.

**Tools**
- **Blasting Charge** (3 levels): each level widens the mined area by one block on every side. A pickaxe or shovel mines 3 by 3, 5 by 5, then 7 by 7; a hammer mines 5 by 5, 7 by 7, then 9 by 9.
- **Vein Resonator** (3 levels): breaks a connected vein, up to 12, 24 and 40 blocks.
- **Haste Core** (3 levels): mining speed +25%, +50% and +100%. It takes one slot however many levels it has, and it stacks with Blasting Charge.
- **Prospector Lens** (3 levels): fortune.
- **Silken Mesh:** silk touch.
- **Thermal Core** (2 levels): smelts what you mine.
- **Magnet Coil** (2 levels): pulls drops to you.
- **Telescopic Shaft** (2 levels): more reach.

**Any gear**
- **Eternal Core** (5 levels, one slot): durability +25% per level up to +100% at level 4, and at level 5 the gear cannot lose durability. Very expensive to craft.
- **Hollow Lattice** (one slot, permanent): gives two slots for the one it takes, but lowers the gear's base stats by a random 8%, 16%, 24% or 32%. It cannot be removed.

**Weapons**
- **Serrated Edge** (3 levels): bleeding and armor piercing.
- **Siphoning Fang** (2 levels): lifesteal.
- **Soul Snare** (3 levels): more experience from kills.
- **Kinetic Capacitor** (2 levels): extra damage while you are moving.

**Armor**
- **Night Optics:** night vision (helmet).
- **Aquatic Lung:** water breathing (helmet).
- **Ember Ward:** fire resistance (chestplate, leggings).
- **Nourishing Weave** (3 levels): restores food and saturation over time.
- **Hunger Ward** (3 levels): slows hunger.
- **Swift Stride** (2 levels): speed (leggings).
- **Spring Heel** (2 levels): jump boost (boots).
- **Flight Core:** creative flight (chestplate). It takes three slots and a very hard recipe.

![Armor](https://raw.githubusercontent.com/ItMeCasey/BarelyTinkered/main/branding/banners/h_armor.png)

Helmets, chestplates, leggings and boots are built from a core, a plate and a lining. They render on the player in the colors of their materials, and they take armor trims like vanilla armor. Armor augments work while the piece is worn.

![Modders](https://raw.githubusercontent.com/ItMeCasey/BarelyTinkered/main/branding/banners/h_modders.png)

Everything the mod adds is data you can change.

**Datapacks.** Materials, parts, augments and alloy recipes are JSON files in a datapack, under `data/<namespace>/barely_tinkered/materials`, `parts`, `augments` and `alloy_recipes`. A new file adds one, a file with the same id replaces one, and a multiplayer server sends its definitions to every client, so a modded server needs no resource pack to match. A material looks like this:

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

**ModJS.** With ModJS installed, startup and server scripts get a `BarelyTinkered` global. Register listeners in startup scripts.

- **Events:** `partCrafted`, `gearAssembled`, `augmentSocketed`, `augmentExtracted`, `gearRepaired`, `gearDisassembled`, `partSwapped` and `gearBroken`, each with the player, the stack and the ids involved.
- **Reads:** `gear(stack)` returns a snapshot of a piece (type, parts and materials, augments, durability, stats and traits). `materials()`, `parts()`, `augments()` and `alloys()` list ids, and `hasMaterial`, `materialTier` and friends look them up.
- **Changes:** `addMaterial`, `addPart`, `addAugment` and `addAlloy` take the same JSON a datapack uses, and `remove(kind, id)` removes any definition. Changes apply at once and again after every reload.

```js
BarelyTinkered.on('gearAssembled', e => {
  const g = BarelyTinkered.gear(e.stack)
  console.log(e.playerName + ' built a ' + g.gearType + ' from ' + g.parts.length + ' parts')
})
BarelyTinkered.on('gearBroken', e => console.log(e.playerName + ' broke a ' + e.gearType))
```

**KubeJS.** With KubeJS installed, the mod writes `kubejs/startup_scripts/barelytinkered.js` once, which sets `global.BarelyTinkered` to the same object. It never overwrites an existing file. Recipes and definitions are datapack JSON, so KubeJS can also change them the usual way.

Neither ModJS nor KubeJS is required.

![FAQ](https://raw.githubusercontent.com/ItMeCasey/BarelyTinkered/main/branding/banners/h_faq.png)

**Is there an in-game guide?** Yes. Tinker's Guide is a book you craft from a book and an iron ingot. It has chapters for Materials, Parts, Augments and Stations, with an icon beside each entry, and it lists what is loaded, including anything a datapack or script adds.

**Does it need to be on the server?** Yes, on the server and on every client.

**Does it need another mod?** No. Recipe viewers, ModJS and KubeJS are optional.

**Can I use a modded material?** Yes. Add a material JSON in a datapack, or call `addMaterial` from a script.

**Why can't I put an augment on this piece?** Each augment lists the gear categories it fits and how many slots it needs, and a few exclude each other.

**Why is my gear a different color than my friend's?** Color comes from the materials of its parts. The same parts always look the same.

**How do I take an augment back out?** At the Assembly Table, with a Resonance Extraction Catalyst.

**Can I change the numbers?** Yes. Every stat lives in the material and part JSON, so a datapack or script can change them.

**Can I turn off enchantments on the gear?** Yes. The config file has a switch for vanilla enchantments and a block list or allow list of mod ids, so you can decide which mods may enchant Barely Tinkered gear.

**Fabric?** Not at this time.

**Can I use it in my modpack?** Yes. It is MIT licensed.

Made by ItMeCasey Studios. Source and issues on [GitHub](https://github.com/ItMeCasey/BarelyTinkered).
