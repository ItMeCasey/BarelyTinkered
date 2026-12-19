package com.itmecasey.barelytinkered.core;

import com.itmecasey.barelytinkered.core.GearInstanceData.ComputedGearStats;
import com.itmecasey.barelytinkered.core.GearInstanceData.PartInstance;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Aggregates part definitions, material stats, material traits, and augment modifiers. */
public final class GearStatCalculator {
    private GearStatCalculator() {}

    public static ComputedGearStats compute(
            GearType gearType,
            List<PartInstance> parts,
            Map<String, Integer> augments,
            TinkerDataRegistry registry
    ) {
        return compute(gearType, null, parts, augments, registry);
    }

    public static ComputedGearStats compute(
            GearType gearType,
            GearTypeDef customType,
            List<PartInstance> parts,
            Map<String, Integer> augments,
            TinkerDataRegistry registry
    ) {
        double baseDurability = 0;
        double durMult = 1.0;
        int durFlat = 0;

        double miningSpeed = 0;
        double speedMult = 1.0;
        int miningLevel = 0;

        double attackDamage = 0;
        double attackSpeed = -2.4;
        double attackSpeedMult = 1.0;

        double armor = 0;
        double toughness = 0;
        double knockbackRes = 0;
        double moveSpeed = 0;
        double projReduction = 0;

        double drawSpeed = 1.0;
        double projVelocity = 1.0;

        int aoeW = 1;
        int aoeH = 1;
        int aoeD = 1;
        int upgradeSlots = 3;

        Map<String, Integer> traits = new LinkedHashMap<>();

        for (PartInstance inst : parts) {
            PartDef part = registry.getPart(inst.partId()).orElse(null);
            MaterialDef mat = registry.getMaterial(inst.materialId()).orElse(null);
            if (part == null || mat == null) {
                continue;
            }
            if (part.baseUpgradeSlots() > 0) {
                upgradeSlots = Math.max(upgradeSlots, part.baseUpgradeSlots());
            }
            aoeW = Math.max(aoeW, part.innateProperties().nativeAoeWidth());
            aoeH = Math.max(aoeH, part.innateProperties().nativeAoeHeight());
            aoeD = Math.max(aoeD, part.innateProperties().nativeAoeDepth());

            MaterialDef.CategoryStats cs = resolveCategoryStats(mat, part.category());
            if (cs == null) {
                continue;
            }
            PartDef.StatWeights w = part.statWeights();

            if (cs.durability() > 0) {
                baseDurability += cs.durability() * w.durability();
            }
            if (cs.durabilityMultiplier() > 0) {
                durMult *= cs.durabilityMultiplier();
            }
            durFlat += cs.durabilityFlat();

            if (cs.miningSpeed() > 0) {
                miningSpeed += cs.miningSpeed() * w.miningSpeed();
            }
            if (cs.miningSpeedMultiplier() > 0) {
                speedMult *= cs.miningSpeedMultiplier();
            }
            miningLevel = Math.max(miningLevel, cs.miningLevel());

            if (cs.attackDamage() > 0) {
                attackDamage += cs.attackDamage() * w.attackDamage();
            }
            if (cs.attackSpeed() != 0) {
                attackSpeed += cs.attackSpeed() * w.attackSpeed();
            }
            if (cs.attackSpeedMultiplier() > 0) {
                attackSpeedMult *= cs.attackSpeedMultiplier();
            }

            armor += cs.armor() * w.armor();
            toughness += cs.toughness() * w.toughness();
            knockbackRes += cs.knockbackResistance();
            moveSpeed += cs.movementSpeed();
            projReduction += cs.projectileReduction();
            if (cs.drawSpeed() > 0) {
                drawSpeed *= cs.drawSpeed();
            }
            if (cs.projectileVelocity() > 0) {
                projVelocity *= cs.projectileVelocity();
            }
            upgradeSlots += cs.upgradeSlots();

            for (TraitInstance tr : cs.traits()) {
                traits.merge(tr.id(), tr.level(), Integer::sum);
            }
        }

        // A Trinity Tool has three heads. Its base stats are the average of them, and covering three jobs costs it 15% durability and speed.
        double versatility = 1.0;
        if (gearType == GearType.TRINITY_TOOL) {
            baseDurability /= 3.0;
            miningSpeed /= 3.0;
            attackDamage /= 3.0;
            attackSpeed /= 3.0;
            versatility = 0.85;
        }

        // Trait stat bonuses (e.g. sturdy/reinforced durability, tempered damage/speed, bulwark armor)
        int sturdy = traits.getOrDefault("barelytinkered:sturdy", 0);
        int reinforced = traits.getOrDefault("barelytinkered:reinforced", 0);
        int tempered = traits.getOrDefault("barelytinkered:tempered", 0);
        int bulwark = traits.getOrDefault("barelytinkered:bulwark", 0);
        int padded = traits.getOrDefault("barelytinkered:padded", 0);
        int lightweight = traits.getOrDefault("barelytinkered:lightweight", 0);
        int sharp = traits.getOrDefault("barelytinkered:sharp", 0);

        durMult += 0.10 * sturdy;
        durFlat += 40 * reinforced;
        attackDamage += 0.5 * tempered + 0.75 * sharp;
        miningSpeed += 0.5 * tempered + 0.6 * lightweight;
        armor += 0.5 * bulwark;
        projReduction += 0.04 * padded;
        moveSpeed += 0.015 * lightweight;

        // Apply gear-type baseline tuning
        switch (gearType) {
            case SWORD, SCIMITAR -> attackDamage += 2.0;
            case CLEAVER, WARHAMMER -> {
                attackDamage += 3.5;
                attackSpeed -= 0.35;
            }
            case SPEAR, JAVELIN -> {
                attackDamage += 2.5;
                attackSpeed -= 0.15;
            }
            case BOW, CROSSBOW -> projVelocity = Math.max(0.8, projVelocity);
            case ARROW, BOLT -> baseDurability = Math.max(1, baseDurability);
            default -> {}
        }

        // Apply custom GearTypeDef bonuses when assembling a script/datapack-defined gear type
        if (customType != null) {
            attackDamage += customType.damageBonus();
            attackSpeed += customType.attackSpeedBonus();
            durMult *= customType.durabilityMultiplier();
            speedMult *= customType.miningSpeedMultiplier();
            armor += customType.armorBonus();
            toughness += customType.toughnessBonus();
            aoeW = Math.max(aoeW, customType.aoeWidth());
            aoeH = Math.max(aoeH, customType.aoeHeight());
            aoeD = Math.max(aoeD, customType.aoeDepth());
            upgradeSlots += customType.bonusUpgradeSlots();
        }

        // Augment stat adjustments (e.g., Blasting Charge mining speed penalty, Serrated Edge damage, and generic data-driven bonuses)
        double basePenalty = 1.0;
        double augmentDurability = 1.0;
        if (augments != null) {
            for (Map.Entry<String, Integer> entry : augments.entrySet()) {
                AugmentDef aug = registry.getAugment(entry.getKey()).orElse(null);
                if (aug == null) {
                    continue;
                }
                upgradeSlots += aug.bonusSlots();
                Map<String, Double> params = aug.levelParams(entry.getValue());
                if (params.containsKey("durability_multiplier")) {
                    augmentDurability *= params.get("durability_multiplier");
                }
                if (params.containsKey("durability_flat")) {
                    durFlat += (int) Math.round(params.get("durability_flat"));
                }
                if (params.containsKey("base_stat_multiplier")) {
                    basePenalty *= params.get("base_stat_multiplier");
                }
                if (params.containsKey("mining_speed_multiplier")) {
                    speedMult *= params.get("mining_speed_multiplier");
                }
                if (params.containsKey("mining_speed_bonus")) {
                    miningSpeed += params.get("mining_speed_bonus");
                }
                if (params.containsKey("attack_damage_bonus")) {
                    attackDamage += params.get("attack_damage_bonus");
                }
                if (params.containsKey("attack_speed_bonus")) {
                    attackSpeed += params.get("attack_speed_bonus");
                }
                if (params.containsKey("armor_bonus")) {
                    armor += params.get("armor_bonus");
                }
                if (params.containsKey("toughness_bonus")) {
                    toughness += params.get("toughness_bonus");
                }
                if (params.containsKey("movement_speed_bonus")) {
                    moveSpeed += params.get("movement_speed_bonus");
                }
                if ("barelytinkered:serrated_edge".equals(aug.id())) {
                    attackDamage += 1.25 * entry.getValue();
                }
            }
        }

        int finalDurability = Math.max(1, (int) Math.round((Math.max(40, baseDurability) * durMult + durFlat) * basePenalty * versatility * augmentDurability));
        double finalMiningSpeed = Math.max(1.0, miningSpeed * speedMult * basePenalty * versatility);
        attackDamage *= basePenalty;
        armor *= basePenalty;
        toughness *= basePenalty;
        double finalAttackSpeed = Math.max(-3.6, Math.min(-0.4, attackSpeed * attackSpeedMult));

        return new ComputedGearStats(
                finalDurability,
                round2(finalMiningSpeed),
                miningLevel,
                round2(Math.max(1.0, attackDamage)),
                round2(finalAttackSpeed),
                round2(Math.max(0.0, armor)),
                round2(Math.max(0.0, toughness)),
                round2(Math.max(0.0, Math.min(1.0, knockbackRes))),
                round2(moveSpeed),
                round2(Math.max(0.0, Math.min(0.8, projReduction))),
                round2(Math.max(0.4, drawSpeed)),
                round2(Math.max(0.5, projVelocity)),
                aoeW,
                aoeH,
                aoeD,
                Math.max(1, upgradeSlots),
                Map.copyOf(traits)
        );
    }

    public static boolean supportsPart(MaterialDef mat, PartDef part) {
        return resolveCategoryStats(mat, part.category()) != null;
    }

    /** What the material contributes to a part of this category (the same lookup the stat calculation uses), or null. */
    public static MaterialDef.CategoryStats resolveCategoryStats(MaterialDef mat, String partCategory) {
        MaterialDef.CategoryStats direct = mat.parts().get(partCategory);
        if (direct != null) {
            return direct;
        }
        return switch (partCategory) {
            case "blade_or_head", "projectile_tip" -> mat.parts().get("head");
            case "shaft", "guard", "bow_limb", "crossbow_stock", "crossbow_prod" -> mat.parts().get("handle");
            case "bowstring" -> mat.parts().get("binding");
            case "armor_core" -> mat.parts().get("armor_plate");
            case "fletching" -> mat.parts().get("armor_lining");
            default -> null;
        };
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
