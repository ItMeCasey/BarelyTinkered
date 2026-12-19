package com.itmecasey.barelytinkered.item;

import com.itmecasey.barelytinkered.core.GearType;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** Assembled modular armor piece (helmet, chestplate, leggings, boots). */
public class ModularArmorItem extends Item {
    private final GearType gearType;

    public ModularArmorItem(GearType gearType, Properties properties) {
        super(properties.stacksTo(1).durability(300).component(DataComponents.EQUIPPABLE, TinkerStacks.armorEquipment(gearType)));
        this.gearType = gearType;
    }

    public GearType gearType() {
        return gearType;
    }

    @Override
    public Component getName(ItemStack stack) {
        return TinkerStacks.readGear(stack)
                .map(gear -> {
                    String prefix = gear.parts().isEmpty() ? "" : TinkerStacks.prettyId(gear.parts().get(0).materialId()) + " ";
                    return (Component) Component.literal(prefix + gear.displayLabel(com.itmecasey.barelytinkered.core.TinkerDataRegistry.instance()));
                })
                .orElseGet(() -> super.getName(stack));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return super.isFoil(stack) || TinkerStacks.readGear(stack).map(g -> !g.augments().isEmpty()).orElse(false);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        TinkerTooltips.appendGearTooltip(stack, out);
    }

    /** A finished sample, so item viewers show a real item instead of an empty one. */
    @Override
    public ItemStack getDefaultInstance() {
        ItemStack sample = com.itmecasey.barelytinkered.data.TinkerSamples.gear(gearType);
        return sample.isEmpty() ? super.getDefaultInstance() : sample;
    }
}
