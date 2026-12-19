package com.itmecasey.barelytinkered.api;

/**
 * Context passed to trait and augment gameplay hook listeners ({@code attack}, {@code mine}, {@code kill}, {@code tick}, {@code hurt}).
 * Fields that do not apply to a hook are empty strings or {@code null}.
 */
public final class HookContext {
    /**
     * Implemented internally by Barely Tinkered to perform safe gameplay actions.
     * Addon mods should not implement this interface.
     */
    public interface HookActions {
        HookActions NOOP = new HookActions() {};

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

    public final String id;
    public final HookType hook;
    public final int level;
    public final Object player;
    public final Object attacker;
    public final Object target;
    public final Object world;
    public final Object pos;
    public final String blockId;
    public final String slot;
    public final Object stack;
    public final GearSnapshot gear;
    public final double damage;
    public final boolean isProjectile;
    private final HookActions actions;

    public HookContext(
            String id,
            HookType hook,
            int level,
            Object player,
            Object attacker,
            Object target,
            Object world,
            Object pos,
            String blockId,
            String slot,
            Object stack,
            GearSnapshot gear,
            double damage,
            boolean isProjectile,
            HookActions actions
    ) {
        this.id = id == null ? "" : id;
        this.hook = hook;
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
        this.actions = actions == null ? HookActions.NOOP : actions;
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
