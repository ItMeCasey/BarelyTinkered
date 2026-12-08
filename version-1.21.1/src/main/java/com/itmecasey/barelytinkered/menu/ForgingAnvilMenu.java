package com.itmecasey.barelytinkered.menu;

import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.block.ForgingAnvilBlockEntity;
import com.itmecasey.barelytinkered.core.AlloyRecipeDef;
import com.itmecasey.barelytinkered.core.PartDef;
import com.itmecasey.barelytinkered.core.StationServices;
import com.itmecasey.barelytinkered.core.StationServices.AlloyInputSlot;
import com.itmecasey.barelytinkered.core.StationType;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import com.itmecasey.barelytinkered.data.TinkerItemTags;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import com.itmecasey.barelytinkered.item.ForgingHammerItem;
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

/** Forging Anvil menu: shapes metal parts and blends alloys using a Forging Hammer + Flux/Coal. */
public class ForgingAnvilMenu extends BaseStationMenu {
    public static final int SLOT_IN_A = 0;
    public static final int SLOT_IN_B = 1;
    public static final int SLOT_HAMMER = 2;
    public static final int SLOT_FLUX = 3;

    private final Container inputContainer;
    private final ResultContainer resultContainer = new ResultContainer();
    private final @Nullable ForgingAnvilBlockEntity blockEntity;
    private final List<PartDef> parts;
    private final List<AlloyRecipeDef> alloys;
    private int selectedIndex; // 0..parts.size()-1 = parts; >= parts.size() = alloys

    public ForgingAnvilMenu(int containerId, Inventory playerInv) {
        this(containerId, playerInv, null);
    }

