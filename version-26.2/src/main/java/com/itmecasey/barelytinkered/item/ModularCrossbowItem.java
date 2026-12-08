package com.itmecasey.barelytinkered.item;

import com.itmecasey.barelytinkered.core.GearInstanceData;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Modular Crossbow supporting modular bolts and standard arrows with broken-state guard. */
public class ModularCrossbowItem extends CrossbowItem {
    public ModularCrossbowItem(Properties properties) {
        super(properties.stacksTo(1).durability(465));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack cb = player.getItemInHand(hand);
        if (TinkerStacks.readGear(cb).map(GearInstanceData::broken).orElse(false)) {
            return InteractionResult.FAIL;
        }
        return super.use(level, player, hand);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        TinkerTooltips.appendGearTooltip(stack, out);
    }

    /** A finished sample, so item viewers show a real item instead of an empty one. */
    @Override
    public ItemStack getDefaultInstance() {
        ItemStack sample = com.itmecasey.barelytinkered.data.TinkerSamples.gear(com.itmecasey.barelytinkered.core.GearType.CROSSBOW);
        return sample.isEmpty() ? super.getDefaultInstance() : sample;
    }
}
