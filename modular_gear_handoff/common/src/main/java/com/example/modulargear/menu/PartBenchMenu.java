package com.example.modulargear.menu;

import com.example.modulargear.block.entity.PartBenchBlockEntity;
import com.example.modulargear.data.MaterialDefinition;
import com.example.modulargear.data.ModularDataRegistry;
import com.example.modulargear.data.PartDefinition;
import com.example.modulargear.registry.ModItems;
import com.example.modulargear.registry.ModMenus;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class PartBenchMenu extends AbstractContainerMenu {
    private final Container inputContainer;
    private final ResultContainer resultContainer = new ResultContainer();
    private final @Nullable PartBenchBlockEntity blockEntity;
    private ResourceLocation selectedPartId;

    public PartBenchMenu(int containerId, Inventory playerInv) {
        this(containerId, playerInv, null);
    }

    public PartBenchMenu(int containerId, Inventory playerInv, @Nullable PartBenchBlockEntity be) {
        super(ModMenus.PART_BENCH.get(), containerId);
        this.blockEntity = be;
        this.selectedPartId = be != null
                ? be.getSelectedPartId()
                : ResourceLocation.fromNamespaceAndPath("modulargear", "pick_head");

        this.inputContainer = new SimpleContainer(1) {
            @Override
            public void setChanged() {
                super.setChanged();
                PartBenchMenu.this.slotsChanged(this);
            }
        };

        if (be != null) {
            this.inputContainer.setItem(0, be.getItem(PartBenchBlockEntity.SLOT_MATERIAL_INPUT).copy());
        }

        this.addSlot(new Slot(inputContainer, 0, 56, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ModularDataRegistry.findMaterialForItem(stack).isPresent();
            }
        });

        this.addSlot(new Slot(resultContainer, 0, 124, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player player, ItemStack taken) {
                consumeMaterialForCraft();
                super.onTake(player, taken);
            }
        });

        addPlayerInventory(playerInv, 8, 84);
        updateOutputPreview();
    }

    public void selectPart(ResourceLocation partId) {
        this.selectedPartId = partId;
        if (blockEntity != null) {
            blockEntity.setSelectedPartId(partId);
        }
        updateOutputPreview();
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (blockEntity != null) {
            blockEntity.setItem(PartBenchBlockEntity.SLOT_MATERIAL_INPUT, inputContainer.getItem(0).copy());
        }
        updateOutputPreview();
    }

    private void updateOutputPreview() {
        ItemStack input = inputContainer.getItem(0);
        if (input.isEmpty()) {
            resultContainer.setItem(0, ItemStack.EMPTY);
            return;
        }

        Optional<MaterialDefinition> matOpt = ModularDataRegistry.findMaterialForItem(input);
        Optional<PartDefinition> partOpt = ModularDataRegistry.getPart(selectedPartId);

        if (matOpt.isEmpty() || partOpt.isEmpty()) {
            resultContainer.setItem(0, ItemStack.EMPTY);
            return;
        }

        PartDefinition part = partOpt.get();
        if (input.getCount() < part.materialCost()) {
            resultContainer.setItem(0, ItemStack.EMPTY);
            return;
        }

        ItemStack crafted = ModItems.createModularPart(part.id(), matOpt.get().id());
        resultContainer.setItem(0, crafted);
    }

    private void consumeMaterialForCraft() {
        Optional<PartDefinition> partOpt = ModularDataRegistry.getPart(selectedPartId);
        if (partOpt.isEmpty()) return;

        int cost = partOpt.get().materialCost();
        inputContainer.removeItem(0, cost);
        slotsChanged(inputContainer);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (blockEntity != null) {
            blockEntity.setItem(PartBenchBlockEntity.SLOT_MATERIAL_INPUT, inputContainer.getItem(0));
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
            if (index == 1) {
                if (!this.moveItemStackTo(rawStack, 2, 38, true)) return ItemStack.EMPTY;
                slot.onQuickCraft(rawStack, quickMoved);
            } else if (index >= 2 && index < 38) {
                if (!this.moveItemStackTo(rawStack, 0, 1, false)) return ItemStack.EMPTY;
            } else if (!this.moveItemStackTo(rawStack, 2, 38, false)) {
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
