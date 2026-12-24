package com.itmecasey.barelytinkered.hook;

import net.minecraft.server.level.ServerPlayer;

/** How this loader lets a player fly. */
public final class GearFlight {
    private GearFlight() {
    }

    public static boolean canFly(ServerPlayer player) {
        return player.getAbilities().mayfly;
    }

    public static void allow(ServerPlayer player, boolean fly) {
        player.getAbilities().mayfly = fly;
    }
}
