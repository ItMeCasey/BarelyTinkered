package com.itmecasey.barelytinkered.api;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Read-only snapshot of an assembled modular gear item.
 */
public record GearSnapshot(
        String gearType,
        String baseType,
        List<PartSnapshot> parts,
        Map<String, Integer> augments,
        Map<String, Integer> traits,
        int damage,
        int maxDurability,
        boolean broken,
        int totalSlots,
        double miningSpeed,
        int miningLevel,
        double attackDamage,
        double attackSpeed,
        double armor,
        double toughness,
        int nativeAoeWidth,
        int nativeAoeHeight,
        int nativeAoeDepth
) {
    public GearSnapshot {
        parts = parts == null ? List.of() : List.copyOf(parts);
        augments = augments == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(augments));
        traits = traits == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(traits));
    }

    /** Returns the material ID of the first part matching {@code partId}, or an empty string if absent. */
    public String materialOf(String partId) {
        if (partId == null) {
            return "";
        }
        for (PartSnapshot p : parts) {
            if (partId.equals(p.partId())) {
                return p.materialId();
            }
        }
        return "";
    }

    /** Returns the socketed level of {@code augmentId}, or {@code 0} if absent. */
    public int augmentLevel(String augmentId) {
        return augmentId == null ? 0 : augments.getOrDefault(augmentId, 0);
    }
}
