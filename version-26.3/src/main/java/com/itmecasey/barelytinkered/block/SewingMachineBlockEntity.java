package com.itmecasey.barelytinkered.block;

import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.menu.SewingMachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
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
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString("SelectedPart", selectedPartId);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        selectedPartId = input.getString("SelectedPart").orElse("barelytinkered:bowstring");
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
