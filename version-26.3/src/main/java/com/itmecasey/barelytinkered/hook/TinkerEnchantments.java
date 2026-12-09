package com.itmecasey.barelytinkered.hook;

import com.itmecasey.barelytinkered.core.EnchantmentPolicy;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * Applies the enchantment config to Barely Tinkered gear: enchantments the config does not allow (vanilla switched off, or a mod blocked or
 * not on the allow list) are removed from gear in a player's inventory, wherever they came from (table, anvil, book, another mod).
 */
public final class TinkerEnchantments {
    private TinkerEnchantments() {}

    /** Strips every disallowed enchantment from the modular gear a player carries or wears. */
    public static void sweep(Player player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            strip(inv.getItem(i));
        }
    }

    /** Removes the disallowed enchantments from one stack; true when something was removed. */
    public static boolean strip(ItemStack stack) {
        if (stack.isEmpty() || !stack.isEnchanted() || TinkerStacks.readGear(stack).isEmpty()) {
            return false;
        }
        boolean[] removed = {false};
        EnchantmentHelper.updateEnchantments(stack, enchantments -> enchantments.removeIf(holder -> {
            boolean drop = !EnchantmentPolicy.allowed(EnchantmentPolicy.modIdOf(holder.getRegisteredName()));
            removed[0] |= drop;
            return drop;
        }));
        return removed[0];
    }
}
