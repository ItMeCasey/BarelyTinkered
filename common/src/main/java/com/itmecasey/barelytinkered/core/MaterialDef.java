package com.itmecasey.barelytinkered.core;

import com.itmecasey.barelytinkered.client.render.MaterialPalette;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Data-driven material definition with palette, crafting ingredients, and per-category stats. */
public record MaterialDef(
        String id,
        int tier,
        MaterialPalette palette,
        List<String> ingredientItems,
        List<String> ingredientTags,
        boolean craftable,
        boolean requiresExternalTag,
        Map<String, CategoryStats> parts
) {
    public Optional<CategoryStats> statsForCategory(String category) {
        return Optional.ofNullable(parts.get(category));
    }

    public boolean supportsCategory(String category) {
        return parts.containsKey(category);
    }

    /** Per-part-category material contribution. */
    public record CategoryStats(
            int durability,
            double durabilityMultiplier,
            int durabilityFlat,
            double miningSpeed,
            double miningSpeedMultiplier,
            int miningLevel,
            double attackDamage,
            double attackSpeed,
            double attackSpeedMultiplier,
            double armor,
            double toughness,
            double knockbackResistance,
            double movementSpeed,
            double projectileReduction,
            double drawSpeed,
            double projectileVelocity,
            int upgradeSlots,
            List<TraitInstance> traits
    ) {}
}
