package com.itmecasey.barelytinkered.hook;

import com.itmecasey.barelytinkered.data.TinkerStacks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Loader-neutral bodies of the gameplay events. Each loader module subscribes to its own event and forwards here,
 * so Forge and NeoForge behave identically on every Minecraft version that shares this folder.
 */
public final class TinkerEvents {
    private TinkerEvents() {}

    /** A player is breaking a block: runs Hammer / Blasting Charge area mining and Vein Resonator. */
    public static void onBlockBreak(Player player, Level level, BlockPos pos, BlockState state) {
        if (player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
            TinkerHooks.onBlockBroken(sp, sl, pos, state);
        }
    }

    /**
     * Block drops are about to spawn. Applies Silken Mesh, Thermal Core and Prospector Lens when the breaker holds modular gear.
     * Edits {@code drops} in place.
     */
    public static void onBlockDrops(ServerLevel level, BlockPos pos, BlockState state, ItemStack tool, Entity breaker, List<ItemEntity> drops) {
        if (drops.isEmpty()) {
            return;
        }
        List<ItemStack> stacks = new ArrayList<>(drops.size());
        for (ItemEntity e : drops) {
            stacks.add(e.getItem().copy());
        }
        List<ItemStack> changed = transformDrops(level, state, tool, stacks);
        if (changed == stacks) {
            return;
        }
        drops.clear();
        for (ItemStack stack : changed) {
            if (!stack.isEmpty()) {
                ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
                entity.setDefaultPickUpDelay();
                drops.add(entity);
            }
        }
    }

    /** Same transformation on plain stacks, for loaders that change drops through loot (Forge). Returns the input list itself when nothing applies. */
    public static List<ItemStack> transformDrops(ServerLevel level, BlockState state, ItemStack tool, List<ItemStack> drops) {
        var gear = TinkerStacks.readGear(tool).orElse(null);
        if (gear == null || gear.broken() || drops.isEmpty()) {
            return drops;
        }
        return TinkerHooks.transformBlockDrops(level, gear, drops, state);
    }

    /** Something died; credits Soul Snare XP and script kill hooks to a killer holding modular gear. */
    public static void onLivingDeath(LivingEntity victim, DamageSource source) {
        if (victim.level() instanceof ServerLevel level && source.getEntity() instanceof LivingEntity killer) {
            TinkerHooks.onEntityKilled(level, killer, victim);
        }
    }

    /** A living entity took damage; fires script hurt hooks for worn modular armor. */
    public static void onLivingDamage(LivingEntity victim, DamageSource source, float amount) {
        TinkerHooks.onLivingDamage(victim, source, amount);
    }

    /** Upgrades legacy modular items inside any opened container (chests, barrels, shulkers, ender chests, stations). */
    public static void onContainerOpen(Player player, AbstractContainerMenu menu) {
        if (!(player instanceof ServerPlayer) || menu == null) {
            return;
        }
        for (Slot slot : menu.slots) {
            if (slot.container == null) {
                continue;
            }
            int idx = slot.getContainerSlot();
            if (idx < 0 || idx >= slot.container.getContainerSize()) {
                continue;
            }
            ItemStack stack = slot.container.getItem(idx);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack upgraded = TinkerStacks.upgradeLegacyStack(stack);
            if (upgraded != stack) {
                slot.container.setItem(idx, upgraded);
                slot.setChanged();
            }
        }
    }

    /** End of a player tick: Night Optics, Magnet Coil, and automatic migration of legacy stacks. */
    public static void onPlayerTick(Player player) {
        if (player instanceof ServerPlayer && player.level().getGameTime() % 10L == 0L) {
            var inventory = player.getInventory();
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                ItemStack stack = inventory.getItem(slot);
                ItemStack upgraded = TinkerStacks.upgradeLegacyStack(stack);
                if (upgraded != stack) {
                    inventory.setItem(slot, upgraded);
                }
            }
            for (EquipmentSlot eq : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND}) {
                ItemStack worn = player.getItemBySlot(eq);
                ItemStack upgraded = TinkerStacks.upgradeLegacyStack(worn);
                if (upgraded != worn) {
                    player.setItemSlot(eq, upgraded);
                }
            }
        }
        TinkerHooks.onPlayerTick(player);
    }
}
