package com.itmecasey.barelytinkered.script;

import com.itmecasey.barelytinkered.BarelyTinkered;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Events scripts can listen to: {@code partCrafted}, {@code gearAssembled}, {@code gearRepaired}, {@code gearDisassembled},
 * {@code partSwapped}, {@code augmentSocketed}, {@code augmentExtracted} and {@code gearBroken}. A failing listener is logged
 * and skipped; it never reaches the game.
 */
public final class ScriptEvents {
    /** What a listener receives. Fields that do not apply to an event are empty strings or null. */
    public static final class Event {
        public final String name;
        /** The player involved (a Minecraft Player), or null. */
        public final Object player;
        public final String playerName;
        /** The resulting item stack (a Minecraft ItemStack), or null. */
        public final Object stack;
        public final String station;
        public final String partId;
        public final String materialId;
        public final String augmentId;
        public final String gearType;

        public Event(String name, Object player, String playerName, Object stack, String station, String partId,
                     String materialId, String augmentId, String gearType) {
            this.name = name;
            this.player = player;
            this.playerName = playerName == null ? "" : playerName;
            this.stack = stack;
            this.station = station == null ? "" : station;
            this.partId = partId == null ? "" : partId;
            this.materialId = materialId == null ? "" : materialId;
            this.augmentId = augmentId == null ? "" : augmentId;
            this.gearType = gearType == null ? "" : gearType;
        }
    }

    private static final Map<String, List<Consumer<Event>>> LISTENERS = new ConcurrentHashMap<>();

    private ScriptEvents() {
    }

    public static void on(String name, Consumer<Event> listener) {
        if (name == null || listener == null) {
            return;
        }
        LISTENERS.computeIfAbsent(name, k -> new CopyOnWriteArrayList<>()).add(listener);
    }

    public static boolean hasListeners(String name) {
        List<Consumer<Event>> list = LISTENERS.get(name);
        return list != null && !list.isEmpty();
    }

    public static void fire(Event event) {
        List<Consumer<Event>> list = LISTENERS.get(event.name);
        if (list == null) {
            return;
        }
        for (Consumer<Event> listener : list) {
            try {
                listener.accept(event);
            } catch (RuntimeException | LinkageError e) {
                BarelyTinkered.LOGGER.warn("A script listener for {} failed: {}", event.name, e.toString());
            }
        }
    }

    public static void clear() {
        LISTENERS.clear();
    }
}
