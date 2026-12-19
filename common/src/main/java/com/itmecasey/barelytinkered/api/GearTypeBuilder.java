package com.itmecasey.barelytinkered.api;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fluent builder for registering a custom modular weapon, tool, ranged, or armor type backed by a {@link BaseGearType}.
 */
public final class GearTypeBuilder {
    private final String id;
    private String displayName = "";
    private BaseGearType baseType = BaseGearType.SWORD;
    private final List<String> categories = new ArrayList<>();
    private int outputCount;
    private double damageBonus;
    private double attackSpeedBonus;
    private double durabilityMultiplier = 1.0;
    private double miningSpeedMultiplier = 1.0;
    private double armorBonus;
    private double toughnessBonus;
    private int aoeWidth = 1;
    private int aoeHeight = 1;
    private int aoeDepth = 1;
    private int bonusUpgradeSlots;
    private String group = "";

    private GearTypeBuilder(String id) {
        this.id = ApiJson.requireNonBlank(id, "gear type id");
    }

    public static GearTypeBuilder create(String id) {
        return new GearTypeBuilder(id);
    }

    public String id() {
        return id;
    }

    public GearTypeBuilder displayName(String displayName) {
        this.displayName = displayName == null ? "" : displayName;
        return this;
    }

    public GearTypeBuilder baseType(BaseGearType baseType) {
        if (baseType == null) {
            throw new IllegalArgumentException("baseType must not be null");
        }
        this.baseType = baseType;
        return this;
    }

    public GearTypeBuilder category(String category) {
        this.categories.add(ApiJson.requireNonBlank(category, "category"));
        return this;
    }

    public GearTypeBuilder categories(String... categories) {
        for (String c : categories) {
            category(c);
        }
        return this;
    }

    public GearTypeBuilder outputCount(int count) {
        this.outputCount = Math.max(1, count);
        return this;
    }

    public GearTypeBuilder damageBonus(double bonus) {
        this.damageBonus = bonus;
        return this;
    }

    public GearTypeBuilder attackSpeedBonus(double bonus) {
        this.attackSpeedBonus = bonus;
        return this;
    }

    public GearTypeBuilder durabilityMultiplier(double multiplier) {
        this.durabilityMultiplier = multiplier;
        return this;
    }

    public GearTypeBuilder miningSpeedMultiplier(double multiplier) {
        this.miningSpeedMultiplier = multiplier;
        return this;
    }

    public GearTypeBuilder armorBonus(double bonus) {
        this.armorBonus = bonus;
        return this;
    }

    public GearTypeBuilder toughnessBonus(double bonus) {
        this.toughnessBonus = bonus;
        return this;
    }

    public GearTypeBuilder aoe(int width, int height, int depth) {
        this.aoeWidth = Math.max(1, width);
        this.aoeHeight = Math.max(1, height);
        this.aoeDepth = Math.max(1, depth);
        return this;
    }

    public GearTypeBuilder bonusUpgradeSlots(int slots) {
        this.bonusUpgradeSlots = slots;
        return this;
    }

    public GearTypeBuilder group(String group) {
        this.group = group == null ? "" : group;
        return this;
    }

    public String toJson() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("id", id);
        root.put("base_type", baseType.id());
        if (!displayName.isEmpty()) {
            root.put("display_name", displayName);
        }
        if (!categories.isEmpty()) {
            root.put("categories", categories);
        }
        if (outputCount > 0) {
            root.put("output_count", outputCount);
        }
        if (damageBonus != 0.0) {
            root.put("damage_bonus", damageBonus);
        }
        if (attackSpeedBonus != 0.0) {
            root.put("attack_speed_bonus", attackSpeedBonus);
        }
        if (durabilityMultiplier != 1.0) {
            root.put("durability_multiplier", durabilityMultiplier);
        }
        if (miningSpeedMultiplier != 1.0) {
            root.put("mining_speed_multiplier", miningSpeedMultiplier);
        }
        if (armorBonus != 0.0) {
            root.put("armor_bonus", armorBonus);
        }
        if (toughnessBonus != 0.0) {
            root.put("toughness_bonus", toughnessBonus);
        }
        if (aoeWidth > 1 || aoeHeight > 1 || aoeDepth > 1) {
            root.put("aoe_width", aoeWidth);
            root.put("aoe_height", aoeHeight);
            root.put("aoe_depth", aoeDepth);
        }
        if (bonusUpgradeSlots != 0) {
            root.put("bonus_upgrade_slots", bonusUpgradeSlots);
        }
        if (!group.isEmpty()) {
            root.put("group", group);
        }
        return ApiJson.object(root);
    }
}
