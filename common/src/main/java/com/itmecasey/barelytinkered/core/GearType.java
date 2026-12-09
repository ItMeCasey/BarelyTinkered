package com.itmecasey.barelytinkered.core;

import java.util.List;
import java.util.Set;

/** All modular tools, melee/ranged/thrown weapons, batch ammo, and armor pieces. */
public enum GearType {
    PICKAXE("modular_pickaxe", Set.of("barelytinkered:harvest_tools", "barelytinkered:pickaxe"), 1),
    AXE("modular_axe", Set.of("barelytinkered:harvest_tools", "barelytinkered:axe", "barelytinkered:melee_weapons"), 1),
    SHOVEL("modular_shovel", Set.of("barelytinkered:harvest_tools", "barelytinkered:shovel"), 1),
    HAMMER("modular_hammer", Set.of("barelytinkered:harvest_tools", "barelytinkered:pickaxe", "barelytinkered:hammer"), 1),
    /** Pickaxe, axe and shovel in one: three heads on one handle. */
    TRINITY_TOOL("modular_trinity_tool", Set.of("barelytinkered:harvest_tools", "barelytinkered:pickaxe", "barelytinkered:axe", "barelytinkered:shovel", "barelytinkered:melee_weapons"), 1),

    SWORD("modular_sword", Set.of("barelytinkered:melee_weapons", "barelytinkered:sword"), 1),
    SCIMITAR("modular_scimitar", Set.of("barelytinkered:melee_weapons", "barelytinkered:sword"), 1),
    CLEAVER("modular_cleaver", Set.of("barelytinkered:melee_weapons", "barelytinkered:cleaver"), 1),
    SPEAR("modular_spear", Set.of("barelytinkered:melee_weapons", "barelytinkered:polearm"), 1),
    WARHAMMER("modular_warhammer", Set.of("barelytinkered:melee_weapons", "barelytinkered:warhammer"), 1),

    BOW("modular_bow", Set.of("barelytinkered:ranged_weapons", "barelytinkered:bow"), 1),
    CROSSBOW("modular_crossbow", Set.of("barelytinkered:ranged_weapons", "barelytinkered:crossbow"), 1),
    THROWING_KNIFE("modular_throwing_knife", Set.of("barelytinkered:throwable_weapons", "barelytinkered:melee_weapons"), 1),
    JAVELIN("modular_javelin", Set.of("barelytinkered:throwable_weapons", "barelytinkered:melee_weapons"), 1),

    ARROW("modular_arrow", Set.of("barelytinkered:ammo", "barelytinkered:arrow"), 12),
    BOLT("modular_bolt", Set.of("barelytinkered:ammo", "barelytinkered:bolt"), 12),

    HELMET("modular_helmet", Set.of("barelytinkered:armor", "barelytinkered:helmet"), 1),
    CHESTPLATE("modular_chestplate", Set.of("barelytinkered:armor", "barelytinkered:chestplate"), 1),
    LEGGINGS("modular_leggings", Set.of("barelytinkered:armor", "barelytinkered:leggings"), 1),
    BOOTS("modular_boots", Set.of("barelytinkered:armor", "barelytinkered:boots"), 1);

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
        for (GearType type : values()) {
            if (type.itemId.equals(itemId)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown gear type: " + itemId);
    }
}
