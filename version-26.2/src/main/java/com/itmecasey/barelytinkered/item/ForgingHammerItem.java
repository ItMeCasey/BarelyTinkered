package com.itmecasey.barelytinkered.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** Forging Anvil tool item required for shaping hot metal parts and alloys. */
public class ForgingHammerItem extends Item {
    public ForgingHammerItem(Properties properties) {
        super(properties.stacksTo(1).durability(256));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        out.accept(Component.literal("Used in the Forging Anvil to shape metal parts & alloys").withStyle(ChatFormatting.GRAY));
    }
}
