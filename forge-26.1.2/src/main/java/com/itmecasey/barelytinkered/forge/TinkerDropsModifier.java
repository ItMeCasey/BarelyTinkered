package com.itmecasey.barelytinkered.forge;

import com.itmecasey.barelytinkered.hook.TinkerEvents;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

/** Applies Silken Mesh, Thermal Core and Prospector Lens to block drops made with modular gear. Forge has no drops event, so this is a global loot modifier. */
public final class TinkerDropsModifier extends LootModifier {
    public static final MapCodec<TinkerDropsModifier> CODEC = RecordCodecBuilder.mapCodec(inst -> codecStart(inst).apply(inst, TinkerDropsModifier::new));

    public TinkerDropsModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(LootTable table, ObjectArrayList<ItemStack> loot, LootContext context) {
        BlockState state = context.getOptionalParameter(LootContextParams.BLOCK_STATE);
        if (!(context.getOptionalParameter(LootContextParams.TOOL) instanceof ItemStack tool) || state == null) {
            return loot;
        }
        List<ItemStack> changed = TinkerEvents.transformDrops(context.getLevel(), state, tool, loot);
        return changed == loot ? loot : new ObjectArrayList<>(changed);
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
