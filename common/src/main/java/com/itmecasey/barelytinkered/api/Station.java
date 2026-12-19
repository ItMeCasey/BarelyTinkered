package com.itmecasey.barelytinkered.api;

/**
 * Workstations that craft modular parts.
 */
public enum Station {
    FORGING_ANVIL("forging_anvil"),
    SEWING_MACHINE("sewing_machine"),
    PART_BENCH("part_bench");

    private final String id;

    Station(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }
}
