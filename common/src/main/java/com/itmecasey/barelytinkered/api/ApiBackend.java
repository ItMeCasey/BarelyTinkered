package com.itmecasey.barelytinkered.api;

import java.util.List;
import java.util.function.Consumer;

/**
 * Internal SPI implemented by Barely Tinkered to back {@link BarelyTinkeredApi}.
 * Addon mods must NOT implement this interface.
 */
public interface ApiBackend {
    String GROUP_MATERIALS = "materials";
    String GROUP_PARTS = "parts";
    String GROUP_GEAR_TYPES = "gear_types";
    String GROUP_ASSEMBLIES = "assemblies";
    String GROUP_AUGMENTS = "augments";
    String GROUP_ALLOYS = "alloys";

    String add(String group, String json);
    boolean remove(String group, String id);
    List<String> list(String group);
    boolean has(String group, String id);
    int materialTier(String id);

    void onTrait(String traitId, HookType hook, Consumer<HookContext> listener);
    void onAugment(String augmentId, HookType hook, Consumer<HookContext> listener);
    void onEvent(TinkerEventType type, Consumer<TinkerEvent> listener);
}
