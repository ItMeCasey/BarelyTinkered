package com.itmecasey.barelytinkered.script;

import com.itmecasey.barelytinkered.BarelyTinkered;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Script-registered gameplay hooks for traits and augments ({@code attack}, {@code mine}, {@code kill}, {@code tick}, {@code hurt}).
 * Uses a fast {@link #hasAny(String)} check so gameplay does no work when no script listens to a hook.
 * Failing listeners are logged and skipped and never crash the game.
 */
public final class ScriptGameplayHooks {
    public static final String KIND_TRAIT = "trait";
    public static final String KIND_AUGMENT = "augment";

    public static final String HOOK_ATTACK = "attack";
    public static final String HOOK_MINE = "mine";
    public static final String HOOK_KILL = "kill";
    public static final String HOOK_TICK = "tick";
    public static final String HOOK_HURT = "hurt";

    /** Loader/version-implemented side effects exposed on {@link Context}. */
    public interface Actions {
        Actions NOOP = new Actions() {};

        default void addDamage(double amount) {}
        default void igniteTarget(int seconds) {}
        default void healAttacker(double amount) {}
        default void healPlayer(double amount) {}
        default void feedPlayer(int nutrition, double saturation) {}
        default void applyEffect(String who, String effectId, int durationTicks, int amplifier) {}
        default void addXp(int amount) {}
        default void dropItem(String itemId, int count) {}
        default void giveItem(String itemId, int count) {}
    }

    /** Context passed to trait and augment hook listeners. Fields that do not apply are empty or null. */
    public static final class Context {
        public final String id;
        public final String hook;
        public final int level;
        public final Object player;
        public final Object attacker;
        public final Object target;
        public final Object world;
        public final Object pos;
        public final String blockId;
        public final String slot;
        public final Object stack;
        public final Object gear;
        public final double damage;
        public final boolean isProjectile;
        private final Actions actions;

        public Context(
                String id,
                String hook,
                int level,
                Object player,
                Object attacker,
                Object target,
                Object world,
                Object pos,
                String blockId,
                String slot,
                Object stack,
                Object gear,
                double damage,
                boolean isProjectile,
                Actions actions
        ) {
            this.id = id == null ? "" : id;
            this.hook = hook == null ? "" : hook;
            this.level = level;
            this.player = player;
            this.attacker = attacker;
            this.target = target;
            this.world = world;
            this.pos = pos;
            this.blockId = blockId == null ? "" : blockId;
            this.slot = slot == null ? "" : slot;
            this.stack = stack;
            this.gear = gear;
            this.damage = damage;
            this.isProjectile = isProjectile;
            this.actions = actions == null ? Actions.NOOP : actions;
        }

        public Context withBinding(String id, int level) {
            return new Context(id, hook, level, player, attacker, target, world, pos, blockId, slot, stack, gear, damage, isProjectile, actions);
        }

        public void addDamage(double amount) {
            actions.addDamage(amount);
        }

        public void igniteTarget(int seconds) {
            actions.igniteTarget(seconds);
        }

        public void healAttacker(double amount) {
            actions.healAttacker(amount);
        }

        public void healPlayer(double amount) {
            actions.healPlayer(amount);
        }

        public void feedPlayer(int nutrition, double saturation) {
            actions.feedPlayer(nutrition, saturation);
        }

        public void applyEffect(String who, String effectId, int durationTicks, int amplifier) {
            actions.applyEffect(who, effectId, durationTicks, amplifier);
        }

        public void addXp(int amount) {
            actions.addXp(amount);
        }

        public void dropItem(String itemId, int count) {
            actions.dropItem(itemId, count);
        }

        public void giveItem(String itemId, int count) {
            actions.giveItem(itemId, count);
        }
    }

    private static final Map<String, List<Consumer<Context>>> LISTENERS = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> ACTIVE_HOOKS = new ConcurrentHashMap<>();

    private ScriptGameplayHooks() {}

    public static String normalizeId(String id) {
        if (id == null || id.isBlank()) {
            return "";
        }
        return id.contains(":") ? id : BarelyTinkered.MODID + ":" + id;
    }

    private static String key(String kind, String id, String hook) {
        return kind + "|" + normalizeId(id) + "|" + (hook == null ? "" : hook.toLowerCase(java.util.Locale.ROOT));
    }

    public static void onTrait(String traitId, String hook, Consumer<Context> listener) {
        register(KIND_TRAIT, traitId, hook, listener);
    }

    public static void onAugment(String augmentId, String hook, Consumer<Context> listener) {
        register(KIND_AUGMENT, augmentId, hook, listener);
    }

    private static void register(String kind, String id, String hook, Consumer<Context> listener) {
        if (id == null || id.isBlank() || hook == null || hook.isBlank() || listener == null) {
            return;
        }
        String normHook = hook.toLowerCase(java.util.Locale.ROOT);
        LISTENERS.computeIfAbsent(key(kind, id, normHook), k -> new CopyOnWriteArrayList<>()).add(listener);
        ACTIVE_HOOKS.put(normHook, Boolean.TRUE);
    }

    public static boolean hasAny(String hook) {
        return hook != null && Boolean.TRUE.equals(ACTIVE_HOOKS.get(hook.toLowerCase(java.util.Locale.ROOT)));
    }

    public static boolean hasListeners(String kind, String id, String hook) {
        List<Consumer<Context>> list = LISTENERS.get(key(kind, id, hook));
        return list != null && !list.isEmpty();
    }

    public static void fire(String kind, String id, String hook, Context ctx) {
        List<Consumer<Context>> list = LISTENERS.get(key(kind, id, hook));
        if (list == null || list.isEmpty()) {
            return;
        }
        for (Consumer<Context> listener : list) {
            try {
                listener.accept(ctx);
            } catch (RuntimeException | LinkageError e) {
                BarelyTinkered.LOGGER.warn("A script {} hook for {} ({}) failed: {}", kind, id, hook, e.toString());
            }
        }
    }

    public static void clear() {
        LISTENERS.clear();
        ACTIVE_HOOKS.clear();
    }
}
