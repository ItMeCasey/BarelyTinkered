# Scripting

With ModJS or KubeJS installed, scripts get a `BarelyTinkered` object. Neither mod is required.

## ModJS

The global `BarelyTinkered` is available in startup and server scripts. Register listeners and content in startup scripts: server scripts run again on a reload and would add the same listener twice.

## KubeJS

Barely Tinkered writes `kubejs/startup_scripts/barelytinkered.js` once, which sets `global.BarelyTinkered`. An existing file is never overwritten. Recipes and definitions are datapack JSON, so KubeJS can also change them the usual way. KubeJS has no Minecraft 26.2 or 26.3 build yet, so there the datapack route is the one in use; the bridge was run against KubeJS on NeoForge 1.21.1 and 26.1.2. ModJS was checked on both loaders.

## Full example (custom material, part, weapon, assembly recipe, augment, and hook)

```js
const BT = typeof BarelyTinkered !== 'undefined' ? BarelyTinkered : global.BarelyTinkered

// 1. Custom material
BT.addMaterial(JSON.stringify({
  id: 'mypack:ruby', tier: 3,
  color_palette: { shadow: '#5a0a14', primary: '#c0182c', highlight: '#ff6a78' },
  ingredients: [{ item: 'minecraft:amethyst_shard' }],
  craftable: true,
  parts: {
    head: { durability: 600, mining_speed: 7.5, mining_level: 3, attack_damage: 4.0 },
    handle: { durability_multiplier: 1.2 }
  }
}))

// 2. Custom part (reuses an existing part sprite via model_template and tints it with the material)
BT.addPart(JSON.stringify({
  id: 'mypack:scythe_blade', station: 'forging_anvil', category: 'head', material_cost: 2,
  model_template: 'axe_blade',
  stat_weights: { durability: 1.0, mining_speed: 1.0, attack_damage: 1.15, attack_speed: 1.0, armor: 1.0, toughness: 1.0 }
}))

// 3. Custom weapon/tool/armor type (backed by an existing GearType item shell)
BT.addGearType(JSON.stringify({
  id: 'mypack:scythe', display_name: 'Scythe', base_type: 'axe', group: 'Weapons',
  categories: ['barelytinkered:melee_weapons', 'mypack:scythe'],
  damage_bonus: 4.0, aoe_width: 3, bonus_upgrade_slots: 1
}))

// 4. Custom Assembly Table recipe (shows up in the table list, ghosts, and BEI/JEI/REI)
BT.addAssembly(JSON.stringify({
  id: 'mypack:scythe', gear_type: 'mypack:scythe', label: 'Scythe', group: 'Weapons',
  required_slots: [['mypack:scythe_blade'], ['barelytinkered:long_shaft', 'barelytinkered:tool_handle']],
  optional_parts: ['barelytinkered:binding_collar']
}))

// 5. Custom augment (sockets using any item as display_item, supports stat bonus keys)
BT.addAugment(JSON.stringify({
  id: 'mypack:frost_edge', display_item: 'minecraft:blue_ice', max_level: 2, slot_cost_per_level: 1,
  applicable_categories: ['mypack:scythe', 'barelytinkered:melee_weapons'], incompatible_with: [],
  effect: { type: 'mypack:frost', levels: [{ attack_damage_bonus: 2.5 }, { attack_damage_bonus: 5.0 }] }
}))

// 6. Custom gameplay behavior on traits and augments
BT.onAugment('mypack:frost_edge', 'attack', ctx => {
  ctx.applyEffect('target', 'minecraft:slowness', 60 * ctx.level, 1)
  ctx.addDamage(1.5 * ctx.level)
})

// 7. Station/lifecycle events
BT.on('gearAssembled', e => {
  const g = BT.gear(e.stack)
  console.log(e.playerName + ' built a ' + g.gearType + ' (base ' + g.baseType + ') with ' + g.parts.length + ' parts')
})
```

## Events

Listeners receive an event with these fields; the ones that do not apply are empty.

