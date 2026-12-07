package com.example.modulargear.block.entity;

import com.example.modulargear.menu.PartBenchMenu;
import com.example.modulargear.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class PartBenchBlockEntity extends BlockEntity implements Container, MenuProvider {
    public static final int SLOT_MATERIAL_INPUT = 0;
    public static final int SLOT_PART_OUTPUT = 1;
    public static final int CONTAINER_SIZE = 2;

    private final NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
    private ResourceLocation selectedPartId = ResourceLocation.fromNamespaceAndPath("modulargear", "pick_head");

    public PartBenchBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PART_BENCH.get(), pos, state);
    }

    public ResourceLocation getSelectedPartId() {
        return selectedPartId;
    }

    public void setSelectedPartId(ResourceLocation partId) {
        this.selectedPartId = partId;
        setChanged();
    }

    @Override
    public int getContainerSize() {
        return CONTAINER_SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack result = ContainerHelper.removeItem(items, slot, amount);
        if (!result.isEmpty()) {
            setChanged();
        }
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == SLOT_MATERIAL_INPUT;
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putString("SelectedPart", selectedPartId.toString());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ContainerHelper.loadAllItems(tag, items, registries);
        if (tag.contains("SelectedPart")) {
            ResourceLocation parsed = ResourceLocation.tryParse(tag.getString("SelectedPart"));
            if (parsed != null) {
                selectedPartId = parsed;
            }
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.modulargear.part_bench");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInv, Player player) {
        return new PartBenchMenu(containerId, playerInv, this);
    }
}
