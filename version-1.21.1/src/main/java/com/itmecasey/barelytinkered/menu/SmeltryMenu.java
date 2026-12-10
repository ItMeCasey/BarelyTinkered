package com.itmecasey.barelytinkered.menu;

import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.block.SmeltryBlockEntity;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Smeltry menu: two ingot slots, a fuel slot and the output. The block entity does the work over time, so the menu only shows its
 * slots and the progress of the batch (two data values the screen reads for the arrow).
 */
public class SmeltryMenu extends BaseStationMenu {
    private final Container container;
    private final @Nullable SmeltryBlockEntity blockEntity;
    private int progress;
    private int total;

    public SmeltryMenu(int containerId, Inventory playerInv) {
        this(containerId, playerInv, null);
    }

    public SmeltryMenu(int containerId, Inventory playerInv, @Nullable SmeltryBlockEntity be) {
        super(ModContent.SMELTRY_MENU, containerId, playerInv, 3, 3, 84);
        this.blockEntity = be;
        this.container = be != null ? be : new SimpleContainer(4);

        this.addDataSlot(new DataSlot() {
            @Override public int get() { return blockEntity != null ? blockEntity.progress() : progress; }
            @Override public void set(int value) { progress = value; }
        });
        this.addDataSlot(new DataSlot() {
            @Override public int get() { return blockEntity != null ? blockEntity.total() : total; }
            @Override public void set(int value) { total = value; }
        });

        this.addSlot(new Slot(container, SmeltryBlockEntity.SLOT_IN_A, 46, 22));
        this.addSlot(new Slot(container, SmeltryBlockEntity.SLOT_IN_B, 68, 22));
        this.addSlot(new Slot(container, SmeltryBlockEntity.SLOT_FUEL, 57, 54) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return SmeltryBlockEntity.isFuel(stack);
            }
        });
        this.addSlot(new Slot(container, SmeltryBlockEntity.SLOT_OUT, 130, 34) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public void onTake(Player player, ItemStack taken) {
                com.itmecasey.barelytinkered.data.TinkerSounds.play(player, com.itmecasey.barelytinkered.data.TinkerSounds.SMELTRY);
                com.itmecasey.barelytinkered.script.ScriptHooks.partCrafted(player, "smeltry", taken);
                super.onTake(player, taken);
            }
        });

        addPlayerSlots(playerInv, 8, 84);
    }

    /** Batch progress in ticks, and the length of the batch (0 while nothing is cooking). */
    public int progress() { return blockEntity != null ? blockEntity.progress() : progress; }
    public int total() { return blockEntity != null ? blockEntity.total() : total; }

    @Override
    public boolean stillValid(Player player) {
        return blockEntity == null || blockEntity.stillValid(player);
    }
}
