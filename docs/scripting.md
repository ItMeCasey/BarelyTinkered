# Scripting

With ModJS or KubeJS installed, scripts get a `BarelyTinkered` object. Neither mod is required.

## ModJS

The global `BarelyTinkered` is available in startup and server scripts. Register listeners in startup scripts: server scripts run again on a reload and would add the same listener twice.

## KubeJS

Barely Tinkered writes `kubejs/startup_scripts/barelytinkered.js` once, which sets `global.BarelyTinkered`. An existing file is never overwritten. Recipes and definitions are datapack JSON, so KubeJS can also change them the usual way. KubeJS has no Minecraft 26.2 or 26.3 build yet, so there the datapack route is the one in use; the bridge was run against KubeJS on NeoForge 1.21.1 and 26.1.2. ModJS was checked on both loaders.

## Example

```js
const BT = typeof BarelyTinkered !== 'undefined' ? BarelyTinkered : global.BarelyTinkered

BT.on('gearAssembled', e => {
  const g = BT.gear(e.stack)
  console.log(e.playerName + ' built a ' + g.gearType + ' with ' + g.parts.length + ' parts')
})

BT.on('gearBroken', e => console.log(e.playerName + ' broke a ' + e.gearType))

// add a material from the same JSON a datapack uses
BT.addMaterial(JSON.stringify({
  id: 'mypack:ruby', tier: 3,
  color_palette: { shadow: '#5a0a14', primary: '#c0182c', highlight: '#ff6a78' },
  ingredients: [{ item: 'minecraft:amethyst_shard' }],
  craftable: true,
  parts: {}
}))
BT.remove('material', 'barelytinkered:flint')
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

`gearType` is the gear type's name in lowercase: `pickaxe`, `axe`, `shovel`, `hammer`, `trinity_tool`, `sword`, `scimitar`, `cleaver`, `spear`, `warhammer`, `bow`, `crossbow`, `throwing_knife`, `javelin`, `arrow`, `bolt`, `helmet`, `chestplate`, `leggings` or `boots`.

The Smeltry works by itself, so its event fires when an alloy is taken from its output slot: `partCrafted` with `station` set to `smeltry`, the alloy as `stack`, and an empty `partId` and `materialId`. Permanent augments (Hollow Lattice) can never be extracted, so they never fire `augmentExtracted`.

## Reads

| Call | Returns |
|---|---|
| `gear(stack)` | a snapshot with `gearType`, `parts` (each with `partId` and `materialId`), `augments`, `damage`, `maxDurability`, `broken`, `totalSlots`, `miningSpeed`, `miningLevel`, `attackDamage`, `attackSpeed`, `armor`, `toughness`, `traits`, or null for other items |
| `partId(stack)`, `partMaterial(stack)` | the part and material of a part item, or an empty string |
| `materials()`, `parts()`, `augments()`, `alloys()` | all ids |
| `hasMaterial(id)`, `hasPart(id)`, `hasAugment(id)`, `materialTier(id)` | lookups |

`augments` maps an augment id to its level. For Hollow Lattice the level is the penalty it rolled (1 to 4), and for Haste Core and Eternal Core it is how many were socketed. `totalSlots` already includes slots an augment adds.

## Changing content

| Call | Does |
|---|---|
| `addMaterial(json)`, `addPart(json)`, `addAugment(json)`, `addAlloy(json)` | adds or replaces a definition from datapack-format JSON text. Returns an empty string, or why it was rejected |
| `remove(kind, id)` | removes a `material`, `part`, `augment` or `alloy`, whether it came from a datapack or a script |

Changes apply at once and again after every reload. Clients receive them with the next data sync.
