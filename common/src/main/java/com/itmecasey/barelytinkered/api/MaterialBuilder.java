package com.itmecasey.barelytinkered.api;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Fluent builder for registering a custom modular material.
 */
public final class MaterialBuilder {
    private final String id;
    private int tier = 1;
    private String shadowHex = "#404040";
    private String primaryHex = "#808080";
    private String highlightHex = "#c0c0c0";
    private final List<Map<String, Object>> ingredients = new ArrayList<>();
    private boolean craftable = true;
    private boolean requiresExternalTag;
    private final Map<String, Map<String, Object>> parts = new LinkedHashMap<>();

    private MaterialBuilder(String id) {
        this.id = ApiJson.requireNonBlank(id, "material id");
    }

    public static MaterialBuilder create(String id) {
        return new MaterialBuilder(id);
    }

    public String id() {
        return id;
    }

    public MaterialBuilder tier(int tier) {
        this.tier = tier;
        return this;
    }

    public MaterialBuilder palette(String shadowHex, String primaryHex, String highlightHex) {
        this.shadowHex = ApiJson.requireNonBlank(shadowHex, "shadow color");
        this.primaryHex = ApiJson.requireNonBlank(primaryHex, "primary color");
        this.highlightHex = ApiJson.requireNonBlank(highlightHex, "highlight color");
        return this;
    }

    public MaterialBuilder ingredientItem(String itemId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("item", ApiJson.requireNonBlank(itemId, "ingredient item"));
        this.ingredients.add(m);
        return this;
    }

    public MaterialBuilder ingredientTag(String tagId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tag", ApiJson.requireNonBlank(tagId, "ingredient tag"));
        this.ingredients.add(m);
        return this;
    }

    public MaterialBuilder craftable(boolean craftable) {
        this.craftable = craftable;
        return this;
    }

    public MaterialBuilder requiresExternalTag(boolean requiresExternalTag) {
        this.requiresExternalTag = requiresExternalTag;
        return this;
    }

    public MaterialBuilder partStats(String category, Consumer<PartStatsBuilder> configurator) {
        ApiJson.requireNonBlank(category, "part category");
        PartStatsBuilder b = new PartStatsBuilder();
        configurator.accept(b);
        this.parts.put(category, b.data);
        return this;
    }

    public MaterialBuilder head(int durability, double miningSpeed, int miningLevel, double attackDamage, double attackSpeed) {
        return partStats("head", s -> s
                .durability(durability)
                .miningSpeed(miningSpeed)
                .miningLevel(miningLevel)
                .attackDamage(attackDamage)
                .attackSpeed(attackSpeed));
    }

    public MaterialBuilder handle(double durabilityMultiplier, double miningSpeedMultiplier, int upgradeSlots) {
        return partStats("handle", s -> s
                .durabilityMultiplier(durabilityMultiplier)
                .miningSpeedMultiplier(miningSpeedMultiplier)
                .upgradeSlots(upgradeSlots));
    }

    public MaterialBuilder armorCore(int durability, double armor, double toughness, double knockbackResistance) {
        return partStats("armor_core", s -> s
                .durability(durability)
                .armor(armor)
                .toughness(toughness)
                .knockbackResistance(knockbackResistance));
    }

    public String toJson() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("id", id);
        root.put("tier", tier);
        Map<String, Object> pal = new LinkedHashMap<>();
        pal.put("shadow", shadowHex);
        pal.put("primary", primaryHex);
        pal.put("highlight", highlightHex);
        root.put("color_palette", pal);
        if (!ingredients.isEmpty()) {
            root.put("ingredients", ingredients);
        }
        root.put("craftable", craftable);
        if (requiresExternalTag) {
            root.put("requires_external_tag", true);
        }
        root.put("parts", parts);
        return ApiJson.object(root);
    }

    public static final class PartStatsBuilder {
        private final Map<String, Object> data = new LinkedHashMap<>();
        private final List<Map<String, Object>> traits = new ArrayList<>();

        private PartStatsBuilder() {}

        public PartStatsBuilder durability(int v) { data.put("durability", v); return this; }
        public PartStatsBuilder durabilityMultiplier(double v) { data.put("durability_multiplier", v); return this; }
        public PartStatsBuilder durabilityFlat(int v) { data.put("durability_flat", v); return this; }
        public PartStatsBuilder miningSpeed(double v) { data.put("mining_speed", v); return this; }
        public PartStatsBuilder miningSpeedMultiplier(double v) { data.put("mining_speed_multiplier", v); return this; }
        public PartStatsBuilder miningLevel(int v) { data.put("mining_level", v); return this; }
        public PartStatsBuilder attackDamage(double v) { data.put("attack_damage", v); return this; }
        public PartStatsBuilder attackSpeed(double v) { data.put("attack_speed", v); return this; }
        public PartStatsBuilder attackSpeedMultiplier(double v) { data.put("attack_speed_multiplier", v); return this; }
        public PartStatsBuilder armor(double v) { data.put("armor", v); return this; }
        public PartStatsBuilder toughness(double v) { data.put("toughness", v); return this; }
        public PartStatsBuilder knockbackResistance(double v) { data.put("knockback_resistance", v); return this; }
        public PartStatsBuilder movementSpeed(double v) { data.put("movement_speed", v); return this; }
        public PartStatsBuilder projectileReduction(double v) { data.put("projectile_reduction", v); return this; }
        public PartStatsBuilder drawSpeed(double v) { data.put("draw_speed", v); return this; }
        public PartStatsBuilder projectileVelocity(double v) { data.put("projectile_velocity", v); return this; }
        public PartStatsBuilder upgradeSlots(int v) { data.put("upgrade_slots", v); return this; }

        public PartStatsBuilder trait(String traitId, int level) {
            Map<String, Object> t = new LinkedHashMap<>();
            t.put("id", ApiJson.requireNonBlank(traitId, "trait id"));
            t.put("level", level);
            traits.add(t);
            data.put("traits", traits);
            return this;
        }
    }
}
