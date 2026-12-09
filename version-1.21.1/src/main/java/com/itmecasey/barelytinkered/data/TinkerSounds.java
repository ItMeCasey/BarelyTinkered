package com.itmecasey.barelytinkered.data;

import com.itmecasey.barelytinkered.BarelyTinkered;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/**
 * The sound each station makes when a finished item is taken from its output slot. The events are plain ids that sounds.json maps to files,
 * played through the level with a direct sound holder, so they need no registration on any loader.
 */
public final class TinkerSounds {
    public static final SoundEvent FORGING_ANVIL = event("station.forging_anvil.craft");
    public static final SoundEvent SMELTRY = event("station.smeltry.craft");
    public static final SoundEvent SEWING_MACHINE = event("station.sewing_machine.craft");
    public static final SoundEvent PART_BENCH = event("station.part_bench.craft");
    public static final SoundEvent ASSEMBLY_TABLE = event("station.assembly_table.craft");

    private TinkerSounds() {}

    private static SoundEvent event(String path) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(BarelyTinkered.MODID, path));
    }

    /** Plays the sound at the player for everyone nearby. Only the server plays it, the clicking client would otherwise play it a second time. */
    public static void play(Player player, SoundEvent sound) {
        if (!player.level().isClientSide()) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.BLOCKS, 0.8F, 1.0F);
        }
    }
}
