package com.itmecasey.barelytinkered.api;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fluent builder for registering a custom Smeltry alloy recipe.
 */
public final class AlloyBuilder {
    private final String id;
    private String resultItem = "";
    private int resultCount = 1;
    private String resultMaterial = "";
    private final List<Map<String, Object>> inputs = new ArrayList<>();
    private boolean requiresFlux = true;
    private int duration = 200;

    private AlloyBuilder(String id) {
        this.id = ApiJson.requireNonBlank(id, "alloy id");
    }

    public static AlloyBuilder create(String id) {
        return new AlloyBuilder(id);
    }

    public String id() {
        return id;
    }

    public AlloyBuilder resultItem(String itemId, int count) {
        this.resultItem = ApiJson.requireNonBlank(itemId, "result item");
        this.resultCount = Math.max(1, count);
        return this;
    }

    public AlloyBuilder resultMaterial(String materialId) {
        this.resultMaterial = materialId == null ? "" : materialId;
        return this;
    }

    public AlloyBuilder inputItem(String itemId, int count) {
        Map<String, Object> in = new LinkedHashMap<>();
        in.put("item", ApiJson.requireNonBlank(itemId, "input item"));
        in.put("count", Math.max(1, count));
        this.inputs.add(in);
        return this;
    }

    public AlloyBuilder inputTag(String tagId, int count) {
        Map<String, Object> in = new LinkedHashMap<>();
        in.put("tag", ApiJson.requireNonBlank(tagId, "input tag"));
        in.put("count", Math.max(1, count));
        this.inputs.add(in);
        return this;
    }

    public AlloyBuilder requiresFlux(boolean requiresFlux) {
        this.requiresFlux = requiresFlux;
        return this;
    }

    public AlloyBuilder duration(int ticks) {
        this.duration = Math.max(20, ticks);
        return this;
    }

    public String toJson() {
        ApiJson.requireNonBlank(resultItem, "result item");
        if (inputs.isEmpty()) {
            throw new IllegalStateException("alloy recipe " + id + " requires at least one input");
        }
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("id", id);
        root.put("result_item", resultItem);
        root.put("result_count", resultCount);
        if (!resultMaterial.isEmpty()) {
            root.put("result_material", resultMaterial);
        }
        root.put("inputs", inputs);
        root.put("requires_flux", requiresFlux);
        root.put("duration", duration);
        return ApiJson.object(root);
    }
}
