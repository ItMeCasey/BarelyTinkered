package com.itmecasey.barelytinkered.script;

import com.itmecasey.barelytinkered.core.GearInstanceData;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Where the game fires script events. Each call is a no-op when no script listens, and never throws. */
public final class ScriptHooks {
    private ScriptHooks() {
    }

    /** A crafted part was taken from a station's output slot. */
    public static void partCrafted(Player player, String station, ItemStack part) {
        if (player.level().isClientSide() || !ScriptEvents.hasListeners("partCrafted")) {
            return;
        }
        try {
            var p = TinkerStacks.readPart(part).orElse(null);
            ScriptEvents.fire(new ScriptEvents.Event("partCrafted", player, name(player), part, station,
                    p == null ? "" : p.partId(), p == null ? "" : p.materialId(), "", ""));
        } catch (RuntimeException ignored) {
            // script events must never affect the game
        }
    }

    /** The Assembly Table's output was taken; {@code mode} names what it did: assemble, socket, extract, repair, disassemble or swap. */
    public static void assemblyTaken(Player player, String mode, ItemStack result, String augmentId) {
        String event = switch (mode) {
            case "assemble" -> "gearAssembled";
            case "socket" -> "augmentSocketed";
            case "extract" -> "augmentExtracted";
            case "repair" -> "gearRepaired";
            case "disassemble" -> "gearDisassembled";
            case "swap" -> "partSwapped";
            default -> "";
        };
        if (event.isEmpty() || player.level().isClientSide() || !ScriptEvents.hasListeners(event)) {
            return;
        }
        try {
            GearInstanceData g = TinkerStacks.readGear(result).orElse(null);
            ScriptEvents.fire(new ScriptEvents.Event(event, player, name(player), result, "assembly_table", "", "",
                    augmentId, g == null ? "" : g.gearType().name().toLowerCase(java.util.Locale.ROOT)));
        } catch (RuntimeException ignored) {
            // script events must never affect the game
        }
    }

    /** Gear reached zero durability and is now broken. */
    public static void gearBroken(net.minecraft.world.entity.LivingEntity holder, ItemStack stack, GearInstanceData gear) {
        if (!ScriptEvents.hasListeners("gearBroken")) {
            return;
        }
        try {
            ScriptEvents.fire(new ScriptEvents.Event("gearBroken", holder instanceof Player ? holder : null,
                    holder == null ? "" : holder.getName().getString(), stack, "", "", "", "",
                    gear.gearType().name().toLowerCase(java.util.Locale.ROOT)));
        } catch (RuntimeException ignored) {
            // script events must never affect the game
        }
    }

    private static String name(Player player) {
        return player == null ? "" : player.getName().getString();
    }
}
