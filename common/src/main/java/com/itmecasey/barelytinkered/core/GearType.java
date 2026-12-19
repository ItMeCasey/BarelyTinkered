package com.itmecasey.barelytinkered.core;

import java.util.List;
import java.util.Set;

/** All modular tools, melee/ranged/thrown weapons, batch ammo, and armor pieces. */
public enum GearType {
    PICKAXE("pickaxe", Set.of("barelytinkered:harvest_tools", "barelytinkered:pickaxe"), 1),
    AXE("axe", Set.of("barelytinkered:harvest_tools", "barelytinkered:axe", "barelytinkered:melee_weapons"), 1),
    SHOVEL("shovel", Set.of("barelytinkered:harvest_tools", "barelytinkered:shovel"), 1),
    HAMMER("hammer", Set.of("barelytinkered:harvest_tools", "barelytinkered:pickaxe", "barelytinkered:hammer"), 1),
    /** Pickaxe, axe and shovel in one: three heads on one handle. */
    TRINITY_TOOL("trinity_tool", Set.of("barelytinkered:harvest_tools", "barelytinkered:pickaxe", "barelytinkered:axe", "barelytinkered:shovel", "barelytinkered:melee_weapons"), 1),

    SWORD("sword", Set.of("barelytinkered:melee_weapons", "barelytinkered:sword"), 1),
    SCIMITAR("scimitar", Set.of("barelytinkered:melee_weapons", "barelytinkered:sword"), 1),
    CLEAVER("cleaver", Set.of("barelytinkered:melee_weapons", "barelytinkered:cleaver"), 1),
    SPEAR("spear", Set.of("barelytinkered:melee_weapons", "barelytinkered:polearm"), 1),
    WARHAMMER("warhammer", Set.of("barelytinkered:melee_weapons", "barelytinkered:warhammer"), 1),

    BOW("bow", Set.of("barelytinkered:ranged_weapons", "barelytinkered:bow"), 1),
    CROSSBOW("crossbow", Set.of("barelytinkered:ranged_weapons", "barelytinkered:crossbow"), 1),
    THROWING_KNIFE("throwing_knife", Set.of("barelytinkered:throwable_weapons", "barelytinkered:melee_weapons"), 1),
    JAVELIN("javelin", Set.of("barelytinkered:throwable_weapons", "barelytinkered:melee_weapons"), 1),

    ARROW("arrow", Set.of("barelytinkered:ammo", "barelytinkered:arrow"), 12),
    BOLT("bolt", Set.of("barelytinkered:ammo", "barelytinkered:bolt"), 12),

    HELMET("helmet", Set.of("barelytinkered:armor", "barelytinkered:helmet"), 1),
    CHESTPLATE("chestplate", Set.of("barelytinkered:armor", "barelytinkered:chestplate"), 1),
    LEGGINGS("leggings", Set.of("barelytinkered:armor", "barelytinkered:leggings"), 1),
    BOOTS("boots", Set.of("barelytinkered:armor", "barelytinkered:boots"), 1);

    private final String itemId;
    private final Set<String> categories;
    private final int outputCount;

    GearType(String itemId, Set<String> categories, int outputCount) {
        this.itemId = itemId;
        this.categories = categories;
        this.outputCount = outputCount;
    }

    public String itemId() {
        return itemId;
    }

    /** Pre-Option-A item ID retained for registry aliases (NeoForge) and legacy shim migration (Forge). */
    public String legacyItemId() {
        return "modular_" + itemId;
    }

    public Set<String> categories() {
        return categories;
    }

    public int outputCount() {
        return outputCount;
    }

    public boolean isArmor() {
        return categories.contains("barelytinkered:armor");
    }

    public boolean isAmmo() {
        return categories.contains("barelytinkered:ammo");
    }

    public boolean isHarvestTool() {
        return categories.contains("barelytinkered:harvest_tools");
    }

    public boolean isRangedOrThrowable() {
        return categories.contains("barelytinkered:ranged_weapons") || categories.contains("barelytinkered:throwable_weapons");
    }

    public boolean matchesAnyCategory(List<String> requiredCategories) {
        for (String req : requiredCategories) {
            if (categories.contains(req)) {
                return true;
            }
        }
        return false;
    }

    public static GearType fromItemId(String itemId) {
        String normalized = itemId;
        int colon = normalized.indexOf(':');
        if (colon >= 0) {
            normalized = normalized.substring(colon + 1);
        }
        if (normalized.startsWith("modular_")) {
            normalized = normalized.substring("modular_".length());
        }
        for (GearType type : values()) {
            if (type.itemId.equals(normalized)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown gear type: " + itemId);
    }
}
