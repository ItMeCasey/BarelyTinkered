package com.itmecasey.barelytinkered.api;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fluent builder for registering a custom Assembly Table recipe.
 */
public final class AssemblyBuilder {
    private final String id;
    private final String gearType;
    private String label = "";
    private String group = "";
    private final List<List<String>> requiredSlots = new ArrayList<>();
    private final List<String> optionalParts = new ArrayList<>();
    private int outputCount;

    private AssemblyBuilder(String id, String gearType) {
        this.id = ApiJson.requireNonBlank(id, "assembly id");
        this.gearType = ApiJson.requireNonBlank(gearType, "gear type");
    }

    public static AssemblyBuilder create(String id, String gearType) {
        return new AssemblyBuilder(id, gearType);
    }

    public String id() {
        return id;
    }

    public AssemblyBuilder label(String label) {
        this.label = label == null ? "" : label;
        return this;
    }

    public AssemblyBuilder group(String group) {
        this.group = group == null ? "" : group;
        return this;
    }

    public AssemblyBuilder require(String partId) {
        this.requiredSlots.add(List.of(ApiJson.requireNonBlank(partId, "required part id")));
        return this;
    }

    public AssemblyBuilder requireAny(String... partIds) {
        List<String> alts = new ArrayList<>();
        for (String p : partIds) {
            alts.add(ApiJson.requireNonBlank(p, "required part alternative"));
        }
        if (alts.isEmpty()) {
            throw new IllegalArgumentException("requireAny needs at least one part id");
        }
        this.requiredSlots.add(alts);
        return this;
    }

    public AssemblyBuilder optional(String partId) {
        this.optionalParts.add(ApiJson.requireNonBlank(partId, "optional part id"));
        return this;
    }

    public AssemblyBuilder outputCount(int count) {
        this.outputCount = Math.max(1, count);
        return this;
    }

    public String toJson() {
        if (requiredSlots.isEmpty()) {
            throw new IllegalStateException("assembly recipe " + id + " requires at least one required part");
        }
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("id", id);
        root.put("gear_type", gearType);
        if (!label.isEmpty()) {
            root.put("label", label);
        }
        if (!group.isEmpty()) {
            root.put("group", group);
        }
        root.put("required_slots", requiredSlots);
        root.put("optional_parts", optionalParts);
        if (outputCount > 0) {
            root.put("output_count", outputCount);
        }
        return ApiJson.object(root);
    }
}
