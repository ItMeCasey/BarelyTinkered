package com.itmecasey.barelytinkered.api;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Fluent builder for registering a custom modular part definition.
 */
public final class PartBuilder {
    private final String id;
    private Station station = Station.PART_BENCH;
    private String category = "head";
    private String armorSlot = "";
    private int materialCost = 1;
    private int renderLayer = 1;
    private int baseUpgradeSlots;
    private String modelTemplate = "";
    private Map<String, Object> statWeights;
    private Map<String, Object> innateProperties;

    private PartBuilder(String id) {
        this.id = ApiJson.requireNonBlank(id, "part id");
    }

    public static PartBuilder create(String id) {
        return new PartBuilder(id);
    }

    public String id() {
        return id;
    }

    public PartBuilder station(Station station) {
        if (station == null) {
            throw new IllegalArgumentException("station must not be null");
        }
        this.station = station;
        return this;
    }

    public PartBuilder category(String category) {
        this.category = ApiJson.requireNonBlank(category, "category");
        return this;
    }

    public PartBuilder armorSlot(String armorSlot) {
        this.armorSlot = armorSlot == null ? "" : armorSlot;
        return this;
    }

    public PartBuilder materialCost(int cost) {
        this.materialCost = Math.max(1, cost);
        return this;
    }

    public PartBuilder renderLayer(int layer) {
        this.renderLayer = layer;
        return this;
    }

    public PartBuilder baseUpgradeSlots(int slots) {
        this.baseUpgradeSlots = slots;
        return this;
    }

    /** Name of an existing part sprite to reuse for rendering (e.g. {@code "axe_blade"}, {@code "sword_blade"}, {@code "helmet_core"}). */
    public PartBuilder modelTemplate(String templatePartId) {
        this.modelTemplate = templatePartId == null ? "" : templatePartId;
        return this;
    }

    public PartBuilder statWeights(double durability, double miningSpeed, double attackDamage, double attackSpeed, double armor, double toughness) {
        Map<String, Object> w = new LinkedHashMap<>();
        w.put("durability", durability);
        w.put("mining_speed", miningSpeed);
        w.put("attack_damage", attackDamage);
        w.put("attack_speed", attackSpeed);
        w.put("armor", armor);
        w.put("toughness", toughness);
        this.statWeights = w;
        return this;
    }

    public PartBuilder nativeAoe(int width, int height, int depth) {
        if (this.innateProperties == null) {
            this.innateProperties = new LinkedHashMap<>();
        }
        this.innateProperties.put("native_aoe_width", Math.max(1, width));
        this.innateProperties.put("native_aoe_height", Math.max(1, height));
        this.innateProperties.put("native_aoe_depth", Math.max(1, depth));
        return this;
    }

    public PartBuilder batchSize(int batchSize) {
        if (this.innateProperties == null) {
            this.innateProperties = new LinkedHashMap<>();
        }
        this.innateProperties.put("batch_size", Math.max(1, batchSize));
        return this;
    }

    public String toJson() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("id", id);
        root.put("station", station.id());
        root.put("category", category);
        if (!armorSlot.isEmpty()) {
            root.put("armor_slot", armorSlot);
        }
        root.put("material_cost", materialCost);
        root.put("render_layer", renderLayer);
        if (baseUpgradeSlots != 0) {
            root.put("base_upgrade_slots", baseUpgradeSlots);
        }
        if (!modelTemplate.isEmpty()) {
            root.put("model_template", modelTemplate);
        }
        if (statWeights != null) {
            root.put("stat_weights", statWeights);
        }
        if (innateProperties != null) {
            root.put("innate_properties", innateProperties);
        }
        return ApiJson.object(root);
    }
}