| Event | When | Fields |
|---|---|---|
| `partCrafted` | a part is taken from a station (alloys taken from the Smeltry report `smeltry`) | `player`, `playerName`, `stack`, `station`, `partId`, `materialId` |
| `gearAssembled` | the Assembly Table builds gear | `player`, `playerName`, `stack`, `gearType` |
| `augmentSocketed` | an augment is socketed | `player`, `playerName`, `stack`, `augmentId`, `gearType` |
| `augmentExtracted` | an augment is extracted | `player`, `playerName`, `stack`, `augmentId`, `gearType` |
| `gearRepaired` | gear is repaired | `player`, `playerName`, `stack`, `gearType` |
| `gearDisassembled` | gear is taken apart | `player`, `playerName`, `stack`, `gearType` |
| `partSwapped` | a part is swapped | `player`, `playerName`, `stack`, `gearType` |
| `gearBroken` | gear reaches zero durability | `player`, `playerName`, `stack`, `gearType` |

## Trait & Augment Gameplay Hooks

| Call | Hooks |
|---|---|
| `onTrait(traitId, hook, fn)` | `attack`, `mine`, `kill`, `tick`, `hurt` |
| `onAugment(augmentId, hook, fn)` | `attack`, `mine`, `kill`, `tick`, `hurt` |

The `ctx` object provides fields (`id`, `hook`, `level`, `player`, `attacker`, `target`, `world`, `pos`, `blockId`, `slot`, `stack`, `gear`, `damage`, `isProjectile`) and safe helper actions:
- `addDamage(amount)`
- `igniteTarget(seconds)`
- `healAttacker(amount)` / `healPlayer(amount)`
- `feedPlayer(nutrition, saturation)`
- `applyEffect(who, effectId, durationTicks, amplifier)` (`who`: `'target'`, `'attacker'`, or `'player'`)
- `addXp(amount)`
- `dropItem(itemId, count)` / `giveItem(itemId, count)`

`tick` fires every 20 ticks across worn armor slots and `mainhand`. `hurt` fires when a player wearing modular armor takes damage. Failing listeners are logged and skipped without crashing the game.

## Reads & Stack Builders

| Call | Returns |
|---|---|
| `gear(stack)` | snapshot with `gearType`, `baseType`, `parts` (`partId`, `materialId`), `augments`, `damage`, `maxDurability`, `broken`, `totalSlots`, `miningSpeed`, `miningLevel`, `attackDamage`, `attackSpeed`, `armor`, `toughness`, `traits`, or `null` |
| `partId(stack)`, `partMaterial(stack)` | the part and material of a part item, or `""` |
| `materials()`, `parts()`, `augments()`, `alloys()`, `gearTypes()`, `assemblies()` | all ids |
| `hasMaterial(id)`, `hasPart(id)`, `hasAugment(id)`, `hasGearType(id)`, `hasAssembly(id)`, `materialTier(id)` | lookups |
| `makePart(partId, materialId)` | hydrated part `ItemStack` |
| `makeAugment(augmentId)` | display/catalyst `ItemStack` |
| `makeGear(gearType, parts [, augments])` | hydrated gear `ItemStack` (`parts`: list of `{part_id, material_id}` or part `ItemStack`s; `augments`: map of `augmentId -> level`) |
| `makeGearFromJson(json)` | hydrated gear `ItemStack` from JSON `{gear_type, parts, augments}` |

## Changing content

| Call | Does |
|---|---|
| `addMaterial(json)` | adds or replaces a material |
| `addPart(json)` | adds or replaces a part (supports optional `model_template` to reuse an existing part sprite) |
| `addAugment(json)` | adds or replaces an augment (supports any item as `display_item` and generic level stat keys: `attack_damage_bonus`, `attack_speed_bonus`, `mining_speed_bonus`, `armor_bonus`, `toughness_bonus`, `movement_speed_bonus`, `durability_flat`, `durability_multiplier`, `mining_speed_multiplier`, `base_stat_multiplier`, `unbreakable`) |
| `addAlloy(json)` | adds or replaces a Smeltry alloy recipe |
| `addGearType(json)` | adds or replaces a custom weapon/tool/armor type (`base_type`, `display_name`, `categories`, `output_count`, `damage_bonus`, `attack_speed_bonus`, `durability_multiplier`, `mining_speed_multiplier`, `armor_bonus`, `toughness_bonus`, `aoe_width`, `aoe_height`, `aoe_depth`, `bonus_upgrade_slots`, `group`) |
| `addAssembly(json)` | adds or replaces an Assembly Table recipe (`gear_type`, `label`, `group`, `required_slots`, `optional_parts`, `output_count`); custom recipes take priority over bundled ones |
| `remove(kind, id)` | removes a `material`, `part`, `augment`, `alloy`, `gear_type`, or `assembly` |

Changes apply at once, reset recipe viewer caches, and survive every `/reload`. Clients receive all 6 definition groups on join and reload.
