package com.itmecasey.barelytinkered.item;

import com.itmecasey.barelytinkered.core.GearInstanceData;
import com.itmecasey.barelytinkered.core.GearType;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import com.itmecasey.barelytinkered.entity.ModularProjectileEntity;
import com.itmecasey.barelytinkered.hook.TinkerHooks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Assembled modular harvest tool, melee weapon, or throwable weapon (knife/javelin). */
public class ModularGearItem extends Item {
    private final GearType gearType;

    public ModularGearItem(GearType gearType, Properties properties) {
        super(properties.stacksTo(1).durability(250));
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
                    String label = gear.displayLabel(com.itmecasey.barelytinkered.core.TinkerDataRegistry.instance());
                    return (Component) Component.literal(prefix + label);
                })
                .orElseGet(() -> super.getName(stack));
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        var gear = TinkerStacks.readGear(stack).orElse(null);
        if (gear == null || gear.broken()) {
            return 0.25F;
        }
        return super.getDestroySpeed(stack, state);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity entity) {
        if (!level.isClientSide() && state.getDestroySpeed(level, pos) != 0.0F) {
            TinkerHooks.damageGear(stack, 1, entity);
        }
        return true;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        TinkerStacks.readGear(stack).ifPresent(gear -> {
            if (!gear.broken()) {
                TinkerHooks.applyCombatAugments(stack, gear, attacker, target, (float) gear.stats().attackDamage(), false);
            }
        });
        TinkerHooks.damageGear(stack, 1, attacker);
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (gearType != GearType.THROWING_KNIFE && gearType != GearType.JAVELIN) {
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        }
        ItemStack stack = player.getItemInHand(hand);
        GearInstanceData gear = TinkerStacks.readGear(stack).orElse(null);
        if (gear != null && gear.broken()) {
            return InteractionResultHolder.fail(stack);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 0.8F, 1.1F);
        if (level instanceof ServerLevel serverLevel) {
            ModularProjectileEntity proj = new ModularProjectileEntity(serverLevel, player, stack.copyWithCount(1), stack);
            float vel = gear == null ? 1.8F : (float) (1.75 * gear.stats().projectileVelocity());
            proj.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, vel, 0.8F);
            if (player.getAbilities().instabuild) {
                proj.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            }
            serverLevel.addFreshEntity(proj);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        if (!player.getAbilities().instabuild) {
            TinkerHooks.damageGear(stack, 1, player);
        }
        player.getCooldowns().addCooldown(this, 12);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /**
     * A Trinity Tool does what an axe and a shovel do: strips logs, scrapes and unwaxes copper, makes paths, puts out campfires.
     * The vanilla axe and shovel do the work on a stand-in stack, so every vanilla rule applies, and the tool's own durability pays for it.
     */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (gearType != GearType.TRINITY_TOOL) {
            return super.useOn(context);
        }
        GearInstanceData gear = TinkerStacks.readGear(context.getItemInHand()).orElse(null);
        if (gear != null && gear.broken()) {
            return InteractionResult.PASS;
        }
        BlockHitResult hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), context.getClickedPos(), context.isInside());
        for (Item vanilla : new Item[] {Items.IRON_AXE, Items.IRON_SHOVEL}) {
            UseOnContext inner = new UseOnContext(context.getLevel(), context.getPlayer(), context.getHand(), new ItemStack(vanilla), hit) {};
            InteractionResult result = vanilla.useOn(inner);
            if (result.consumesAction()) {
                if (!context.getLevel().isClientSide() && context.getPlayer() != null) {
                    TinkerHooks.damageGear(context.getItemInHand(), 1, context.getPlayer());
                }
                return result;
            }
        }
        return super.useOn(context);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return super.isFoil(stack) || TinkerStacks.readGear(stack).map(g -> !g.augments().isEmpty()).orElse(false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> out, TooltipFlag flag) {
        TinkerTooltips.appendGearTooltip(stack, out::add);
    }

    public static void handleArmorBreakProtection(ItemStack stack, LivingEntity entity, EquipmentSlot slot) {
        TinkerHooks.damageGear(stack, 1, entity);
    }

    /** A finished sample, so item viewers show a real item instead of an empty one. */
    @Override
    public ItemStack getDefaultInstance() {
        ItemStack sample = com.itmecasey.barelytinkered.data.TinkerSamples.gear(gearType);
        return sample.isEmpty() ? super.getDefaultInstance() : sample;
    }
}
