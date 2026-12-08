package com.itmecasey.barelytinkered.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Forging Anvil tool item required for shaping hot metal parts and alloys. */
public class ForgingHammerItem extends Item {
    public ForgingHammerItem(Properties properties) {
        super(properties.stacksTo(1).durability(256));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> out, TooltipFlag flag) {
        out.add(Component.literal("Used in the Forging Anvil to shape metal parts & alloys").withStyle(ChatFormatting.GRAY));
    }
}
