package com.itmecasey.barelytinkered.core;

import java.util.List;
import java.util.Map;

/** Data-driven socket augment definition with slot costs, applicability, and level data. */
public record AugmentDef(
        String id,
        String displayItem,
        int maxLevel,
        int slotCostPerLevel,
        List<String> applicableCategories,
        List<String> incompatibleWith,
        String effectType,
        String enchantmentEquivalent,
        List<Map<String, Double>> levels,
        boolean permanent,
        boolean randomLevel,
        int bonusSlots,
        boolean flatSlotCost
) {
    public Map<String, Double> levelParams(int level) {
        if (levels == null || levels.isEmpty()) {
            return Map.of();
        }
        int idx = Math.max(0, Math.min(level - 1, levels.size() - 1));
        return levels.get(idx);
    }
}
