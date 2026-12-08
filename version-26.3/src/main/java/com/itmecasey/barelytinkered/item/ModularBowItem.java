package com.itmecasey.barelytinkered.item;

import com.itmecasey.barelytinkered.core.GearInstanceData;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import com.itmecasey.barelytinkered.entity.ModularProjectileEntity;
import com.itmecasey.barelytinkered.hook.TinkerHooks;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Modular Bow with data-driven draw speed, projectile velocity, and augment propagation. */
public class ModularBowItem extends BowItem {
    public ModularBowItem(Properties properties) {
        super(properties.stacksTo(1).durability(384));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack bow = player.getItemInHand(hand);
        if (TinkerStacks.readGear(bow).map(GearInstanceData::broken).orElse(false)) {
            return InteractionResult.FAIL;
        }
        return super.use(level, player, hand);
    }

    @Override
    public boolean releaseUsing(ItemStack bow, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        GearInstanceData gear = TinkerStacks.readGear(bow).orElse(null);
        if (gear != null && gear.broken()) {
            return false;
        }
        ItemStack ammo = player.getProjectile(bow);
        boolean infinite = player.getAbilities().instabuild;
        if (ammo.isEmpty() && !infinite) {
            return false;
        }
        int used = this.getUseDuration(bow, entity) - timeLeft;
        double drawMult = gear == null ? 1.0 : gear.stats().drawSpeed();
        float power = getPowerForTime((int) Math.round(used / Math.max(0.4, drawMult)));
        if (power < 0.1F) {
            return false;
        }
        if (ammo.isEmpty()) {
            ammo = new ItemStack(net.minecraft.world.item.Items.ARROW);
        }
        if (level instanceof ServerLevel serverLevel) {
            float vel = power * 3.0F * (gear == null ? 1.0F : (float) gear.stats().projectileVelocity());
            ModularProjectileEntity proj = new ModularProjectileEntity(serverLevel, player, ammo.copyWithCount(1), bow);
            if (ammo.getItem() instanceof ModularAmmoItem) {
                TinkerStacks.readGear(ammo).ifPresent(ag -> proj.setCachedBaseDamage(proj.cachedBaseDamage() + ag.stats().attackDamage() * 0.5));
            }
            proj.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, vel, 1.0F);
            if (power == 1.0F) {
                proj.setCritArrow(true);
            }
            if (infinite) {
                proj.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            }
            serverLevel.addFreshEntity(proj);
            TinkerHooks.damageGear(bow, 1, player);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F / (level.getRandom().nextFloat() * 0.4F + 1.2F) + power * 0.5F);
        if (!infinite) {
            ammo.shrink(1);
            if (ammo.isEmpty()) {
                player.getInventory().removeItem(ammo);
            }
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        TinkerTooltips.appendGearTooltip(stack, out);
    }

    /** A finished sample, so item viewers show a real item instead of an empty one. */
    @Override
    public ItemStack getDefaultInstance() {
        ItemStack sample = com.itmecasey.barelytinkered.data.TinkerSamples.gear(com.itmecasey.barelytinkered.core.GearType.BOW);
        return sample.isEmpty() ? super.getDefaultInstance() : sample;
    }
}
