package com.itmecasey.barelytinkered.block;

import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.menu.ForgingAnvilMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Forging Anvil block entity holding 2 metal inputs, hammer tool, flux/coal slot, and selected target. */
public class ForgingAnvilBlockEntity extends StationBlockEntity {
    private String selectedTargetId = "barelytinkered:pickaxe_head";

    public ForgingAnvilBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.FORGING_ANVIL_BE, pos, state, 4);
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
        selectedTargetId = tag.contains("SelectedTarget") ? tag.getString("SelectedTarget") : "barelytinkered:pickaxe_head";
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.barelytinkered.forging_anvil");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInv, Player player) {
        return new ForgingAnvilMenu(id, playerInv, this);
    }
}
