package com.itmecasey.barelytinkered.core;

import com.itmecasey.barelytinkered.core.GearInstanceData.ComputedGearStats;
import com.itmecasey.barelytinkered.core.GearInstanceData.PartInstance;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Pure-logic services for all 4 stations and all 5 Assembly Table modes. */
public final class StationServices {
    private StationServices() {}

    public record PartCraftResult(PartInstance part, int materialConsumed, int hammerDamage, boolean consumesFlux) {}

    public record AssemblyResult(GearInstanceData gear, int outputCount) {}

    public record ExtractionResult(GearInstanceData gear, String extractedAugmentId) {}

    public record RepairResult(GearInstanceData gear, int materialConsumed) {}

    public record AlloyInputSlot(String itemId, Set<String> tags, int count) {}

    public static Optional<PartCraftResult> tryCraftPart(
            StationType station,
            String partId,
            String materialId,
            int availableCount,
            boolean hasHammer,
            boolean hasSecondaryCatalyst,
            TinkerDataRegistry registry
    ) {
        PartDef part = registry.getPart(partId).orElse(null);
        MaterialDef mat = registry.getMaterial(materialId).orElse(null);
        if (part == null || mat == null || !mat.craftable() || part.station() != station) {
            return Optional.empty();
        }
        if (!GearStatCalculator.supportsPart(mat, part) || availableCount < part.materialCost()) {
            return Optional.empty();
        }
        if (station == StationType.FORGING_ANVIL && !hasHammer) {
            return Optional.empty();
        }
        if (station == StationType.SEWING_MACHINE && !hasSecondaryCatalyst) {
            return Optional.empty();
        }
        int hammerDmg = station == StationType.FORGING_ANVIL ? Math.max(1, part.materialCost()) : 0;
        boolean fluxUsed = station == StationType.FORGING_ANVIL && hasSecondaryCatalyst;
        return Optional.of(new PartCraftResult(new PartInstance(part.id(), mat.id()), part.materialCost(), hammerDmg, fluxUsed));
    }

    /** The alloy the Smeltry makes from these inputs, if any. {@code hasFuel} is whether a fuel item sits in its fuel slot. */
    public static Optional<AlloyRecipeDef> findMatchingAlloy(
            List<AlloyInputSlot> slots,
            boolean hasFuel,
            TinkerDataRegistry registry
    ) {
        for (AlloyRecipeDef recipe : registry.allAlloys()) {
            if (recipe.requiresFlux() && !hasFuel) {
                continue;
            }
            if (matchesAlloyInputs(recipe, slots)) {
                return Optional.of(recipe);
            }
        }
        return Optional.empty();
    }

