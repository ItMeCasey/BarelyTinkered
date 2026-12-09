package com.itmecasey.barelytinkered.menu;

import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.block.SmeltryBlockEntity;
import com.itmecasey.barelytinkered.core.AlloyRecipeDef;
import com.itmecasey.barelytinkered.core.StationServices;
import com.itmecasey.barelytinkered.core.StationServices.AlloyInputSlot;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import com.itmecasey.barelytinkered.data.TinkerItemTags;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/** Smeltry menu: melts two kinds of ingot together into an alloy, burning one piece of fuel for each batch. */
public class SmeltryMenu extends BaseStationMenu {
    public static final int SLOT_IN_A = 0;
    public static final int SLOT_IN_B = 1;
    public static final int SLOT_FUEL = 2;

    private final Container inputContainer;
    private final ResultContainer resultContainer = new ResultContainer();
    private final @Nullable SmeltryBlockEntity blockEntity;
    private final List<AlloyRecipeDef> alloys;
    private int selectedIndex;

    public SmeltryMenu(int containerId, Inventory playerInv) {
        this(containerId, playerInv, null);
    }

    public SmeltryMenu(int containerId, Inventory playerInv, @Nullable SmeltryBlockEntity be) {
        super(ModContent.SMELTRY_MENU, containerId, playerInv, 3, 3, 84);
        this.blockEntity = be;
        TinkerDataRegistry reg = TinkerDataRegistry.instance();
        reg.ensureLoadedFromClasspath();
        this.alloys = List.copyOf(reg.allAlloys());
        this.selectedIndex = resolveIndex(be == null ? "" : be.selectedTargetId());

        this.inputContainer = new SimpleContainer(3) {
            @Override
            public void setChanged() {
                super.setChanged();
                if (ready) SmeltryMenu.this.slotsChanged(this);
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
                selectedIndex = Math.max(0, Math.min(Math.max(0, alloys.size() - 1), val));
                updatePreview();
            }
        });

        this.addSlot(new Slot(inputContainer, SLOT_IN_A, 83, 23));
        this.addSlot(new Slot(inputContainer, SLOT_IN_B, 103, 23));
        this.addSlot(new Slot(inputContainer, SLOT_FUEL, 93, 49) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return isFuel(stack);
            }
        });

        this.addSlot(new Slot(resultContainer, 0, 144, 34) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public void onTake(Player player, ItemStack taken) {
                com.itmecasey.barelytinkered.data.TinkerSounds.play(player, com.itmecasey.barelytinkered.data.TinkerSounds.SMELTRY);
                consumeCraft();
                com.itmecasey.barelytinkered.script.ScriptHooks.partCrafted(player, "smeltry", taken);
                super.onTake(player, taken);
            }
        });

        addPlayerSlots(playerInv, 8, 84);
        ready = true;
        updatePreview();
    }

    private static boolean isFuel(ItemStack stack) {
        return stack.is(ItemTags.COALS) || stack.is(Items.BLAZE_POWDER) || stack.is(Items.REDSTONE);
    }

    private int resolveIndex(String id) {
        for (int i = 0; i < alloys.size(); i++) {
            if (alloys.get(i).id().equals(id)) return i;
        }
        return 0;
    }

    public List<AlloyRecipeDef> alloys() { return alloys; }
    public int selectedIndex() { return selectedIndex; }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= 0 && id < alloys.size()) {
            this.selectedIndex = id;
            if (blockEntity != null) {
                blockEntity.setSelectedTargetId(alloys.get(id).id());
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
        if (alloys.isEmpty()) {
            resultContainer.setItem(0, ItemStack.EMPTY);
            return;
        }
        boolean hasFuel = isFuel(inputContainer.getItem(SLOT_FUEL));
        AlloyRecipeDef target = alloys.get(selectedIndex);
        var match = StationServices.findMatchingAlloy(buildAlloySlots(), hasFuel, TinkerDataRegistry.instance());
        if (match.isPresent() && match.get().id().equals(target.id())) {
            Item outItem = BuiltInRegistries.ITEM.get(ResourceLocation.parse(target.resultItem()));
            resultContainer.setItem(0, new ItemStack(outItem, target.resultCount()));
        } else {
            resultContainer.setItem(0, ItemStack.EMPTY);
        }
    }

    private List<AlloyInputSlot> buildAlloySlots() {
        List<AlloyInputSlot> list = new ArrayList<>(2);
        for (int s : new int[]{SLOT_IN_A, SLOT_IN_B}) {
            ItemStack st = inputContainer.getItem(s);
            if (!st.isEmpty()) {
                list.add(new AlloyInputSlot(TinkerItemTags.itemId(st), TinkerItemTags.itemTags(st), st.getCount()));
            }
        }
        return list;
    }

    private void consumeCraft() {
        AlloyRecipeDef recipe = alloys.get(selectedIndex);
        for (AlloyRecipeDef.IngredientSpec req : recipe.inputs()) {
            for (int s : new int[]{SLOT_IN_A, SLOT_IN_B}) {
                ItemStack st = inputContainer.getItem(s);
                if (!st.isEmpty() && st.getCount() >= req.count()
                        && req.matches(TinkerItemTags.itemId(st), TinkerItemTags.itemTags(st))) {
                    inputContainer.removeItem(s, req.count());
                    break;
                }
            }
        }
        if (recipe.requiresFlux()) {
            inputContainer.removeItem(SLOT_FUEL, 1);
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
