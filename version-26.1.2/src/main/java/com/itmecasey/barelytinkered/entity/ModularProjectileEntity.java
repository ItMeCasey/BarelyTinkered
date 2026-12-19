package com.itmecasey.barelytinkered.entity;

import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.core.GearInstanceData;
import com.itmecasey.barelytinkered.core.GearType;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import com.itmecasey.barelytinkered.hook.TinkerHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

/** Modular projectile carrying assembled gear/ammo stats and augments (arrows, bolts, knives, javelins). */
public class ModularProjectileEntity extends AbstractArrow {
    private ItemStack sourceStack = ItemStack.EMPTY;
    private boolean returnToThrower;
    private double cachedBaseDamage = 2.0;
    private byte cachedPierceLevel = 0;

    public ModularProjectileEntity(EntityType<? extends ModularProjectileEntity> type, Level level) {
        super(type, level);
    }

    public ModularProjectileEntity(Level level, LivingEntity shooter, ItemStack pickupStack, ItemStack weaponStack) {
        super(ModContent.MODULAR_PROJECTILE, shooter, level, pickupStack, weaponStack);
        this.sourceStack = weaponStack.isEmpty() ? pickupStack.copy() : weaponStack.copy();
        TinkerStacks.readGear(this.sourceStack).ifPresent(gear -> {
            double dmg = gear.stats().attackDamage();
            if (gear.gearType() == GearType.JAVELIN) {
                dmg += 3.0;
                this.returnToThrower = true;
            } else if (gear.gearType() == GearType.THROWING_KNIFE) {
                dmg += 1.5;
            } else if (gear.gearType() == GearType.BOLT) {
                dmg += 2.0;
            }
            this.cachedBaseDamage = Math.max(2.0, dmg);
            this.setBaseDamage(this.cachedBaseDamage);
            int serrated = gear.augments().getOrDefault("barelytinkered:serrated_edge", 0);
            if (serrated > 0) {
                this.cachedPierceLevel = (byte) Math.min(4, serrated);
            }
            if (gear.augments().containsKey("barelytinkered:thermal_core")) {
                this.igniteForSeconds(5);
            }
        });
    }

    public double cachedBaseDamage() {
        return cachedBaseDamage;
    }

    public void setCachedBaseDamage(double dmg) {
        this.cachedBaseDamage = dmg;
        this.setBaseDamage(dmg);
    }

    @Override
    public byte getPierceLevel() {
        return cachedPierceLevel > 0 ? cachedPierceLevel : super.getPierceLevel();
    }

    public ItemStack sourceStack() {
        return sourceStack;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        if (level() instanceof ServerLevel && target instanceof LivingEntity living && getOwner() instanceof LivingEntity attacker) {
            TinkerStacks.readGear(sourceStack).ifPresent(gear ->
                    TinkerHooks.applyCombatAugments(sourceStack, gear, attacker, living, (float) cachedBaseDamage, true));
        }
        if (returnToThrower && !level().isClientSide() && getOwner() != null) {
            playSound(SoundEvents.TRIDENT_RETURN, 0.8F, 1.1F);
        }
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return sourceStack.isEmpty() ? new ItemStack(ModContent.item("arrow")) : sourceStack.copyWithCount(1);
    }
}
