package com.example.modulargear.menu;

import com.example.modulargear.block.entity.AssemblyTableBlockEntity;
import com.example.modulargear.gear.AugmentSocketService;
import com.example.modulargear.gear.GearAssemblyService;
import com.example.modulargear.registry.ModMenus;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class AssemblyTableMenu extends AbstractContainerMenu {
    public static final int MODE_ASSEMBLE = 0;
    public static final int MODE_SOCKET = 1;

    private final Container stagingContainer;
    private final ResultContainer outputContainer = new ResultContainer();
    private final @Nullable AssemblyTableBlockEntity blockEntity;
    private int activeMode = MODE_ASSEMBLE;

    public AssemblyTableMenu(int containerId, Inventory playerInv) {
        this(containerId, playerInv, null);
    }

    public AssemblyTableMenu(int containerId, Inventory playerInv, @Nullable AssemblyTableBlockEntity be) {
        super(ModMenus.ASSEMBLY_TABLE.get(), containerId);
        this.blockEntity = be;

        this.stagingContainer = new SimpleContainer(AssemblyTableBlockEntity.INPUT_SLOT_COUNT) {
            @Override
            public void setChanged() {
                super.setChanged();
                AssemblyTableMenu.this.slotsChanged(this);
            }
        };

        if (be != null) {
            for (int i = 0; i < AssemblyTableBlockEntity.INPUT_SLOT_COUNT; i++) {
                this.stagingContainer.setItem(i, be.getItem(i).copy());
            }
        }

        this.addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return activeMode;
            }

            @Override
            public void set(int value) {
                activeMode = value;
                recalculateOutput();
            }
        });

        int[][] slotCoords = {
            { 26, 26 },
            { 48, 26 },
            { 26, 48 },
            { 48, 48 }
        };

        for (int i = 0; i < 4; i++) {
            final int slotIndex = i;
            this.addSlot(new Slot(stagingContainer, slotIndex, slotCoords[i][0], slotCoords[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return isValidForSlotInMode(slotIndex, stack);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }

        this.addSlot(new Slot(outputContainer, 0, 118, 37) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player player, ItemStack taken) {
                consumeStagingInputs();
                super.onTake(player, taken);
            }
        });

        addPlayerInventory(playerInv, 8, 84);
        recalculateOutput();
    }

    public void setMode(int mode) {
        if (mode == MODE_ASSEMBLE || mode == MODE_SOCKET) {
            this.activeMode = mode;
            recalculateOutput();
        }
    }

    public int getActiveMode() {
        return activeMode;
    }

    private boolean isValidForSlotInMode(int slotIndex, ItemStack stack) {
        if (activeMode == MODE_ASSEMBLE) {
            return GearAssemblyService.isModularPart(stack);
        }
        return switch (slotIndex) {
            case 0 -> AugmentSocketService.isModularGear(stack);
            case 1 -> AugmentSocketService.isAugmentItem(stack);
            case 2 -> AugmentSocketService.isExtractionCatalyst(stack);
            default -> false;
        };
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (blockEntity != null) {
            for (int i = 0; i < AssemblyTableBlockEntity.INPUT_SLOT_COUNT; i++) {
                blockEntity.setItem(i, stagingContainer.getItem(i).copy());
            }
        }
        recalculateOutput();
    }

    private void recalculateOutput() {
        if (activeMode == MODE_ASSEMBLE) {
            List<ItemStack> parts = new ArrayList<>(4);
            for (int i = 0; i < 4; i++) {
                ItemStack s = stagingContainer.getItem(i);
                if (!s.isEmpty()) parts.add(s);
            }
            outputContainer.setItem(0, GearAssemblyService.tryAssemble(parts).orElse(ItemStack.EMPTY));
        } else {
            ItemStack gear = stagingContainer.getItem(0);
            ItemStack augment = stagingContainer.getItem(1);
            outputContainer.setItem(0, AugmentSocketService.tryApplyAugment(gear, augment).orElse(ItemStack.EMPTY));
        }
    }

    private void consumeStagingInputs() {
        if (activeMode == MODE_ASSEMBLE) {
            for (int i = 0; i < 4; i++) {
                if (!stagingContainer.getItem(i).isEmpty()) {
                    stagingContainer.removeItem(i, 1);
                }
            }
        } else {
            stagingContainer.removeItem(0, 1);
            stagingContainer.removeItem(1, 1);
        }
        slotsChanged(stagingContainer);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (blockEntity != null) {
            for (int i = 0; i < AssemblyTableBlockEntity.INPUT_SLOT_COUNT; i++) {
                blockEntity.setItem(i, stagingContainer.getItem(i));
            }
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return blockEntity == null || blockEntity.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack quickMoved = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack rawStack = slot.getItem();
            quickMoved = rawStack.copy();
            if (index == 4) {
                if (!this.moveItemStackTo(rawStack, 5, 41, true)) return ItemStack.EMPTY;
                slot.onQuickCraft(rawStack, quickMoved);
            } else if (index >= 5 && index < 41) {
                if (!this.moveItemStackTo(rawStack, 0, 4, false)) return ItemStack.EMPTY;
            } else if (!this.moveItemStackTo(rawStack, 5, 41, false)) {
                return ItemStack.EMPTY;
            }

            if (rawStack.isEmpty()) slot.set(ItemStack.EMPTY);
            else slot.setChanged();

            if (rawStack.getCount() == quickMoved.getCount()) return ItemStack.EMPTY;
            slot.onTake(player, rawStack);
        }
        return quickMoved;
    }

    private void addPlayerInventory(Inventory playerInv, int leftX, int topY) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, leftX + col * 18, topY + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, leftX + col * 18, topY + 58));
        }
    }
}
