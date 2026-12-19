package com.itmecasey.barelytinkered.api;

/**
 * Gameplay hooks that traits and augments can react to.
 */
public enum HookType {
    ATTACK("attack"),
    MINE("mine"),
    KILL("kill"),
    TICK("tick"),
    HURT("hurt");

    private final String id;

    HookType(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static HookType fromId(String id) {
        if (id == null) {
            throw new IllegalArgumentException("hook id must not be null");
        }
        for (HookType t : values()) {
            if (t.id.equalsIgnoreCase(id)) {
                return t;
            }
        }
        throw new IllegalArgumentException("unknown hook type: " + id);
    }
}
