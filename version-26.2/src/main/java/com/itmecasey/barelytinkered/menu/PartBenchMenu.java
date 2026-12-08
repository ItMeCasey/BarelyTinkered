package com.itmecasey.barelytinkered.menu;

import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.block.PartBenchBlockEntity;
import com.itmecasey.barelytinkered.core.PartDef;
import com.itmecasey.barelytinkered.core.StationServices;
import com.itmecasey.barelytinkered.core.StationType;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import com.itmecasey.barelytinkered.data.TinkerItemTags;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import java.util.List;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Part Bench menu for wood/rod hafts, shafts, crossguards, bow limbs, and crossbow frames. */
public class PartBenchMenu extends BaseStationMenu {
    private final Container inputContainer;
    private final ResultContainer resultContainer = new ResultContainer();
    private final @Nullable PartBenchBlockEntity blockEntity;
    private final List<PartDef> availableParts;
    private int selectedIndex;

    public PartBenchMenu(int containerId, Inventory playerInv) {
        this(containerId, playerInv, null);
    }

    public PartBenchMenu(int containerId, Inventory playerInv, @Nullable PartBenchBlockEntity be) {
        super(ModContent.PART_BENCH_MENU, containerId, playerInv, 1, 1, 84);
        this.blockEntity = be;
        TinkerDataRegistry reg = TinkerDataRegistry.instance();
        reg.ensureLoadedFromClasspath();
        this.availableParts = reg.partsForStation(StationType.PART_BENCH);
        this.selectedIndex = resolveIndex(be == null ? "barelytinkered:tool_handle" : be.selectedPartId());

        this.inputContainer = new SimpleContainer(1) {
            @Override
            public void setChanged() {
                super.setChanged();
                if (ready) PartBenchMenu.this.slotsChanged(this);
            }
        };
        if (be != null) {
            this.inputContainer.setItem(0, be.getItem(0).copy());
        }

        this.addDataSlot(new DataSlot() {
            @Override
            public int get() { return selectedIndex; }
            @Override
            public void set(int val) {
                selectedIndex = Math.max(0, Math.min(availableParts.size() - 1, val));
                updatePreview();
            }
        });

        this.addSlot(new Slot(inputContainer, 0, 89, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return TinkerItemTags.findMaterial(stack).isPresent();
            }
        });

        this.addSlot(new Slot(resultContainer, 0, 145, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) { return false; }

            @Override
            public void onTake(Player player, ItemStack taken) {
                com.itmecasey.barelytinkered.data.TinkerSounds.play(player, com.itmecasey.barelytinkered.data.TinkerSounds.PART_BENCH);
                consumeCraft();
                com.itmecasey.barelytinkered.script.ScriptHooks.partCrafted(player, "part_bench", taken);
                super.onTake(player, taken);
            }
        });

        addPlayerSlots(playerInv, 8, 84);
        ready = true;
        updatePreview();
    }

    private int resolveIndex(String partId) {
        for (int i = 0; i < availableParts.size(); i++) {
            if (availableParts.get(i).id().equals(partId)) return i;
        }
        return 0;
    }

    public List<PartDef> availableParts() {
        return availableParts;
    }

    public int selectedIndex() {
        return selectedIndex;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= 0 && id < availableParts.size()) {
            this.selectedIndex = id;
            if (blockEntity != null) {
                blockEntity.setSelectedPartId(availableParts.get(id).id());
            }
            updatePreview();
            return true;
        }
        return false;
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        syncToBlockEntity(inputContainer, blockEntity, 1);
        updatePreview();
    }

    private void updatePreview() {
        if (availableParts.isEmpty()) {
            resultContainer.setItem(0, ItemStack.EMPTY);
            return;
        }
        ItemStack input = inputContainer.getItem(0);
        var matOpt = TinkerItemTags.findMaterial(input);
        if (matOpt.isEmpty()) {
            resultContainer.setItem(0, ItemStack.EMPTY);
            return;
        }
        PartDef part = availableParts.get(selectedIndex);
        var res = StationServices.tryCraftPart(StationType.PART_BENCH, part.id(), matOpt.get().id(), input.getCount(), false, false, TinkerDataRegistry.instance());
        resultContainer.setItem(0, res.map(r -> TinkerStacks.createPartStack(r.part().partId(), r.part().materialId())).orElse(ItemStack.EMPTY));
    }

    private void consumeCraft() {
        if (availableParts.isEmpty()) return;
        PartDef part = availableParts.get(selectedIndex);
        inputContainer.removeItem(0, part.materialCost());
        slotsChanged(inputContainer);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        syncToBlockEntity(inputContainer, blockEntity, 1);
    }

    @Override
    public boolean stillValid(Player player) {
        return blockEntity == null || blockEntity.stillValid(player);
    }
}
