# Configuration

Barely Tinkered has one standard config file, written the first time the game starts with the mod:

`config/barelytinkered-common.toml`

It is the loader's own config file (NeoForge or Forge), so it works with the usual config editors and reloads when the file changes.

## Enchantments on Barely Tinkered gear

```toml
[enchantments]
	# Set to false to turn off vanilla (minecraft) enchantments on Barely Tinkered gear.
	vanillaEnchantments = true
	# "block": enchantments from the listed mods are removed, every other mod is fine.
	# "allow": only enchantments from the listed mods are kept.
	modListMode = "block"
	# Mod ids for modListMode.
	modList = []
```

| Setting | What it does |
|---|---|
| `vanillaEnchantments` | `false` removes every `minecraft` enchantment from Barely Tinkered gear. |
| `modListMode` | `"block"` or `"allow"`. |
| `modList` | Mod ids, for example `["apotheosis", "renchanted"]`. |

Examples:

- Block two mods: `modListMode = "block"` and `modList = ["apotheosis", "renchanted"]`. Their enchantments are removed; every other mod is fine.
- Allow two mods: `modListMode = "allow"` and `modList = ["zenith", "enchancement"]`. Only their enchantments are kept; every other mod's are removed.
- An empty `modList` with `"block"` blocks nothing. An empty `modList` with `"allow"` allows no mod at all.
- Vanilla is only controlled by `vanillaEnchantments`, never by the list.

How it is enforced: enchantments that are not allowed are removed from Barely Tinkered gear that a player carries or wears, a few times a second, wherever they came from (enchanting table, anvil, book, or another mod). Items from other mods and vanilla items are never touched.
