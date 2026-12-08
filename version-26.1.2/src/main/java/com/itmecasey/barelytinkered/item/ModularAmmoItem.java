package com.itmecasey.barelytinkered.item;

import com.itmecasey.barelytinkered.core.GearType;
import com.itmecasey.barelytinkered.entity.ModularProjectileEntity;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Batch-crafted modular Arrows and Bolts with material-driven tip/shaft stats. */
public class ModularAmmoItem extends ArrowItem {
    private final GearType gearType;

    public ModularAmmoItem(GearType gearType, Properties properties) {
        super(properties.stacksTo(64));
        this.gearType = gearType;
    }

    public GearType gearType() {
        return gearType;
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack ammo, LivingEntity shooter, @Nullable ItemStack weapon) {
        return new ModularProjectileEntity(level, shooter, ammo.copyWithCount(1), weapon == null ? ammo : weapon);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        TinkerTooltips.appendGearTooltip(stack, out);
    }
}
