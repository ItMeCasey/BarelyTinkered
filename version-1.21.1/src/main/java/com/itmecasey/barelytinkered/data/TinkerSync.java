package com.itmecasey.barelytinkered.data;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.itmecasey.barelytinkered.BarelyTinkered;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.minecraft.server.level.ServerPlayer;

/**
 * Sends the server's materials, parts, augments and alloy recipes to connecting clients so a multiplayer client uses the same
 * definitions as the server (datapacks and KubeJS can change them). The loaders only supply the transport: {@link #sender} is set
 * by each loader entry, and the received bytes go to {@link #applyOnClient}.
 */
public final class TinkerSync {
    private static final Gson GSON = new Gson();
    /** Set by the loader entry: sends the bytes to one player. */
    public static BiConsumer<ServerPlayer, byte[]> sender;
    private static volatile byte[] snapshot;

    private TinkerSync() {
    }

    /** Packs what the registry is now built from (datapacks plus script changes) for clients. */
    public static void rememberCurrent() {
        List<List<JsonObject>> j = TinkerDataRegistry.instance().effectiveJson();
        remember(j.get(0), j.get(1), j.get(2), j.get(3),
                j.size() > 4 ? j.get(4) : List.of(),
                j.size() > 5 ? j.get(5) : List.of());
    }

    static void remember(List<JsonObject> materials, List<JsonObject> parts, List<JsonObject> augments, List<JsonObject> alloys) {
        remember(materials, parts, augments, alloys, List.of(), List.of());
    }

    static void remember(List<JsonObject> materials, List<JsonObject> parts, List<JsonObject> augments, List<JsonObject> alloys,
                         List<JsonObject> gearTypes, List<JsonObject> assemblies) {
        JsonObject root = new JsonObject();
        root.add("materials", array(materials));
        root.add("parts", array(parts));
        root.add("augments", array(augments));
        root.add("alloys", array(alloys));
        root.add("gear_types", array(gearTypes));
        root.add("assemblies", array(assemblies));
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream(); GZIPOutputStream gz = new GZIPOutputStream(bytes)) {
            gz.write(GSON.toJson(root).getBytes(StandardCharsets.UTF_8));
            gz.finish();
            snapshot = bytes.toByteArray();
        } catch (IOException e) {
            BarelyTinkered.LOGGER.warn("Could not pack the definitions for clients", e);
        }
    }

    private static JsonArray array(List<JsonObject> list) {
        JsonArray a = new JsonArray();
        list.forEach(a::add);
        return a;
    }

    /** Sends the current definitions to one player; does nothing before the first reload or when no transport is set. */
    public static void sendTo(ServerPlayer player) {
        byte[] data = snapshot;
        if (data != null && sender != null) {
            sender.accept(player, data);
        }
    }

    /** Client side: replaces the definitions with the ones the server sent. */
    public static void applyOnClient(byte[] data) {
        try (GZIPInputStream gz = new GZIPInputStream(new ByteArrayInputStream(data));
             InputStreamReader reader = new InputStreamReader(gz, StandardCharsets.UTF_8)) {
            JsonObject root = GSON.fromJson(reader, JsonObject.class);
            TinkerDataRegistry.instance().reloadFromJsonObjects(objects(root, "materials"), objects(root, "parts"),
                    objects(root, "augments"), objects(root, "alloys"),
                    objects(root, "gear_types"), objects(root, "assemblies"));
            com.itmecasey.barelytinkered.compat.ViewerData.reset();
            BarelyTinkered.LOGGER.info("Using the server's Barely Tinkered definitions");
        } catch (IOException | RuntimeException e) {
            BarelyTinkered.LOGGER.error("The server's Barely Tinkered definitions are invalid; keeping the current ones", e);
        }
    }

    private static List<JsonObject> objects(JsonObject root, String key) {
        List<JsonObject> out = new ArrayList<>();
        JsonArray arr = root.getAsJsonArray(key);
        if (arr != null) {
            arr.forEach(e -> out.add(e.getAsJsonObject()));
        }
        return out;
    }
}
