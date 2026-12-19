package com.itmecasey.barelytinkered.script;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.itmecasey.barelytinkered.BarelyTinkered;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Content that scripts add, replace or remove: materials, parts, augments and alloy recipes. It is laid over the datapack
 * definitions every time the registry loads, so it survives {@code /reload}. An entry with an id that already exists replaces it.
 */
public final class ScriptContent {
    public static final String MATERIALS = "materials";
    public static final String PARTS = "parts";
    public static final String AUGMENTS = "augments";
    public static final String ALLOYS = "alloys";
    public static final String GEAR_TYPES = "gear_types";
    public static final String ASSEMBLIES = "assemblies";
    public static final List<String> GROUPS = List.of(MATERIALS, PARTS, AUGMENTS, ALLOYS, GEAR_TYPES, ASSEMBLIES);

    private static final Gson GSON = new Gson();
    private static final Map<String, Map<String, JsonObject>> ADDED = new LinkedHashMap<>();
    private static final Map<String, Set<String>> REMOVED = new LinkedHashMap<>();

    static {
        clear();
    }

    private ScriptContent() {
    }

    public static synchronized void clear() {
        for (String g : GROUPS) {
            ADDED.put(g, new LinkedHashMap<>());
            REMOVED.put(g, new LinkedHashSet<>());
        }
    }

    /** Adds or replaces one definition from JSON text. Returns the error message, or an empty string when it was accepted. */
    public static synchronized String add(String group, String json) {
        if (!ADDED.containsKey(group)) {
            return "unknown group " + group;
        }
        try {
            JsonObject obj = GSON.fromJson(json, JsonObject.class);
            if (obj == null || !obj.has("id")) {
                return "the definition needs an \"id\"";
            }
            switch (group) {
                case MATERIALS -> TinkerDataRegistry.parseMaterial(obj);
                case PARTS -> TinkerDataRegistry.parsePart(obj);
                case AUGMENTS -> TinkerDataRegistry.parseAugment(obj);
                case GEAR_TYPES -> TinkerDataRegistry.parseGearType(obj);
                case ASSEMBLIES -> TinkerDataRegistry.parseAssembly(obj);
                default -> TinkerDataRegistry.parseAlloy(obj);
            }
            String id = obj.get("id").getAsString();
            ADDED.get(group).put(id, obj);
            REMOVED.get(group).remove(id);
            return "";
        } catch (RuntimeException e) {
            BarelyTinkered.LOGGER.warn("A script's {} definition was rejected: {}", group, e.toString());
            return String.valueOf(e.getMessage());
        }
    }

    /** Removes a definition by id, whether it came from a datapack or from a script. */
    public static synchronized boolean remove(String group, String id) {
        if (!REMOVED.containsKey(group) || id == null) {
            return false;
        }
        ADDED.get(group).remove(id);
        REMOVED.get(group).add(id);
        return true;
    }

    /** The definitions of a group after the script changes: removed ids dropped, same ids replaced, new ids appended. */
    public static synchronized List<JsonObject> apply(String group, Collection<JsonObject> base) {
        Map<String, JsonObject> added = ADDED.getOrDefault(group, Map.of());
        Set<String> removed = REMOVED.getOrDefault(group, Set.of());
        List<JsonObject> out = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (JsonObject obj : base) {
            String id = obj.has("id") ? obj.get("id").getAsString() : "";
            if (removed.contains(id)) {
                continue;
            }
            seen.add(id);
            out.add(added.getOrDefault(id, obj));
        }
        for (Map.Entry<String, JsonObject> e : added.entrySet()) {
            if (!seen.contains(e.getKey())) {
                out.add(e.getValue());
            }
        }
        return out;
    }

    public static synchronized boolean isEmpty() {
        return ADDED.values().stream().allMatch(Map::isEmpty) && REMOVED.values().stream().allMatch(Set::isEmpty);
    }
}
