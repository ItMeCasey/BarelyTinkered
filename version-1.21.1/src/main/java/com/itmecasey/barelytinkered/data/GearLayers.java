package com.itmecasey.barelytinkered.data;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 1.21.1 has no item definitions, so the stack's custom_model_data is a number: for gear, a bit mask of the roles (handle, head, ...) that
 * have a part on the stack, which an item model override turns into the model with exactly those layers; for a part item, the position of
 * the part in the part list, which picks its model. The numbers are fixed by assets/barelytinkered/gear_layers.json, made by
 * version-1.21.1/tools/gen_item_models.py from the same layer tables the 26.2 item definitions are made from.
 */
public final class GearLayers {
    private record Gear(int[] roles, int[] layers) {}

    private static Map<String, Gear> gears;
    private static List<String> parts;

    private GearLayers() {}

    private static synchronized void load() {
        if (gears != null) {
            return;
        }
        Map<String, Gear> g = new HashMap<>();
        List<String> p = List.of();
        try (var in = GearLayers.class.getResourceAsStream("/assets/barelytinkered/gear_layers.json")) {
            if (in != null) {
                JsonObject root = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class);
                for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("gears").entrySet()) {
                    JsonObject o = e.getValue().getAsJsonObject();
                    g.put(e.getKey(), new Gear(ints(o.getAsJsonArray("roles")), ints(o.getAsJsonArray("layers"))));
                }
                p = new Gson().fromJson(root.getAsJsonArray("parts"), new com.google.gson.reflect.TypeToken<List<String>>() {}.getType());
            }
        } catch (Exception ignored) {
            // without the table every stack falls back to the plain model
        }
        parts = p;
        gears = g;
    }

    private static int[] ints(JsonArray a) {
        int[] out = new int[a.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = a.get(i).getAsInt();
        }
        return out;
    }

    private static Gear gearOf(String gearItemId) {
        Gear g = gears.get(gearItemId);
        return g != null ? g : gears.get("modular_" + gearItemId);
    }

    /** The custom_model_data number of a gear stack whose parts fill the roles in roleBits (bit n is role n). */
    public static int mask(String gearItemId, int roleBits) {
        load();
        Gear g = gearOf(gearItemId);
        if (g == null) {
            return 0;
        }
        int mask = 0;
        for (int i = 0; i < g.roles.length; i++) {
            if ((roleBits & (1 << g.roles[i])) != 0) {
                mask |= 1 << i;
            }
        }
        return mask;
    }

    /** The role that tints the tintIndex-th drawn layer of a gear stack with this custom_model_data number, or -1. */
    public static int layerRole(String gearItemId, int mask, int tintIndex) {
        load();
        Gear g = gearOf(gearItemId);
        if (g == null) {
            return -1;
        }
        int seen = 0;
        for (int layerRole : g.layers) {
            int bit = -1;
            for (int i = 0; i < g.roles.length; i++) {
                if (g.roles[i] == layerRole) {
                    bit = i;
                }
            }
            if (bit >= 0 && (mask & (1 << bit)) != 0) {
                if (seen == tintIndex) {
                    return layerRole;
                }
                seen++;
            }
        }
        return -1;
    }

    /** The custom_model_data number of a part item: its position in the part list, plus one; 0 for a part without a model. */
    public static int partIndex(String shortPartId) {
        load();
        int i = parts.indexOf(shortPartId);
        return i < 0 ? 0 : i + 1;
    }
}
