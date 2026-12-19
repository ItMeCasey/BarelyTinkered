package com.itmecasey.barelytinkered.core;

import java.util.List;
import java.util.Set;

/** Data-driven custom weapon, tool, ranged, or armor type backed by an existing {@link GearType} item shell. */
public record GearTypeDef(
        String id,
        String displayName,
        GearType baseType,
        Set<String> categories,
        int outputCount,
        double damageBonus,
        double attackSpeedBonus,
        double durabilityMultiplier,
        double miningSpeedMultiplier,
        double armorBonus,
        double toughnessBonus,
        int aoeWidth,
        int aoeHeight,
        int aoeDepth,
        int bonusUpgradeSlots,
        String group
) {
    public GearTypeDef {
        categories = categories == null ? Set.of() : Set.copyOf(categories);
        displayName = displayName == null ? "" : displayName;
        outputCount = outputCount <= 0 ? (baseType == null ? 1 : baseType.outputCount()) : outputCount;
        durabilityMultiplier = durabilityMultiplier <= 0.0 ? 1.0 : durabilityMultiplier;
        miningSpeedMultiplier = miningSpeedMultiplier <= 0.0 ? 1.0 : miningSpeedMultiplier;
        aoeWidth = Math.max(1, aoeWidth);
        aoeHeight = Math.max(1, aoeHeight);
        aoeDepth = Math.max(1, aoeDepth);
        group = (group == null || group.isBlank()) ? defaultGroup(baseType) : group;
    }

    public boolean matchesAnyCategory(List<String> requiredCategories) {
        if (requiredCategories == null || requiredCategories.isEmpty()) {
            return false;
        }
        for (String req : requiredCategories) {
            if (categories.contains(req)) {
                return true;
            }
        }
        return false;
    }

    public static String defaultGroup(GearType base) {
        if (base == null) {
            return "Weapons";
        }
        if (base.isArmor()) {
            return "Armor";
        }
        if (base.isAmmo() || base == GearType.BOW || base == GearType.CROSSBOW) {
            return "Ranged";
        }
        if (base.isHarvestTool()) {
            return "Tools";
        }
        return "Weapons";
    }
}
