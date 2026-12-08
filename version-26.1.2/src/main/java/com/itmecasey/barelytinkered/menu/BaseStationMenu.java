package com.itmecasey.barelytinkered.menu;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Shared player inventory layout and shift-click transfer logic for all 4 workstation menus. */
public abstract class BaseStationMenu extends AbstractContainerMenu {
    /** False while a menu is still copying the block entity's items into its containers, so those copies cannot write back. */
    protected boolean ready;
    private final int inputCount;
    private final int outputSlotIndex;

    protected BaseStationMenu(@Nullable MenuType<?> type, int containerId, Inventory playerInv, int inputCount, int outputSlotIndex, int playerInvY) {
        super(type, containerId);
        this.inputCount = inputCount;
        this.outputSlotIndex = outputSlotIndex;
    }

    protected void addPlayerSlots(Inventory playerInv, int leftX, int topY) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, leftX + col * 18, topY + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, leftX + col * 18, topY + 58));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack quickMoved = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack rawStack = slot.getItem();
            quickMoved = rawStack.copy();
            int playerStart = outputSlotIndex + 1;
            int playerEnd = playerStart + 36;
            if (index == outputSlotIndex) {
                if (!this.moveItemStackTo(rawStack, playerStart, playerEnd, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(rawStack, quickMoved);
            } else if (index >= playerStart && index < playerEnd) {
                if (!this.moveItemStackTo(rawStack, 0, inputCount, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(rawStack, playerStart, playerEnd, false)) {
                return ItemStack.EMPTY;
            }

            if (rawStack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (rawStack.getCount() == quickMoved.getCount()) {
                return ItemStack.EMPTY;
            }
            // a shift-click empties rawStack when everything moved; the slot's take logic (and the script events) need what was taken
            slot.onTake(player, rawStack.isEmpty() ? quickMoved : rawStack);
        }
        return quickMoved;
    }

    protected static void syncToBlockEntity(Container src, @Nullable Container be, int count) {
        if (be == null) return;
        for (int i = 0; i < count; i++) {
            be.setItem(i, src.getItem(i).copy());
        }
    }
}
