package com.itmecasey.barelytinkered.api;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Fluent builder for registering a custom socketable augment.
 */
public final class AugmentBuilder {
    private final String id;
    private String displayItem = "minecraft:diamond";
    private int maxLevel = 1;
    private int slotCostPerLevel = 1;
    private boolean flatSlotCost;
    private boolean permanent;
    private boolean randomLevel;
    private int bonusSlots;
    private final List<String> applicableCategories = new ArrayList<>();
    private final List<String> incompatibleWith = new ArrayList<>();
    private String effectType = "barelytinkered:custom";
    private String enchantmentEquivalent = "";
    private final List<Map<String, Double>> levels = new ArrayList<>();

    private AugmentBuilder(String id) {
        this.id = ApiJson.requireNonBlank(id, "augment id");
    }

    public static AugmentBuilder create(String id) {
        return new AugmentBuilder(id);
    }

    public String id() {
        return id;
    }

    public AugmentBuilder displayItem(String itemId) {
        this.displayItem = ApiJson.requireNonBlank(itemId, "display item");
        return this;
    }

    public AugmentBuilder maxLevel(int maxLevel) {
        this.maxLevel = Math.max(1, maxLevel);
        return this;
    }

    public AugmentBuilder slotCostPerLevel(int cost) {
        this.slotCostPerLevel = Math.max(0, cost);
        return this;
    }

    public AugmentBuilder flatSlotCost(boolean flatSlotCost) {
        this.flatSlotCost = flatSlotCost;
        return this;
    }

    public AugmentBuilder permanent(boolean permanent) {
        this.permanent = permanent;
        return this;
    }

    public AugmentBuilder randomLevel(boolean randomLevel) {
        this.randomLevel = randomLevel;
        return this;
    }

    public AugmentBuilder bonusSlots(int bonusSlots) {
        this.bonusSlots = bonusSlots;
        return this;
    }

    public AugmentBuilder applicableCategory(String category) {
        this.applicableCategories.add(ApiJson.requireNonBlank(category, "applicable category"));
        return this;
    }

    public AugmentBuilder applicableCategories(String... categories) {
        for (String c : categories) {
            applicableCategory(c);
        }
        return this;
    }

    public AugmentBuilder incompatibleWith(String... augmentIds) {
        for (String a : augmentIds) {
            this.incompatibleWith.add(ApiJson.requireNonBlank(a, "incompatible augment id"));
        }
        return this;
    }

    public AugmentBuilder effectType(String effectType) {
        this.effectType = ApiJson.requireNonBlank(effectType, "effect type");
        return this;
    }

    public AugmentBuilder enchantmentEquivalent(String enchantmentId) {
        this.enchantmentEquivalent = enchantmentId == null ? "" : enchantmentId;
        return this;
    }

    public AugmentBuilder addLevel(Map<String, Double> params) {
        this.levels.add(new LinkedHashMap<>(params));
        return this;
    }

    public AugmentBuilder addLevel(Consumer<LevelBuilder> configurator) {
        LevelBuilder b = new LevelBuilder();
        configurator.accept(b);
        this.levels.add(b.params);
        return this;
    }

    public String toJson() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("id", id);
        root.put("display_item", displayItem);
        root.put("max_level", maxLevel);
        root.put("slot_cost_per_level", slotCostPerLevel);
        if (flatSlotCost) {
            root.put("flat_slot_cost", true);
        }
        if (permanent) {
            root.put("permanent", true);
        }
        if (randomLevel) {
            root.put("random_level", true);
        }
        if (bonusSlots != 0) {
            root.put("bonus_slots", bonusSlots);
        }
        root.put("applicable_categories", applicableCategories);
        root.put("incompatible_with", incompatibleWith);
        Map<String, Object> effect = new LinkedHashMap<>();
        effect.put("type", effectType);
        if (!enchantmentEquivalent.isEmpty()) {
            effect.put("enchantment_equivalent", enchantmentEquivalent);
        }
        if (!levels.isEmpty()) {
            effect.put("levels", levels);
        }
        root.put("effect", effect);
        return ApiJson.object(root);
    }

    public static final class LevelBuilder {
        private final Map<String, Double> params = new LinkedHashMap<>();

        private LevelBuilder() {}

        public LevelBuilder attackDamageBonus(double v) { params.put("attack_damage_bonus", v); return this; }
        public LevelBuilder attackSpeedBonus(double v) { params.put("attack_speed_bonus", v); return this; }
        public LevelBuilder miningSpeedBonus(double v) { params.put("mining_speed_bonus", v); return this; }
        public LevelBuilder miningSpeedMultiplier(double v) { params.put("mining_speed_multiplier", v); return this; }
        public LevelBuilder armorBonus(double v) { params.put("armor_bonus", v); return this; }
        public LevelBuilder toughnessBonus(double v) { params.put("toughness_bonus", v); return this; }
        public LevelBuilder movementSpeedBonus(double v) { params.put("movement_speed_bonus", v); return this; }
        public LevelBuilder durabilityFlat(double v) { params.put("durability_flat", v); return this; }
        public LevelBuilder durabilityMultiplier(double v) { params.put("durability_multiplier", v); return this; }
        public LevelBuilder baseStatMultiplier(double v) { params.put("base_stat_multiplier", v); return this; }
        public LevelBuilder unbreakable() { params.put("unbreakable", 1.0); return this; }
        public LevelBuilder param(String key, double value) { params.put(ApiJson.requireNonBlank(key, "param key"), value); return this; }
    }
}