    public ForgingAnvilMenu(int containerId, Inventory playerInv, @Nullable ForgingAnvilBlockEntity be) {
        super(ModContent.FORGING_ANVIL_MENU, containerId, playerInv, 4, 4, 84);
        this.blockEntity = be;
        TinkerDataRegistry reg = TinkerDataRegistry.instance();
        reg.ensureLoadedFromClasspath();
        this.parts = reg.partsForStation(StationType.FORGING_ANVIL);
        this.alloys = List.copyOf(reg.allAlloys());
        this.selectedIndex = resolveIndex(be == null ? "barelytinkered:pickaxe_head" : be.selectedTargetId());

        this.inputContainer = new SimpleContainer(4) {
            @Override
            public void setChanged() {
                super.setChanged();
                if (ready) ForgingAnvilMenu.this.slotsChanged(this);
            }
        };
        if (be != null) {
            for (int i = 0; i < 4; i++) {
                this.inputContainer.setItem(i, be.getItem(i).copy());
            }
        }

        this.addDataSlot(new DataSlot() {
            @Override public int get() { return selectedIndex; }
            @Override public void set(int val) {
                int max = Math.max(0, parts.size() + alloys.size() - 1);
                selectedIndex = Math.max(0, Math.min(max, val));
                updatePreview();
            }
        });

        this.addSlot(new Slot(inputContainer, SLOT_IN_A, 83, 23));
        this.addSlot(new Slot(inputContainer, SLOT_IN_B, 103, 23));
        this.addSlot(new Slot(inputContainer, SLOT_HAMMER, 83, 49) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof ForgingHammerItem;
            }
        });
        this.addSlot(new Slot(inputContainer, SLOT_FLUX, 103, 49) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return isFluxItem(stack);
            }
        });

        this.addSlot(new Slot(resultContainer, 0, 144, 34) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public void onTake(Player player, ItemStack taken) {
                com.itmecasey.barelytinkered.data.TinkerSounds.play(player, com.itmecasey.barelytinkered.data.TinkerSounds.FORGING_ANVIL);
                consumeCraft();
                com.itmecasey.barelytinkered.script.ScriptHooks.partCrafted(player, "forging_anvil", taken);
                super.onTake(player, taken);
            }
        });

        addPlayerSlots(playerInv, 8, 84);
        ready = true;
        updatePreview();
    }

    private static boolean isFluxItem(ItemStack stack) {
        return stack.is(ItemTags.COALS) || stack.is(Items.BLAZE_POWDER) || stack.is(Items.REDSTONE);
    }

    private int resolveIndex(String id) {
        for (int i = 0; i < parts.size(); i++) {
            if (parts.get(i).id().equals(id)) return i;
        }
        for (int i = 0; i < alloys.size(); i++) {
            if (alloys.get(i).id().equals(id)) return parts.size() + i;
        }
        return 0;
    }

    public List<PartDef> parts() { return parts; }
    public List<AlloyRecipeDef> alloys() { return alloys; }
    public int totalOptions() { return parts.size() + alloys.size(); }
    public int selectedIndex() { return selectedIndex; }
    public boolean isAlloySelected() { return selectedIndex >= parts.size(); }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= 0 && id < totalOptions()) {
            this.selectedIndex = id;
            if (blockEntity != null) {
                String targetId = id < parts.size() ? parts.get(id).id() : alloys.get(id - parts.size()).id();
                blockEntity.setSelectedTargetId(targetId);
            }
            updatePreview();
            return true;
        }
        return false;
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        syncToBlockEntity(inputContainer, blockEntity, 4);
        updatePreview();
    }

    private boolean hasValidHammer() {
        ItemStack h = inputContainer.getItem(SLOT_HAMMER);
        return !h.isEmpty() && h.getItem() instanceof ForgingHammerItem && h.getDamageValue() < h.getMaxDamage();
    }

    private void updatePreview() {
        boolean hasHammer = hasValidHammer();
        boolean hasFlux = !inputContainer.getItem(SLOT_FLUX).isEmpty() && isFluxItem(inputContainer.getItem(SLOT_FLUX));
        TinkerDataRegistry reg = TinkerDataRegistry.instance();

        if (!isAlloySelected() && selectedIndex < parts.size()) {
            ItemStack inA = inputContainer.getItem(SLOT_IN_A);
            var matOpt = TinkerItemTags.findMaterial(inA);
            if (matOpt.isEmpty()) {
                resultContainer.setItem(0, ItemStack.EMPTY);
                return;
            }
            PartDef part = parts.get(selectedIndex);
            var res = StationServices.tryCraftPart(StationType.FORGING_ANVIL, part.id(), matOpt.get().id(), inA.getCount(), hasHammer, hasFlux, reg);
            resultContainer.setItem(0, res.map(r -> TinkerStacks.createPartStack(r.part().partId(), r.part().materialId())).orElse(ItemStack.EMPTY));
        } else if (isAlloySelected()) {
            AlloyRecipeDef target = alloys.get(selectedIndex - parts.size());
            List<AlloyInputSlot> slots = buildAlloySlots();
            var match = StationServices.findMatchingAlloy(slots, hasHammer, hasFlux, reg);
            if (match.isPresent() && match.get().id().equals(target.id())) {
                Item outItem = BuiltInRegistries.ITEM.get(ResourceLocation.parse(target.resultItem()));
                resultContainer.setItem(0, new ItemStack(outItem, target.resultCount()));
            } else {
                resultContainer.setItem(0, ItemStack.EMPTY);
            }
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
        int hammerDamage = 1;
        if (!isAlloySelected() && selectedIndex < parts.size()) {
            PartDef part = parts.get(selectedIndex);
            inputContainer.removeItem(SLOT_IN_A, part.materialCost());
            hammerDamage = Math.max(1, part.materialCost());
            if (!inputContainer.getItem(SLOT_FLUX).isEmpty()) {
                inputContainer.removeItem(SLOT_FLUX, 1);
            }
        } else if (isAlloySelected()) {
            AlloyRecipeDef recipe = alloys.get(selectedIndex - parts.size());
            hammerDamage = recipe.hammerDamage();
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
                inputContainer.removeItem(SLOT_FLUX, 1);
            }
        }

        ItemStack hammer = inputContainer.getItem(SLOT_HAMMER);
        if (!hammer.isEmpty() && hammer.getItem() instanceof ForgingHammerItem) {
            int nextDmg = hammer.getDamageValue() + hammerDamage;
            if (nextDmg >= hammer.getMaxDamage()) {
                inputContainer.setItem(SLOT_HAMMER, ItemStack.EMPTY);
            } else {
                hammer.setDamageValue(nextDmg);
            }
        }
        slotsChanged(inputContainer);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        syncToBlockEntity(inputContainer, blockEntity, 4);
    }

    @Override
    public boolean stillValid(Player player) {
        return blockEntity == null || blockEntity.stillValid(player);
    }
}
