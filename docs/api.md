# Java Modder API

Barely Tinkered ships a self-contained public API jar (`com.itmecasey:barelytinkered-api`) containing only `com.itmecasey.barelytinkered.api.*` — no internal classes, no Gson dependency, and load-order safe registration.

Addon mods can use it to add **materials**, **parts**, **weapons**, **tools**, **ranged weapons**, **armor**, **Assembly Table recipes**, **Smeltry alloy recipes**, **socketable augments**, **gameplay hooks** (`attack`, `mine`, `kill`, `tick`, `hurt`), and **lifecycle events**.

---

## Gradle setup

Replace `<mc>`, `<loader>`, and `<version>` with the target build (for example `26.2-neoforge-2026.12.8`):

```groovy
repositories {
    maven {
        url = 'https://itmecasey.com/maven'
        // credentials if your repo requires authentication
    }
}

dependencies {
    compileOnly 'com.itmecasey:barelytinkered-api:<mc>-<loader>-<version>'
}
```

You can also build the API jar locally from any loader module:

```bash
./gradlew apiJar
# output: build/libs/barelytinkered-<loader>-mc<mc>-<version>-api.jar
```

---

## Option 1 — Auto-discovered plugin (`ServiceLoader`, recommended)

Implement `BarelyTinkeredPlugin` and list its class name in:

`src/main/resources/META-INF/services/com.itmecasey.barelytinkered.api.BarelyTinkeredPlugin`

```java
package com.example.myaddon;

import com.itmecasey.barelytinkered.api.*;

public final class MyTinkerPlugin implements BarelyTinkeredPlugin {
    @Override
    public String id() {
        return "myaddon";
    }

    @Override
    public void register(BarelyTinkeredRegistry bt) {
        // 1. Custom material (works across all parts & gear)
        bt.registerMaterial(MaterialBuilder.create("myaddon:mythril")
                .tier(4)
                .palette("#1a3b5c", "#3a84b8", "#9be2ff")
                .ingredientTag("c:ingots/mythril")
                .head(950, 10.5, 4, 5.0, 0.2)
                .handle(1.25, 1.1, 1)
                .armorCore(520, 6.0, 3.0, 0.15)
                .partStats("head", s -> s
                        .durability(950)
                        .miningSpeed(10.5)
                        .miningLevel(4)
                        .attackDamage(5.0)
                        .attackSpeed(0.2)
                        .trait("myaddon:arcane_edge", 1)));

        // 2. Custom part (reuses an existing sprite via modelTemplate)
        bt.registerPart(PartBuilder.create("myaddon:halberd_head")
                .station(Station.FORGING_ANVIL)
                .category("head")
                .materialCost(3)
                .modelTemplate("spear_tip")
                .statWeights(1.2, 0.8, 1.35, 0.85, 1.0, 1.0));

        // 3. Custom weapon
        bt.registerGearType(GearTypeBuilder.create("myaddon:halberd")
                .displayName("Halberd")
                .baseType(BaseGearType.SPEAR)
                .categories("barelytinkered:melee_weapons", "myaddon:halberd")
                .damageBonus(4.5)
                .attackSpeedBonus(-0.2)
                .bonusUpgradeSlots(1)
                .group("Weapons"));

        bt.registerAssembly(AssemblyBuilder.create("myaddon:halberd", "myaddon:halberd")
                .label("Halberd")
                .group("Weapons")
                .require("myaddon:halberd_head")
                .requireAny("barelytinkered:long_shaft", "barelytinkered:tool_handle")
                .optional("barelytinkered:binding_collar"));

        // 4. Custom armor
        bt.registerGearType(GearTypeBuilder.create("myaddon:paladin_helm")
                .displayName("Paladin Helm")
                .baseType(BaseGearType.HELMET)
                .categories("barelytinkered:armor", "myaddon:paladin_armor")
                .armorBonus(2.0)
                .toughnessBonus(1.5)
                .durabilityMultiplier(1.3)
                .group("Armor"));

        bt.registerAssembly(AssemblyBuilder.create("myaddon:paladin_helm", "myaddon:paladin_helm")
                .label("Paladin Helm")
                .group("Armor")
                .require("barelytinkered:helmet_core")
                .require("barelytinkered:armor_plate")
                .require("barelytinkered:armor_lining")
                .optional("barelytinkered:binding_collar"));

        // 5. Custom socketable augment (uses any item as catalyst)
        bt.registerAugment(AugmentBuilder.create("myaddon:frost_edge")
                .displayItem("minecraft:blue_ice")
                .maxLevel(2)
                .slotCostPerLevel(1)
                .applicableCategories("barelytinkered:melee_weapons", "myaddon:halberd")
                .addLevel(l -> l.attackDamageBonus(2.5))
                .addLevel(l -> l.attackDamageBonus(5.0)));

        // 6. Custom Smeltry alloy recipe
        bt.registerAlloy(AlloyBuilder.create("myaddon:mythril_steel")
                .resultItem("myaddon:mythril_ingot", 2)
                .resultMaterial("myaddon:mythril")
                .inputTag("c:ingots/steel", 1)
                .inputItem("minecraft:lapis_lazuli", 2)
                .requiresFlux(true)
                .duration(240));

        // 7. Gameplay hooks for traits and augments
        bt.onAugment("myaddon:frost_edge", HookType.ATTACK, ctx -> {
            ctx.applyEffect("target", "minecraft:slowness", 60 * ctx.level, 1);
            ctx.addDamage(1.5 * ctx.level);
        });

        bt.onTrait("myaddon:arcane_edge", HookType.KILL, ctx -> ctx.addXp(5 * ctx.level));

        // 8. Lifecycle events
        bt.onEvent(TinkerEventType.GEAR_ASSEMBLED, e -> {
            // e.playerName(), e.gearType(), e.stack()
        });
    }
}
```

