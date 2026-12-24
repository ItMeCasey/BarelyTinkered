package com.itmecasey.barelytinkered.hook;

import com.itmecasey.barelytinkered.BarelyTinkered;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
// core-bypass: Barely Core has no flight API; NeoForge gives flight through its own attribute
import net.neoforged.neoforge.common.NeoForgeMod;

/** How this loader lets a player fly: NeoForge replaces the ability field with an attribute, so mods do not undo each other. */
public final class GearFlight {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(BarelyTinkered.MODID, "flight_core");

    private GearFlight() {
    }

    public static boolean canFly(Player player) {
        return player.mayFly();
    }

    public static void allow(Player player, boolean fly) {
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight == null) {
            return;
        }
        if (fly) {
            flight.addOrUpdateTransientModifier(new AttributeModifier(ID, 1.0, AttributeModifier.Operation.ADD_VALUE));
        } else {
            flight.removeModifier(ID);
            // Versions before this one saved the flight in the player's abilities; this puts those back to the game mode's own
            if (player instanceof ServerPlayer server) {
                server.gameMode.getGameModeForPlayer().updatePlayerAbilities(server.getAbilities());
            }
        }
    }
}
