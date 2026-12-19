package com.itmecasey.barelytinkered.api;

/**
 * Auto-discovered plugin entrypoint for addon mods.
 * Register your implementation in {@code META-INF/services/com.itmecasey.barelytinkered.api.BarelyTinkeredPlugin}
 * or pass it directly to {@link BarelyTinkeredApi#registerPlugin(BarelyTinkeredPlugin)}.
 */
public interface BarelyTinkeredPlugin {
    /** Unique identifier for logging (e.g. your mod ID). */
    String id();

    /** Registers custom materials, parts, gear types, assembly recipes, augments, alloys, and hooks. */
    void register(BarelyTinkeredRegistry registry);
}
