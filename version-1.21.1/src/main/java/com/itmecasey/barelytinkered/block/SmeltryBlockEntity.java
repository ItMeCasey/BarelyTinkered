package com.itmecasey.barelytinkered.block;

import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.core.AlloyRecipeDef;
import com.itmecasey.barelytinkered.core.StationServices;
import com.itmecasey.barelytinkered.core.StationServices.AlloyInputSlot;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import com.itmecasey.barelytinkered.data.TinkerItemTags;
import com.itmecasey.barelytinkered.menu.SmeltryMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Smeltry block entity: two ingot slots, a fuel slot and an output slot. Like a furnace it works by itself: when the ingots match an alloy
 * recipe, there is fuel and the output has room, it counts up the recipe's duration and then makes the alloy, using up the ingots and one fuel.
 */
public class SmeltryBlockEntity extends StationBlockEntity {
    public static final int SLOT_IN_A = 0;
    public static final int SLOT_IN_B = 1;
    public static final int SLOT_FUEL = 2;
    public static final int SLOT_OUT = 3;

    private int progress;
    private int total;

    public SmeltryBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.SMELTRY_BE, pos, state, 4);
    }

    public int progress() {
        return progress;
    }

    public int total() {
        return total;
    }

    public static boolean isFuel(ItemStack stack) {
        return stack.is(ItemTags.COALS) || stack.is(Items.BLAZE_POWDER) || stack.is(Items.REDSTONE);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SmeltryBlockEntity be) {
        be.tick();
    }

    private void tick() {
        TinkerDataRegistry reg = TinkerDataRegistry.instance();
        reg.ensureLoadedFromClasspath();
        AlloyRecipeDef recipe = currentRecipe(reg);
        if (recipe == null || !canHold(recipe)) {
            if (progress != 0 || total != 0) {
                progress = 0;
                total = 0;
                setChanged();
            }
            return;
        }
        if (total != recipe.duration()) {
            total = recipe.duration();
            progress = 0;
        }
        progress++;
        if (progress >= total) {
            finish(recipe);
            progress = 0;
            total = 0;
            setChanged();
        } else if ((progress & 15) == 0) {
            setChanged();
        }
    }

    /** The alloy the two ingot slots make right now (with fuel in the fuel slot), or null. */
    @Nullable
    private AlloyRecipeDef currentRecipe(TinkerDataRegistry reg) {
        List<AlloyInputSlot> slots = new ArrayList<>(2);
        for (int s : new int[] {SLOT_IN_A, SLOT_IN_B}) {
            ItemStack st = getItem(s);
            if (!st.isEmpty()) {
                slots.add(new AlloyInputSlot(TinkerItemTags.itemId(st), TinkerItemTags.itemTags(st), st.getCount()));
            }
        }
        return StationServices.findMatchingAlloy(slots, isFuel(getItem(SLOT_FUEL)), reg).orElse(null);
    }

    private Item resultItem(AlloyRecipeDef recipe) {
        return BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(recipe.resultItem()));
    }

    private boolean canHold(AlloyRecipeDef recipe) {
        ItemStack out = getItem(SLOT_OUT);
        if (out.isEmpty()) {
            return true;
        }
        return out.is(resultItem(recipe)) && out.getCount() + recipe.resultCount() <= out.getMaxStackSize();
    }

    private void finish(AlloyRecipeDef recipe) {
        for (AlloyRecipeDef.IngredientSpec req : recipe.inputs()) {
            for (int s : new int[] {SLOT_IN_A, SLOT_IN_B}) {
                ItemStack st = getItem(s);
                if (!st.isEmpty() && st.getCount() >= req.count() && req.matches(TinkerItemTags.itemId(st), TinkerItemTags.itemTags(st))) {
                    removeItem(s, req.count());
                    break;
                }
            }
        }
        if (recipe.requiresFlux()) {
            removeItem(SLOT_FUEL, 1);
        }
        ItemStack out = getItem(SLOT_OUT);
        if (out.isEmpty()) {
            setItem(SLOT_OUT, new ItemStack(resultItem(recipe), recipe.resultCount()));
        } else {
            out.grow(recipe.resultCount());
            setItem(SLOT_OUT, out);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Progress", progress);
        tag.putInt("Total", total);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        progress = tag.getInt("Progress");
        total = tag.getInt("Total");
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
