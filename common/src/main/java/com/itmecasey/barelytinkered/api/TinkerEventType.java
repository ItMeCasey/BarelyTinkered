package com.itmecasey.barelytinkered.api;

/**
 * Lifecycle and station events emitted by Barely Tinkered.
 */
public enum TinkerEventType {
    PART_CRAFTED("partCrafted"),
    GEAR_ASSEMBLED("gearAssembled"),
    AUGMENT_SOCKETED("augmentSocketed"),
    AUGMENT_EXTRACTED("augmentExtracted"),
    GEAR_REPAIRED("gearRepaired"),
    GEAR_DISASSEMBLED("gearDisassembled"),
    PART_SWAPPED("partSwapped"),
    GEAR_BROKEN("gearBroken");

    private final String id;

    TinkerEventType(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static TinkerEventType fromId(String id) {
        if (id == null) {
            throw new IllegalArgumentException("event type must not be null");
        }
        for (TinkerEventType t : values()) {
            if (t.id.equalsIgnoreCase(id) || t.name().equalsIgnoreCase(id)) {
                return t;
            }
        }
        throw new IllegalArgumentException("unknown event type: " + id);
    }
}
