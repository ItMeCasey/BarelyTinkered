package com.itmecasey.barelytinkered.api;

/**
 * Built-in item shells that custom gear types can be backed by.
 */
public enum BaseGearType {
    PICKAXE("pickaxe"),
    AXE("axe"),
    SHOVEL("shovel"),
    HAMMER("hammer"),
    TRINITY_TOOL("trinity_tool"),

    SWORD("sword"),
    SCIMITAR("scimitar"),
    CLEAVER("cleaver"),
    SPEAR("spear"),
    WARHAMMER("warhammer"),

    BOW("bow"),
    CROSSBOW("crossbow"),
    THROWING_KNIFE("throwing_knife"),
    JAVELIN("javelin"),

    ARROW("arrow"),
    BOLT("bolt"),

    HELMET("helmet"),
    CHESTPLATE("chestplate"),
    LEGGINGS("leggings"),
    BOOTS("boots");

    private final String id;

    BaseGearType(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }
}
