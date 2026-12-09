package com.itmecasey.barelytinkered.block;

import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.menu.SmeltryMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Smeltry block entity holding two ingot inputs, a fuel slot and the selected alloy. */
public class SmeltryBlockEntity extends StationBlockEntity {
    private String selectedTargetId = "barelytinkered:bronze_ingot";

    public SmeltryBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.SMELTRY_BE, pos, state, 3);
    }

    public String selectedTargetId() {
        return selectedTargetId;
    }

    public void setSelectedTargetId(String id) {
        this.selectedTargetId = id;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("SelectedTarget", selectedTargetId);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        selectedTargetId = tag.contains("SelectedTarget") ? tag.getString("SelectedTarget") : "barelytinkered:bronze_ingot";
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.barelytinkered.smeltry");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInv, Player player) {
        return new SmeltryMenu(id, playerInv, this);
    }
}
