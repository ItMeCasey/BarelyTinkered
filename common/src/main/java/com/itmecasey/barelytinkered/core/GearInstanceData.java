package com.itmecasey.barelytinkered.core;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Immutable representation of an assembled modular gear item or batch ammo stack. */
public record GearInstanceData(
        GearType gearType,
        List<PartInstance> parts,
        Map<String, Integer> augments,
        int bonusSlots,
        int damage,
        boolean broken,
        ComputedGearStats stats
) {
    public record PartInstance(String partId, String materialId) {}

    public record ComputedGearStats(
            int maxDurability,
            double miningSpeed,
            int miningLevel,
            double attackDamage,
            double attackSpeed,
            double armor,
            double toughness,
            double knockbackResistance,
            double movementSpeed,
            double projectileReduction,
            double drawSpeed,
            double projectileVelocity,
            int nativeAoeWidth,
            int nativeAoeHeight,
            int nativeAoeDepth,
            int baseUpgradeSlots,
            Map<String, Integer> traits
    ) {}

    public GearInstanceData {
        parts = List.copyOf(parts);
        augments = Collections.unmodifiableMap(new LinkedHashMap<>(augments));
    }

    public int totalUpgradeSlots() {
        return Math.max(0, stats.baseUpgradeSlots() + bonusSlots);
    }

    public int usedUpgradeSlots(TinkerDataRegistry registry) {
        int used = 0;
        for (Map.Entry<String, Integer> entry : augments.entrySet()) {
            AugmentDef def = registry.getAugment(entry.getKey()).orElse(null);
            int costPerLevel = def == null ? 1 : def.slotCostPerLevel();
            // A random-level or flat-cost augment costs its slots once, however high its level goes.
            used += def != null && (def.randomLevel() || def.flatSlotCost()) ? costPerLevel : costPerLevel * entry.getValue();
        }
        return used;
    }

    /** True when an augment at its current level makes the gear unbreakable (the Eternal Core at level 5). */
    public boolean unbreakable(TinkerDataRegistry registry) {
        for (Map.Entry<String, Integer> entry : augments.entrySet()) {
            var def = registry.getAugment(entry.getKey()).orElse(null);
            if (def != null && def.levelParams(entry.getValue()).getOrDefault("unbreakable", 0.0) > 0.0) {
                return true;
            }
        }
        return false;
    }

    public int remainingUpgradeSlots(TinkerDataRegistry registry) {
        return Math.max(0, totalUpgradeSlots() - usedUpgradeSlots(registry));
    }

    public GearInstanceData withDamage(int newDamage) {
        int max = Math.max(1, stats.maxDurability());
        if (newDamage >= max) {
            return new GearInstanceData(gearType, parts, augments, bonusSlots, max, true, stats);
        }
        return new GearInstanceData(gearType, parts, augments, bonusSlots, Math.max(0, newDamage), false, stats);
    }

    public GearInstanceData repairedBy(int amount) {
        int updated = Math.max(0, damage - Math.max(0, amount));
        return new GearInstanceData(gearType, parts, augments, bonusSlots, updated, false, stats);
    }
}