    private static boolean matchesAlloyInputs(AlloyRecipeDef recipe, List<AlloyInputSlot> slots) {
        List<AlloyInputSlot> remaining = new ArrayList<>();
        for (AlloyInputSlot s : slots) {
            if (s != null && s.count() > 0 && !s.itemId().isEmpty()) {
                remaining.add(s);
            }
        }
        if (remaining.size() < recipe.inputs().size()) {
            return false;
        }
        boolean[] used = new boolean[remaining.size()];
        for (AlloyRecipeDef.IngredientSpec req : recipe.inputs()) {
            boolean found = false;
            for (int i = 0; i < remaining.size(); i++) {
                if (used[i]) continue;
                AlloyInputSlot slot = remaining.get(i);
                if (slot.count() >= req.count() && req.matches(slot.itemId(), slot.tags())) {
                    used[i] = true;
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }
        return true;
    }

    public static Optional<AssemblyResult> tryAssemble(List<PartInstance> parts, TinkerDataRegistry registry) {
        if (parts == null || parts.size() < 2 || parts.size() > 5) {
            return Optional.empty();
        }
        // Validate every part has valid material definition
        for (PartInstance p : parts) {
            PartDef def = registry.getPart(p.partId()).orElse(null);
            MaterialDef mat = registry.getMaterial(p.materialId()).orElse(null);
            if (def == null || mat == null || !GearStatCalculator.supportsPart(mat, def)) {
                return Optional.empty();
            }
        }
        // Match data-driven assembly recipes first: custom (non-barelytinkered) recipes take priority over bundled ones.
        var allAssemblies = registry.allAssemblies();
        if (!allAssemblies.isEmpty()) {
            AssemblyRecipeDef matchedRecipe = findMatchingAssembly(parts, allAssemblies);
            if (matchedRecipe != null) {
                GearTypeDef custom = registry.getGearType(matchedRecipe.gearType()).orElse(null);
                GearType base = custom != null ? custom.baseType() : GearType.fromItemId(matchedRecipe.gearType());
                String customId = custom != null ? custom.id() : "";
                int outCount = matchedRecipe.outputCount() > 0
                        ? matchedRecipe.outputCount()
                        : (custom != null ? custom.outputCount() : base.outputCount());
                ComputedGearStats stats = GearStatCalculator.compute(base, custom, parts, Map.of(), registry);
                GearInstanceData gear = new GearInstanceData(base, parts, Map.of(), 0, 0, false, stats, customId);
                return Optional.of(new AssemblyResult(gear, outCount));
            }
            return Optional.empty();
        }
        GearType matched = detectGearType(parts);
        if (matched == null) {
            return Optional.empty();
        }
        ComputedGearStats stats = GearStatCalculator.compute(matched, parts, Map.of(), registry);
        GearInstanceData gear = new GearInstanceData(matched, parts, Map.of(), 0, 0, false, stats);
        return Optional.of(new AssemblyResult(gear, matched.outputCount()));
    }

    private static AssemblyRecipeDef findMatchingAssembly(List<PartInstance> parts, java.util.Collection<AssemblyRecipeDef> recipes) {
        for (AssemblyRecipeDef recipe : recipes) {
            if (!recipe.id().startsWith("barelytinkered:") && recipe.matches(parts)) {
                return recipe;
            }
        }
        for (AssemblyRecipeDef recipe : recipes) {
            if (recipe.id().startsWith("barelytinkered:") && recipe.matches(parts)) {
                return recipe;
            }
        }
        return null;
    }

    public static GearType detectGearType(List<PartInstance> parts) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (PartInstance p : parts) {
            counts.merge(p.partId(), 1, Integer::sum);
        }
        int total = parts.size();
        boolean hasHandle = counts.containsKey("barelytinkered:tool_handle");
        boolean hasLongShaft = counts.containsKey("barelytinkered:long_shaft");
        boolean hasBinding = counts.containsKey("barelytinkered:binding_collar");
        boolean hasCrossguard = counts.containsKey("barelytinkered:sword_crossguard");

        // Armor pieces: armor_core + armor_plate + armor_lining + optional binding_collar
        if (counts.containsKey("barelytinkered:armor_plate") && counts.containsKey("barelytinkered:armor_lining")) {
            int expected = hasBinding ? 4 : 3;
            if (total == expected) {
                if (counts.containsKey("barelytinkered:helmet_core")) return GearType.HELMET;
                if (counts.containsKey("barelytinkered:chest_core")) return GearType.CHESTPLATE;
                if (counts.containsKey("barelytinkered:leggings_core")) return GearType.LEGGINGS;
                if (counts.containsKey("barelytinkered:boots_core")) return GearType.BOOTS;
            }
            return null;
        }

        // Batch Arrows & Bolts: tip + shaft + armor_lining (fletching)
        if (total == 3 && counts.containsKey("barelytinkered:armor_lining")) {
            if (counts.containsKey("barelytinkered:arrow_tip") && counts.containsKey("barelytinkered:arrow_shaft")) {
                return GearType.ARROW;
            }
            if (counts.containsKey("barelytinkered:bolt_tip") && counts.containsKey("barelytinkered:bolt_shaft")) {
                return GearType.BOLT;
            }
        }

        // Bow: 2x bow_limb + bowstring + tool_handle + optional binding_collar
        if ((total == 4 || (total == 5 && hasBinding))
                && counts.getOrDefault("barelytinkered:bow_limb", 0) == 2
                && counts.containsKey("barelytinkered:bowstring")
                && hasHandle) {
            return GearType.BOW;
        }

        // Crossbow: crossbow_stock + crossbow_prod + bowstring + optional binding_collar
        if ((total == 3 || (total == 4 && hasBinding))
                && counts.containsKey("barelytinkered:crossbow_stock")
                && counts.containsKey("barelytinkered:crossbow_prod")
                && counts.containsKey("barelytinkered:bowstring")) {
            return GearType.CROSSBOW;
        }

        // Sword / Scimitar: blade + sword_crossguard + tool_handle + optional binding_collar
        if (hasCrossguard && hasHandle && (total == 3 || (total == 4 && hasBinding))) {
            if (counts.containsKey("barelytinkered:sword_blade")) return GearType.SWORD;
            if (counts.containsKey("barelytinkered:scimitar_blade")) return GearType.SCIMITAR;
        }

        // Trinity Tool: pickaxe head + axe blade + shovel head + tool handle + optional binding_collar
        if ((total == 4 || (total == 5 && hasBinding)) && hasHandle
                && counts.containsKey("barelytinkered:pickaxe_head")
                && counts.containsKey("barelytinkered:axe_blade")
                && counts.containsKey("barelytinkered:shovel_head")) {
            return GearType.TRINITY_TOOL;
        }

        // Standard tools, polearms, warhammers, throwables: head/blade + handle/long_shaft + optional binding_collar
        int expectedBasic = hasBinding ? 3 : 2;
        if (total != expectedBasic) {
            return null;
        }
        if (hasHandle || hasLongShaft) {
            if (counts.containsKey("barelytinkered:pickaxe_head")) return GearType.PICKAXE;
            if (counts.containsKey("barelytinkered:axe_blade")) return GearType.AXE;
            if (counts.containsKey("barelytinkered:shovel_head")) return GearType.SHOVEL;
            if (counts.containsKey("barelytinkered:heavy_plate")) return GearType.HAMMER;
            if (counts.containsKey("barelytinkered:cleaver_blade")) return GearType.CLEAVER;
            if (counts.containsKey("barelytinkered:spear_tip")) return hasLongShaft ? GearType.SPEAR : GearType.JAVELIN;
            if (counts.containsKey("barelytinkered:javelin_head")) return GearType.JAVELIN;
            if (counts.containsKey("barelytinkered:warhammer_head") || counts.containsKey("barelytinkered:warhammer_heavy_head")) {
                return GearType.WARHAMMER;
            }
            if (counts.containsKey("barelytinkered:throwing_blade") || counts.containsKey("barelytinkered:throwing_knife_head")) {
                return GearType.THROWING_KNIFE;
            }
        }
        return null;
    }

    public static Optional<GearInstanceData> trySocketAugment(
            GearInstanceData gear,
            String augmentId,
            TinkerDataRegistry registry
    ) {
        return trySocketAugment(gear, augmentId, registry, java.util.concurrent.ThreadLocalRandom.current());
    }

    /** Sockets one augment level. A random-level augment rolls its level (1 to its max level) from {@code random}. */
    public static Optional<GearInstanceData> trySocketAugment(
            GearInstanceData gear,
            String augmentId,
            TinkerDataRegistry registry,
            java.util.Random random
    ) {
        if (gear == null || gear.gearType().isAmmo()) {
            return Optional.empty();
        }
        AugmentDef aug = registry.getAugment(augmentId).orElse(null);
        if (aug == null || !gear.matchesAnyCategory(aug.applicableCategories(), registry)) {
            return Optional.empty();
        }
        for (String existing : gear.augments().keySet()) {
            if (aug.incompatibleWith().contains(existing)) {
                return Optional.empty();
            }
            AugmentDef exDef = registry.getAugment(existing).orElse(null);
            if (exDef != null && exDef.incompatibleWith().contains(aug.id())) {
                return Optional.empty();
            }
        }
        int currentLevel = gear.augments().getOrDefault(aug.id(), 0);
        if (currentLevel >= aug.maxLevel() || (aug.randomLevel() && currentLevel > 0)) {
            return Optional.empty();
        }
        boolean slotAlreadyPaid = aug.flatSlotCost() && currentLevel > 0;
        if (!slotAlreadyPaid && gear.remainingUpgradeSlots(registry) < aug.slotCostPerLevel()) {
            return Optional.empty();
        }
        Map<String, Integer> updated = new LinkedHashMap<>(gear.augments());
        updated.put(aug.id(), aug.randomLevel() ? 1 + random.nextInt(Math.max(1, aug.maxLevel())) : currentLevel + 1);
        GearTypeDef custom = registry.getGearType(gear.customGearId()).orElse(null);
        ComputedGearStats recomputed = GearStatCalculator.compute(gear.gearType(), custom, gear.parts(), updated, registry);
        return Optional.of(new GearInstanceData(
                gear.gearType(), gear.parts(), updated, gear.bonusSlots(),
                Math.min(gear.damage(), recomputed.maxDurability()), gear.broken(), recomputed, gear.customGearId()
        ));
    }

    public static Optional<ExtractionResult> tryExtractAugment(
            GearInstanceData gear,
            boolean hasExtractionCatalyst,
            TinkerDataRegistry registry
    ) {
        if (gear == null || !hasExtractionCatalyst || gear.augments().isEmpty()) {
            return Optional.empty();
        }
        String lastKey = null;
        for (String k : gear.augments().keySet()) {
            // A permanent augment can never be taken out.
            if (registry.getAugment(k).map(AugmentDef::permanent).orElse(false)) {
                continue;
            }
            lastKey = k;
        }
        if (lastKey == null) {
            return Optional.empty();
        }
        Map<String, Integer> updated = new LinkedHashMap<>(gear.augments());
        int level = updated.get(lastKey);
        if (level <= 1) {
            updated.remove(lastKey);
        } else {
            updated.put(lastKey, level - 1);
        }
        GearTypeDef custom = registry.getGearType(gear.customGearId()).orElse(null);
        ComputedGearStats recomputed = GearStatCalculator.compute(gear.gearType(), custom, gear.parts(), updated, registry);
        GearInstanceData nextGear = new GearInstanceData(
                gear.gearType(), gear.parts(), updated, gear.bonusSlots(),
                Math.min(gear.damage(), recomputed.maxDurability()), gear.broken(), recomputed, gear.customGearId()
        );
        return Optional.of(new ExtractionResult(nextGear, lastKey));
    }

    public static Optional<RepairResult> tryRepair(
            GearInstanceData gear,
            String repairMaterialId,
            int availableUnits,
            TinkerDataRegistry registry
    ) {
        if (gear == null || gear.damage() <= 0 || availableUnits <= 0 || gear.parts().isEmpty()) {
            return Optional.empty();
        }
        String primaryMat = primaryMaterialId(gear);
        if (!primaryMat.equals(repairMaterialId)) {
            return Optional.empty();
        }
        int perUnit = Math.max(25, gear.stats().maxDurability() / 4);
        int unitsNeeded = (int) Math.ceil((double) gear.damage() / perUnit);
        int used = Math.min(availableUnits, Math.max(1, unitsNeeded));
        GearInstanceData repaired = gear.repairedBy(used * perUnit);
        return Optional.of(new RepairResult(repaired, used));
    }

    public static String primaryMaterialId(GearInstanceData gear) {
        for (PartInstance p : gear.parts()) {
            if (!p.partId().equals("barelytinkered:tool_handle")
                    && !p.partId().equals("barelytinkered:long_shaft")
                    && !p.partId().equals("barelytinkered:binding_collar")
                    && !p.partId().equals("barelytinkered:armor_lining")) {
                return p.materialId();
            }
        }
        return gear.parts().get(0).materialId();
    }

    public static Optional<List<PartInstance>> tryDisassemble(GearInstanceData gear) {
        if (gear == null || gear.gearType().isAmmo() || gear.broken()) {
            return Optional.empty();
        }
        return Optional.of(gear.parts());
    }

    public static Optional<GearInstanceData> trySwapPart(
            GearInstanceData gear,
            PartInstance replacement,
            TinkerDataRegistry registry
    ) {
        if (gear == null || gear.gearType().isAmmo() || replacement == null) {
            return Optional.empty();
        }
        PartDef repDef = registry.getPart(replacement.partId()).orElse(null);
        MaterialDef repMat = registry.getMaterial(replacement.materialId()).orElse(null);
        if (repDef == null || repMat == null || !GearStatCalculator.supportsPart(repMat, repDef)) {
            return Optional.empty();
        }
        int replaceIdx = -1;
        for (int i = 0; i < gear.parts().size(); i++) {
            PartInstance cur = gear.parts().get(i);
            if (cur.partId().equals(replacement.partId()) && !cur.materialId().equals(replacement.materialId())) {
                replaceIdx = i;
                break;
            }
        }
        if (replaceIdx < 0) {
            return Optional.empty();
        }
        List<PartInstance> nextParts = new ArrayList<>(gear.parts());
        nextParts.set(replaceIdx, replacement);
        GearTypeDef custom = registry.getGearType(gear.customGearId()).orElse(null);
        ComputedGearStats recomputed = GearStatCalculator.compute(gear.gearType(), custom, nextParts, gear.augments(), registry);
        int clampedDamage = Math.min(gear.damage(), recomputed.maxDurability());
        boolean stillBroken = clampedDamage >= recomputed.maxDurability();
        return Optional.of(new GearInstanceData(
                gear.gearType(), nextParts, gear.augments(), gear.bonusSlots(),
                clampedDamage, stillBroken, recomputed, gear.customGearId()
        ));
    }
}
