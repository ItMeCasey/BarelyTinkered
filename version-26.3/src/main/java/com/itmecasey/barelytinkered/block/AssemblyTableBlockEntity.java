package com.itmecasey.barelytinkered.block;

import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.menu.AssemblyTableMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Assembly Table block entity holding 5 staging slots for assembly, socketing, repair, disassembly, and part swapping. */
public class AssemblyTableBlockEntity extends StationBlockEntity {
    public AssemblyTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.ASSEMBLY_TABLE_BE, pos, state, 5);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.barelytinkered.assembly_table");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInv, Player player) {
        return new AssemblyTableMenu(id, playerInv, this);
    }
}
