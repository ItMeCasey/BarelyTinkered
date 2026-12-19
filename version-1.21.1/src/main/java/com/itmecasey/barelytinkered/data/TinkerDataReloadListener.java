package com.itmecasey.barelytinkered.data;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.itmecasey.barelytinkered.BarelyTinkered;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/**
 * Reads materials, parts, augments and alloy recipes from {@code data/<namespace>/barely_tinkered/<group>/*.json}
 * on every data reload, so datapacks (and anything that writes datapack JSON, such as KubeJS) can add or replace them.
 * A file with the same path in a higher priority pack replaces the bundled one.
 */
public final class TinkerDataReloadListener implements ResourceManagerReloadListener {
    private static final Gson GSON = new Gson();

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        List<JsonObject> materials = read(manager, "materials");
        List<JsonObject> parts = read(manager, "parts");
        List<JsonObject> augments = read(manager, "augments");
        List<JsonObject> alloys = read(manager, "alloy_recipes");
        List<JsonObject> gearTypes = read(manager, "gear_types");
        List<JsonObject> assemblies = read(manager, "assemblies");
        if (materials.isEmpty() && parts.isEmpty()) {
            BarelyTinkered.LOGGER.warn("No Barely Tinkered data found in datapacks; keeping the current definitions");
            return;
        }
        try {
            TinkerDataRegistry.instance().reloadFromJsonObjects(materials, parts, augments, alloys, gearTypes, assemblies);
            TinkerSync.rememberCurrent();
            com.itmecasey.barelytinkered.compat.ViewerData.reset();
            BarelyTinkered.LOGGER.info("Loaded {} materials, {} parts, {} augments, {} alloys, {} gear types, {} assemblies",
                    materials.size(), parts.size(), augments.size(), alloys.size(), gearTypes.size(), assemblies.size());
        } catch (RuntimeException e) {
            BarelyTinkered.LOGGER.error("Barely Tinkered data is invalid; keeping the previous definitions", e);
        }
    }

    private static List<JsonObject> read(ResourceManager manager, String group) {
        List<JsonObject> out = new ArrayList<>();
        Map<ResourceLocation, Resource> found = manager.listResources("barely_tinkered/" + group, id -> id.getPath().endsWith(".json"));
        for (Map.Entry<ResourceLocation, Resource> e : found.entrySet()) {
            try (BufferedReader reader = e.getValue().openAsReader()) {
                JsonObject obj = GSON.fromJson(reader, JsonObject.class);
                if (obj != null) {
                    out.add(obj);
                }
            } catch (Exception ex) {
                BarelyTinkered.LOGGER.warn("Failed reading {}", e.getKey(), ex);
            }
        }
        return out;
    }
}
