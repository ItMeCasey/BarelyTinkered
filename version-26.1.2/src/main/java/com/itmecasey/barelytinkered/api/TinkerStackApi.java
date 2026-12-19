package com.itmecasey.barelytinkered.api;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;

/**
 * Typed Minecraft {@link ItemStack} helpers for reading and constructing modular parts, augments, and gear.
 */
public final class TinkerStackApi {
    /**
     * Internal SPI implemented by Barely Tinkered to back {@link TinkerStackApi}.
     * Addon mods must NOT implement this interface.
     */
    public interface Backend {
        Optional<PartSnapshot> readPart(ItemStack stack);
        Optional<GearSnapshot> readGear(ItemStack stack);
        ItemStack createPart(String partId, String materialId);
        ItemStack createAugment(String augmentId);
        ItemStack createGear(String gearType, List<PartSnapshot> parts, Map<String, Integer> augments);
        ItemStack createGearFromJson(String json);
    }

    private static volatile Backend backend;

    private TinkerStackApi() {}

    /** Internal bootstrap called by Barely Tinkered on startup. Do not call from addon mods. */
    public static void installBackend(Backend impl) {
        backend = impl;
    }

    public static boolean isAvailable() {
        return backend != null;
    }

    public static boolean isModularPart(ItemStack stack) {
        return readPart(stack).isPresent();
    }

    public static boolean isModularGear(ItemStack stack) {
        return readGear(stack).isPresent();
    }

    public static Optional<PartSnapshot> readPart(ItemStack stack) {
        Backend b = backend;
        return (b == null || stack == null || stack.isEmpty()) ? Optional.empty() : b.readPart(stack);
    }

    public static Optional<GearSnapshot> readGear(ItemStack stack) {
        Backend b = backend;
        return (b == null || stack == null || stack.isEmpty()) ? Optional.empty() : b.readGear(stack);
    }

    public static ItemStack createPart(String partId, String materialId) {
        Backend b = backend;
        return b == null ? ItemStack.EMPTY : b.createPart(partId, materialId);
    }

    public static ItemStack createAugment(String augmentId) {
        Backend b = backend;
        return b == null ? ItemStack.EMPTY : b.createAugment(augmentId);
    }

    public static ItemStack createGear(String gearType, List<PartSnapshot> parts) {
        return createGear(gearType, parts, Map.of());
    }

    public static ItemStack createGear(String gearType, List<PartSnapshot> parts, Map<String, Integer> augments) {
        Backend b = backend;
        return b == null ? ItemStack.EMPTY : b.createGear(gearType, parts, augments == null ? Map.of() : augments);
    }

    public static ItemStack createGearFromJson(String json) {
        Backend b = backend;
        return b == null ? ItemStack.EMPTY : b.createGearFromJson(json);
    }
}
