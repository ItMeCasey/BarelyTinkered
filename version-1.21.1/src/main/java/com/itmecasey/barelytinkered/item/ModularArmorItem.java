package com.itmecasey.barelytinkered.item;

import com.itmecasey.barelytinkered.core.GearType;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Assembled modular armor piece (helmet, chestplate, leggings, boots). */
public class ModularArmorItem extends ArmorItem {
    private final GearType gearType;

    public ModularArmorItem(GearType gearType, Holder<ArmorMaterial> material, Properties properties) {
        super(material, typeOf(gearType), properties.stacksTo(1).durability(300));
        this.gearType = gearType;
    }

    private static ArmorItem.Type typeOf(GearType gearType) {
        return switch (gearType) {
            case HELMET -> ArmorItem.Type.HELMET;
            case CHESTPLATE -> ArmorItem.Type.CHESTPLATE;
            case LEGGINGS -> ArmorItem.Type.LEGGINGS;
            default -> ArmorItem.Type.BOOTS;
        };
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
    public int getEnchantmentValue() {
        return 15;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> out, TooltipFlag flag) {
        TinkerTooltips.appendGearTooltip(stack, out::add);
    }

    /** A finished sample, so item viewers show a real item instead of an empty one. */
    @Override
    public ItemStack getDefaultInstance() {
        ItemStack sample = com.itmecasey.barelytinkered.data.TinkerSamples.gear(gearType);
        return sample.isEmpty() ? super.getDefaultInstance() : sample;
    }
}
