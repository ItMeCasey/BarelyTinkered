package com.itmecasey.barelytinkered.block;

import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.menu.PartBenchMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/** Part Bench block entity storing material input and selected part ID. */
public class PartBenchBlockEntity extends StationBlockEntity {
    private String selectedPartId = "barelytinkered:tool_handle";

    public PartBenchBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.PART_BENCH_BE, pos, state, 1);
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
        selectedPartId = input.getString("SelectedPart").orElse("barelytinkered:tool_handle");
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.barelytinkered.part_bench");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInv, Player player) {
        return new PartBenchMenu(id, playerInv, this);
    }
}
