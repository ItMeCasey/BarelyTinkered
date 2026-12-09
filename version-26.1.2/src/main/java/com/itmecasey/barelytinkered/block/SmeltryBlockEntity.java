package com.itmecasey.barelytinkered.block;

import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.menu.SmeltryMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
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
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString("SelectedTarget", selectedTargetId);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        selectedTargetId = input.getString("SelectedTarget").orElse("barelytinkered:bronze_ingot");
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