---

## Option 2 — Imperative registration (load-order safe)

Call `BarelyTinkeredApi.*` directly from your mod constructor or setup event. If Barely Tinkered has not initialized yet, calls are buffered and flushed automatically once it loads:

```java
BarelyTinkeredApi.registerMaterial(MaterialBuilder.create("myaddon:mythril")
        .tier(4)
        .palette("#1a3b5c", "#3a84b8", "#9be2ff")
        .ingredientItem("myaddon:mythril_ingot")
        .head(950, 10.5, 4, 5.0, 0.2));
```

---

## Working with `ItemStack` (`TinkerStackApi`)

```java
if (TinkerStackApi.isAvailable()) {
    ItemStack head = TinkerStackApi.createPart("myaddon:halberd_head", "myaddon:mythril");
    ItemStack aug = TinkerStackApi.createAugment("myaddon:frost_edge");
    ItemStack halberd = TinkerStackApi.createGear(
            "myaddon:halberd",
            List.of(
                    new PartSnapshot("myaddon:halberd_head", "myaddon:mythril"),
                    new PartSnapshot("barelytinkered:long_shaft", "barelytinkered:wood")
            ),
            Map.of("myaddon:frost_edge", 1)
    );

    TinkerStackApi.readGear(halberd).ifPresent(gear -> {
        String id = gear.gearType();       // "myaddon:halberd"
        double dmg = gear.attackDamage();
        int width = gear.nativeAoeWidth();
    });
}
```

You can also create fully hydrated gear from JSON via `TinkerStackApi.createGearFromJson(json)`.

---

## Hook types & `HookContext` actions

| `HookType` | Fires when |
|---|---|
| `ATTACK` | Melee or projectile hit with modular gear |
| `MINE` | Block broken with modular harvest tool |
| `KILL` | Entity killed with modular gear |
| `TICK` | Every 20 ticks across worn armor slots and `mainhand` |
| `HURT` | Player wearing modular armor takes damage |

Available actions on `HookContext`:
`addDamage(double)`, `igniteTarget(int seconds)`, `healAttacker(double)`, `healPlayer(double)`, `feedPlayer(int nutrition, double saturation)`, `applyEffect(String who, String effectId, int durationTicks, int amplifier)` (`"target"`, `"attacker"`, or `"player"`), `addXp(int)`, `dropItem(String itemId, int count)`, `giveItem(String itemId, int count)`.

---

## Pure datapack alternative

No Java code is required for data-only addons. Place JSON files under:
- `data/<namespace>/barely_tinkered/materials/*.json`
- `data/<namespace>/barely_tinkered/parts/*.json`
- `data/<namespace>/barely_tinkered/gear_types/*.json`
- `data/<namespace>/barely_tinkered/assemblies/*.json`
- `data/<namespace>/barely_tinkered/augments/*.json`
- `data/<namespace>/barely_tinkered/alloy_recipes/*.json`

All 6 groups sync automatically to multiplayer clients and appear in the Assembly Table and BEI/JEI/REI.
