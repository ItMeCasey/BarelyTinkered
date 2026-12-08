package com.itmecasey.barelytinkered.menu;

import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.block.SewingMachineBlockEntity;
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
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/** Sewing Machine menu for bowstrings, armor linings, and fiber/leather bindings. */
public class SewingMachineMenu extends BaseStationMenu {
    public static final int SLOT_FABRIC = 0;
    public static final int SLOT_SPOOL = 1;
    public static final int SLOT_WAX = 2;

    private final Container inputContainer;
    private final ResultContainer resultContainer = new ResultContainer();
    private final @Nullable SewingMachineBlockEntity blockEntity;
    private final List<PartDef> parts;
    private int selectedIndex;

    public SewingMachineMenu(int containerId, Inventory playerInv) {
        this(containerId, playerInv, null);
    }

    public SewingMachineMenu(int containerId, Inventory playerInv, @Nullable SewingMachineBlockEntity be) {
        super(ModContent.SEWING_MACHINE_MENU, containerId, playerInv, 3, 3, 84);
        this.blockEntity = be;
        TinkerDataRegistry reg = TinkerDataRegistry.instance();
        reg.ensureLoadedFromClasspath();
        this.parts = reg.partsForStation(StationType.SEWING_MACHINE);
        this.selectedIndex = resolveIndex(be == null ? "barelytinkered:bowstring" : be.selectedPartId());

        this.inputContainer = new SimpleContainer(3) {
            @Override public void setChanged() {
                super.setChanged();
                if (ready) SewingMachineMenu.this.slotsChanged(this);
            }
        };
        if (be != null) {
            for (int i = 0; i < 3; i++) {
                this.inputContainer.setItem(i, be.getItem(i).copy());
            }
        }

        this.addDataSlot(new DataSlot() {
            @Override public int get() { return selectedIndex; }
            @Override public void set(int val) {
                selectedIndex = Math.max(0, Math.min(parts.size() - 1, val));
                updatePreview();
            }
        });

        this.addSlot(new Slot(inputContainer, SLOT_FABRIC, 83, 23) {
            @Override public boolean mayPlace(ItemStack stack) {
                return TinkerItemTags.findMaterial(stack).isPresent();
            }
        });
        this.addSlot(new Slot(inputContainer, SLOT_SPOOL, 83, 49) {
            @Override public boolean mayPlace(ItemStack stack) {
                return stack.is(ModContent.item("thread_spool")) || stack.is(Items.STRING);
            }
        });
        this.addSlot(new Slot(inputContainer, SLOT_WAX, 103, 49) {
            @Override public boolean mayPlace(ItemStack stack) {
                return stack.is(ModContent.item("beeswax_resin")) || stack.is(Items.HONEYCOMB);
            }
        });
        this.addSlot(new Slot(resultContainer, 0, 144, 34) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public void onTake(Player player, ItemStack taken) {
                com.itmecasey.barelytinkered.data.TinkerSounds.play(player, com.itmecasey.barelytinkered.data.TinkerSounds.SEWING_MACHINE);
                consumeCraft();
                com.itmecasey.barelytinkered.script.ScriptHooks.partCrafted(player, "sewing_machine", taken);
                super.onTake(player, taken);
            }
        });

        addPlayerSlots(playerInv, 8, 84);
        ready = true;
        updatePreview();
    }

    private int resolveIndex(String id) {
        for (int i = 0; i < parts.size(); i++) {
            if (parts.get(i).id().equals(id)) return i;
        }
        return 0;
    }

    public List<PartDef> parts() { return parts; }
    public int selectedIndex() { return selectedIndex; }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= 0 && id < parts.size()) {
            this.selectedIndex = id;
            if (blockEntity != null) {
                blockEntity.setSelectedPartId(parts.get(id).id());
            }
            updatePreview();
            return true;
        }
        return false;
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        syncToBlockEntity(inputContainer, blockEntity, 3);
        updatePreview();
    }

    private void updatePreview() {
        if (parts.isEmpty()) {
            resultContainer.setItem(0, ItemStack.EMPTY);
            return;
        }
        ItemStack fabric = inputContainer.getItem(SLOT_FABRIC);
        boolean hasSpool = !inputContainer.getItem(SLOT_SPOOL).isEmpty();
        var matOpt = TinkerItemTags.findMaterial(fabric);
        if (matOpt.isEmpty()) {
            resultContainer.setItem(0, ItemStack.EMPTY);
            return;
        }
        PartDef part = parts.get(selectedIndex);
        var res = StationServices.tryCraftPart(StationType.SEWING_MACHINE, part.id(), matOpt.get().id(), fabric.getCount(), false, hasSpool, TinkerDataRegistry.instance());
        resultContainer.setItem(0, res.map(r -> TinkerStacks.createPartStack(r.part().partId(), r.part().materialId())).orElse(ItemStack.EMPTY));
    }

    private void consumeCraft() {
        if (parts.isEmpty()) return;
        PartDef part = parts.get(selectedIndex);
        inputContainer.removeItem(SLOT_FABRIC, part.materialCost());
        inputContainer.removeItem(SLOT_SPOOL, 1);
        if (!inputContainer.getItem(SLOT_WAX).isEmpty()) {
            inputContainer.removeItem(SLOT_WAX, 1);
        }
        slotsChanged(inputContainer);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        syncToBlockEntity(inputContainer, blockEntity, 3);
    }

    @Override
    public boolean stillValid(Player player) {
        return blockEntity == null || blockEntity.stillValid(player);
    }
}
