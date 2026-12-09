package com.itmecasey.barelytinkered.core;

/** Workstations that produce modular parts, alloys, or assembled gear. */
public enum StationType {
    FORGING_ANVIL("forging_anvil"),
    SEWING_MACHINE("sewing_machine"),
    PART_BENCH("part_bench"),
    ASSEMBLY_TABLE("assembly_table"),
    /** Melts and blends ingots into alloys; makes no parts. */
    SMELTRY("smeltry");

    private final String id;

    StationType(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static StationType fromId(String id) {
        for (StationType type : values()) {
            if (type.id.equals(id)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown station type: " + id);
    }
}
