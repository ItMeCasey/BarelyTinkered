package com.itmecasey.barelytinkered.item;

import com.itmecasey.barelytinkered.core.GearInstanceData.PartInstance;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Represents any crafted modular component (tool head, handle, armor plate, bow limb, etc.). */
public class ModularPartItem extends Item {
    private final PartInstance variant;

    public ModularPartItem(Properties properties, PartInstance variant) {
        super(properties.stacksTo(1));
        this.variant = variant;
    }

    public PartInstance variant() {
        return variant;
    }

    @Override
    public Component getName(ItemStack stack) {
        return TinkerStacks.readPart(stack)
                .map(p -> TinkerStacks.formatPartName(p.partId(), p.materialId()))
                .orElseGet(() -> super.getName(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> out, TooltipFlag flag) {
        TinkerStacks.readPart(stack).ifPresent(p -> {
            out.add(Component.literal("Part: " + TinkerStacks.prettyId(p.partId())).withStyle(ChatFormatting.GRAY));
            for (String line : TinkerTooltips.partBonus(com.itmecasey.barelytinkered.core.TinkerDataRegistry.instance(), p).split(", ")) {
                if (!line.isEmpty()) {
                    out.add(Component.literal(line).withStyle(ChatFormatting.AQUA));
                }
            }
        });
    }

}
