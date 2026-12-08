package com.itmecasey.barelytinkered.block;

import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.menu.SewingMachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Sewing Machine block entity holding cloth/leather input, spool/thread slot, and wax/resin slot. */
public class SewingMachineBlockEntity extends StationBlockEntity {
    private String selectedPartId = "barelytinkered:bowstring";

    public SewingMachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.SEWING_MACHINE_BE, pos, state, 3);
    }

    public String selectedPartId() {
        return selectedPartId;
    }

    public void setSelectedPartId(String id) {
        this.selectedPartId = id;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("SelectedPart", selectedPartId);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        selectedPartId = tag.contains("SelectedPart") ? tag.getString("SelectedPart") : "barelytinkered:bowstring";
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.barelytinkered.sewing_machine");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInv, Player player) {
        return new SewingMachineMenu(id, playerInv, this);
    }
}
