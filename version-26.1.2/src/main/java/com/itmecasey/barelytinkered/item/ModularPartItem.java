package com.itmecasey.barelytinkered.item;

import com.itmecasey.barelytinkered.data.TinkerStacks;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** Represents any crafted modular component (tool head, handle, armor plate, bow limb, etc.). */
public class ModularPartItem extends Item {
    public ModularPartItem(Properties properties) {
        super(properties.stacksTo(16));
    }

    @Override
    public Component getName(ItemStack stack) {
        return TinkerStacks.readPart(stack)
                .map(p -> TinkerStacks.formatPartName(p.partId(), p.materialId()))
                .orElseGet(() -> super.getName(stack));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        TinkerStacks.readPart(stack).ifPresent(p -> {
            out.accept(Component.literal("Part: " + TinkerStacks.prettyId(p.partId())).withStyle(ChatFormatting.GRAY));
            for (String line : TinkerTooltips.partBonus(com.itmecasey.barelytinkered.core.TinkerDataRegistry.instance(), p).split(", ")) {
                if (!line.isEmpty()) {
                    out.accept(Component.literal(line).withStyle(ChatFormatting.AQUA));
                }
            }
        });
    }

    /** A finished sample, so item viewers show a real item instead of an empty one. */
    @Override
    public ItemStack getDefaultInstance() {
        ItemStack sample = com.itmecasey.barelytinkered.data.TinkerSamples.part();
        return sample.isEmpty() ? super.getDefaultInstance() : sample;
    }
}
