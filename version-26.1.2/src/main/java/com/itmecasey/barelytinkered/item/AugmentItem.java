package com.itmecasey.barelytinkered.item;

import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** Socketable augment item bound to an AugmentDef ID. */
public class AugmentItem extends Item {
    private final String augmentId;

    public AugmentItem(String augmentId, Properties properties) {
        super(properties.stacksTo(16));
        this.augmentId = augmentId;
    }

    public String augmentId() {
        return augmentId;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        TinkerDataRegistry reg = TinkerDataRegistry.instance();
        reg.ensureLoadedFromClasspath();
        reg.getAugment(augmentId).ifPresent(def -> {
            out.accept(Component.literal(def.permanent() ? "Permanent | Slot Cost: " + def.slotCostPerLevel() + " | Slots: +" + def.bonusSlots() : "Max Level: " + def.maxLevel() + " | Slot Cost: " + def.slotCostPerLevel())
                    .withStyle(ChatFormatting.GOLD));
            out.accept(Component.literal("Socket at Assembly Table").withStyle(ChatFormatting.GRAY));
        });
    }
}
