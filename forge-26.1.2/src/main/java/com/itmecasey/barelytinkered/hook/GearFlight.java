package com.itmecasey.barelytinkered.hook;

import net.minecraft.world.entity.player.Player;

/** How this loader lets a player fly. */
public final class GearFlight {
    private GearFlight() {
    }

    public static boolean canFly(Player player) {
        return player.getAbilities().mayfly;
    }

    public static void allow(Player player, boolean fly) {
        player.getAbilities().mayfly = fly;
    }
}
