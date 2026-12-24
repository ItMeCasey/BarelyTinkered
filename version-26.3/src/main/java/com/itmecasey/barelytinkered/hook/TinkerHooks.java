package com.itmecasey.barelytinkered.hook;

import com.itmecasey.barelytinkered.core.AugmentDef;
import com.itmecasey.barelytinkered.core.GearInstanceData;
import com.itmecasey.barelytinkered.core.GearType;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Gameplay event hooks for broken-state durability, AOE/Vein mining, virtual enchants, combat, and armor ticks. */
public final class TinkerHooks {
    private static final ThreadLocal<Boolean> MINING_GUARD = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final ThreadLocal<Boolean> SCRIPT_HOOK_GUARD = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private static void hurt(LivingEntity target, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (target.level() instanceof net.minecraft.server.level.ServerLevel server) {
            target.hurtServer(server, source, amount);
        }
    }

    private static com.itmecasey.barelytinkered.script.ScriptGameplayHooks.Actions actionsFor(
            Level level, Player player, LivingEntity attacker, LivingEntity target, BlockPos pos) {
        return new com.itmecasey.barelytinkered.script.ScriptGameplayHooks.Actions() {
            @Override
            public void addDamage(double amount) {
                if (target != null && amount > 0 && !SCRIPT_HOOK_GUARD.get()) {
                    SCRIPT_HOOK_GUARD.set(Boolean.TRUE);
                    try {
                        var src = attacker != null ? attacker.damageSources().magic() : target.damageSources().magic();
                        hurt(target, src, (float) amount);
                    } finally {
                        SCRIPT_HOOK_GUARD.set(Boolean.FALSE);
                    }
                }
            }

            @Override
            public void igniteTarget(int seconds) {
                if (target != null && seconds > 0) {
                    target.igniteForSeconds(seconds);
                }
            }

            @Override
            public void healAttacker(double amount) {
                if (attacker != null && amount > 0) {
                    attacker.heal((float) amount);
                }
            }

            @Override
            public void healPlayer(double amount) {
                if (player != null && amount > 0) {
                    player.heal((float) amount);
                }
            }

            @Override
            public void feedPlayer(int nutrition, double saturation) {
                if (player != null) {
                    player.getFoodData().eat(nutrition, (float) saturation);
                }
            }

            @Override
            public void applyEffect(String who, String effectId, int durationTicks, int amplifier) {
                LivingEntity recipient = switch (who == null ? "" : who.toLowerCase(java.util.Locale.ROOT)) {
                    case "target" -> target;
                    case "attacker" -> attacker;
                    default -> player != null ? player : attacker;
                };
                if (recipient == null || effectId == null || effectId.isBlank()) {
                    return;
                }
                var key = net.minecraft.resources.Identifier.tryParse(
                        com.itmecasey.barelytinkered.script.ScriptGameplayHooks.normalizeId(effectId));
                if (key == null) {
                    return;
                }
                net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.get(key).ifPresent(holder ->
                        recipient.addEffect(new MobEffectInstance(holder, Math.max(1, durationTicks), Math.max(0, amplifier))));
            }

            @Override
            public void addXp(int amount) {
                if (amount <= 0) return;
                if (player != null) {
                    player.giveExperiencePoints(amount);
                } else if (level instanceof ServerLevel sl && target != null) {
                    sl.addFreshEntity(new ExperienceOrb(sl, target.getX(), target.getY() + 0.5, target.getZ(), amount));
                }
            }

            @Override
            public void dropItem(String itemId, int count) {
                if (!(level instanceof ServerLevel sl) || count <= 0 || itemId == null || itemId.isBlank()) return;
                var key = net.minecraft.resources.Identifier.tryParse(itemId);
                if (key == null) return;
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(key).ifPresent(item -> {
                    if (item == net.minecraft.world.item.Items.AIR) return;
                    double x = pos != null ? pos.getX() + 0.5 : (target != null ? target.getX() : (player != null ? player.getX() : 0));
                    double y = pos != null ? pos.getY() + 0.5 : (target != null ? target.getY() + 0.5 : (player != null ? player.getY() + 0.5 : 0));
                    double z = pos != null ? pos.getZ() + 0.5 : (target != null ? target.getZ() : (player != null ? player.getZ() : 0));
                    ItemEntity drop = new ItemEntity(sl, x, y, z, new ItemStack(item, count));
                    drop.setDefaultPickUpDelay();
                    sl.addFreshEntity(drop);
                });
            }

            @Override
            public void giveItem(String itemId, int count) {
                if (player == null || count <= 0 || itemId == null || itemId.isBlank()) return;
                var key = net.minecraft.resources.Identifier.tryParse(itemId);
                if (key == null) return;
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(key).ifPresent(item -> {
                    if (item != net.minecraft.world.item.Items.AIR) {
                        player.getInventory().placeItemBackInInventory(new ItemStack(item, count), net.minecraft.util.Prediction.SERVER_ONLY);
                    }
                });
            }
        };
    }

    private static void fireScriptHooks(String hook, GearInstanceData gear, ItemStack stack,
                                        Level level, Player player, LivingEntity attacker, LivingEntity target,
                                        BlockPos pos, String blockId, String slot, double damage, boolean isProjectile) {
        if (gear == null || gear.broken() || level == null || level.isClientSide()
                || !com.itmecasey.barelytinkered.script.ScriptGameplayHooks.hasAny(hook)) {
            return;
        }
        var actions = actionsFor(level, player, attacker, target, pos);
        var view = new com.itmecasey.barelytinkered.script.GearView(gear);
        var base = new com.itmecasey.barelytinkered.script.ScriptGameplayHooks.Context(
                "", hook, 0, player, attacker, target, level, pos, blockId, slot, stack, view, damage, isProjectile, actions);
        for (Map.Entry<String, Integer> tr : gear.stats().traits().entrySet()) {
            if (com.itmecasey.barelytinkered.script.ScriptGameplayHooks.hasListeners(
                    com.itmecasey.barelytinkered.script.ScriptGameplayHooks.KIND_TRAIT, tr.getKey(), hook)) {
                com.itmecasey.barelytinkered.script.ScriptGameplayHooks.fire(
                        com.itmecasey.barelytinkered.script.ScriptGameplayHooks.KIND_TRAIT,
                        tr.getKey(), hook, base.withBinding(tr.getKey(), tr.getValue()));
            }
        }
        for (Map.Entry<String, Integer> aug : gear.augments().entrySet()) {
            if (com.itmecasey.barelytinkered.script.ScriptGameplayHooks.hasListeners(
                    com.itmecasey.barelytinkered.script.ScriptGameplayHooks.KIND_AUGMENT, aug.getKey(), hook)) {
                com.itmecasey.barelytinkered.script.ScriptGameplayHooks.fire(
                        com.itmecasey.barelytinkered.script.ScriptGameplayHooks.KIND_AUGMENT,
                        aug.getKey(), hook, base.withBinding(aug.getKey(), aug.getValue()));
            }
        }
    }

    private TinkerHooks() {}

    /** Damages modular gear without deleting it; at max durability marks gear as broken. */
    public static boolean damageGear(ItemStack stack, int amount, LivingEntity entity) {
        if (amount <= 0) {
            return false;
        }
        var opt = TinkerStacks.readGear(stack);
        if (opt.isEmpty()) {
            return false;
        }
        GearInstanceData gear = opt.get();
        if (gear.gearType().isAmmo()) {
            return false;
        }
        if (gear.broken()) {
            return true;
        }
        if (gear.unbreakable(TinkerDataRegistry.instance())) {
            return true; // Eternal Core at level 5
        }
        if (entity instanceof Player p && p.getAbilities().instabuild) {
            return true;
        }
        int reinforced = gear.stats().traits().getOrDefault("barelytinkered:reinforced", 0);
        if (reinforced > 0 && entity.getRandom().nextFloat() < Math.min(0.45F, 0.12F * reinforced)) {
            return true; // Reinforced chance to negate durability loss
        }
        int max = Math.max(1, stack.getOrDefault(DataComponents.MAX_DAMAGE, gear.stats().maxDurability()));
        int next = Math.min(max, gear.damage() + amount);
        GearInstanceData updated = gear.withDamage(next);
        TinkerStacks.writeGear(stack, updated);
        if (updated.broken() && !entity.level().isClientSide()) {
            com.itmecasey.barelytinkered.script.ScriptHooks.gearBroken(entity, stack, updated);
        }
        return true;
    }

    /** Handles AOE mining (Hammer / Blasting Charge) and Vein Resonator with re-entrancy protection. */
    public static void onBlockBroken(ServerPlayer player, ServerLevel level, BlockPos origin, BlockState originState) {
        if (MINING_GUARD.get()) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        GearInstanceData gear = TinkerStacks.readGear(held).orElse(null);
        if (gear == null || gear.broken() || !gear.gearType().isHarvestTool()) {
            return;
        }
        if (!held.isCorrectToolForDrops(originState)) {
            return;
        }

        MINING_GUARD.set(Boolean.TRUE);
        try {
            int blastLvl = gear.augments().getOrDefault("barelytinkered:blasting_charge", 0);
            int veinLvl = gear.augments().getOrDefault("barelytinkered:vein_resonator", 0);
            int aoeW = gear.stats().nativeAoeWidth();
            int aoeH = gear.stats().nativeAoeHeight();
            int aoeD = gear.stats().nativeAoeDepth();

            if (blastLvl > 0) {
                AugmentDef def = TinkerDataRegistry.instance().getAugment("barelytinkered:blasting_charge").orElse(null);
                if (def != null) {
                    Map<String, Double> params = def.levelParams(blastLvl);
                    // Each Blasting Charge level widens the area by one block on every side of the tool's own size.
                    int radius = params.getOrDefault("radius", (double) blastLvl).intValue();
                    aoeW += 2 * radius;
                    aoeH += 2 * radius;
                }
            }

            if (aoeW > 1 || aoeH > 1 || aoeD > 1) {
                breakAoe(player, level, origin, held, aoeW, aoeH, aoeD);
            } else if (veinLvl > 0) {
                int maxBlocks = switch (veinLvl) {
                    case 1 -> 12;
                    case 2 -> 24;
                    default -> 40;
                };
                breakVein(player, level, origin, originState.getBlock(), held, maxBlocks);
            }
        } finally {
            MINING_GUARD.set(Boolean.FALSE);
        }
        if (com.itmecasey.barelytinkered.script.ScriptGameplayHooks.hasAny("mine")) {
            String blockId = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(originState.getBlock()).toString();
            fireScriptHooks("mine", gear, held, level, player, player, null, origin, blockId, "mainhand", 0.0, false);
        }
    }

    private static void breakAoe(ServerPlayer player, ServerLevel level, BlockPos origin, ItemStack tool, int w, int h, int d) {
        Direction facing = Direction.orderedByNearest(player)[0];
        int rx = w / 2;
        int ry = h / 2;
        for (int depth = 0; depth < d; depth++) {
            for (int a = -rx; a <= rx; a++) {
                for (int b = -ry; b <= ry; b++) {
                    if (depth == 0 && a == 0 && b == 0) continue;
                    BlockPos target = offsetPlane(origin, facing, a, b, depth);
                    tryHarvestExtra(player, level, target, tool);
                }
            }
        }
    }

    private static BlockPos offsetPlane(BlockPos origin, Direction facing, int a, int b, int depth) {
        return switch (facing.getAxis()) {
            case Y -> origin.offset(a, facing == Direction.DOWN ? depth : -depth, b);
            case X -> origin.offset(facing == Direction.EAST ? -depth : depth, b, a);
            case Z -> origin.offset(a, b, facing == Direction.SOUTH ? -depth : depth);
        };
    }

    private static void breakVein(ServerPlayer player, ServerLevel level, BlockPos origin, Block targetBlock, ItemStack tool, int maxBlocks) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        visited.add(origin);
        queue.add(origin);
        int broken = 0;

        while (!queue.isEmpty() && broken < maxBlocks) {
            BlockPos cur = queue.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        BlockPos next = cur.offset(dx, dy, dz);
                        if (!visited.add(next)) continue;
                        BlockState st = level.getBlockState(next);
                        if (st.is(targetBlock)) {
                            if (tryHarvestExtra(player, level, next, tool)) {
                                broken++;
                                queue.add(next);
                                if (broken >= maxBlocks) return;
                            }
                        }
                    }
                }
            }
        }
    }

    private static boolean tryHarvestExtra(ServerPlayer player, ServerLevel level, BlockPos pos, ItemStack tool) {
        GearInstanceData cur = TinkerStacks.readGear(tool).orElse(null);
        if (cur == null || cur.broken()) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0 || !tool.isCorrectToolForDrops(state)) {
            return false;
        }
        return player.gameMode.destroyBlock(pos);
    }

    /** Transforms block drops for Silken Mesh (silk fallback), Prospector Lens (bonus drops), and Thermal Core (auto-smelt). */
    public static List<ItemStack> transformBlockDrops(ServerLevel level, GearInstanceData gear, List<ItemStack> drops, BlockState state) {
        if (gear == null || gear.broken()) {
            return drops;
        }
        boolean silk = gear.augments().containsKey("barelytinkered:silken_mesh");
        int fortune = gear.augments().getOrDefault("barelytinkered:prospector_lens", 0);
        int thermal = gear.augments().getOrDefault("barelytinkered:thermal_core", 0);

        if (silk && state.getBlock().asItem() != net.minecraft.world.item.Items.AIR && drops.stream().noneMatch(s -> s.is(state.getBlock().asItem()))) {
            return List.of(new ItemStack(state.getBlock().asItem()));
        }
        if (thermal > 0) {
            List<ItemStack> smelted = new java.util.ArrayList<>(drops.size());
            for (ItemStack drop : drops) {
                var recipeOpt = level.recipeAccess().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(drop), level);
                if (recipeOpt.isPresent()) {
                    ItemStack result = recipeOpt.get().value().assemble(new SingleRecipeInput(drop)).copy();
                    result.setCount(drop.getCount() * result.getCount());
                    smelted.add(result);
                } else {
                    smelted.add(drop);
                }
            }
            drops = smelted;
        }
        if (fortune > 0 && !drops.isEmpty()) {
            // a new list, so the caller sees that the drops changed (it keeps the originals when the same list comes back)
            List<ItemStack> boosted = new java.util.ArrayList<>(drops.size());
            for (ItemStack drop : drops) {
                ItemStack copy = drop.copy();
                if (copy.isStackable() && copy.getMaxStackSize() > 1 && level.getRandom().nextFloat() < 0.35F * fortune) {
                    copy.grow(1);
                }
                boosted.add(copy);
            }
            drops = boosted;
        }
        return drops;
    }

    /** Applies melee & projectile augment effects on hit (Thermal fire, Siphoning Fang lifesteal, Serrated bleed, Kinetic boost, Soul Snare). */
    public static void applyCombatAugments(GearInstanceData gear, LivingEntity attacker, LivingEntity target, float baseDamage, boolean isProjectile) {
        applyCombatAugments(ItemStack.EMPTY, gear, attacker, target, baseDamage, isProjectile);
    }

    public static void applyCombatAugments(ItemStack stack, GearInstanceData gear, LivingEntity attacker, LivingEntity target, float baseDamage, boolean isProjectile) {
        if (gear == null || gear.broken()) {
            return;
        }
        int thermal = gear.augments().getOrDefault("barelytinkered:thermal_core", 0);
        if (thermal > 0) {
            target.igniteForSeconds(3 * thermal);
        }
        int siphon = gear.augments().getOrDefault("barelytinkered:siphoning_fang", 0);
        if (siphon > 0) {
            attacker.heal(1.0F * siphon);
        }
        int serrated = gear.augments().getOrDefault("barelytinkered:serrated_edge", 0);
        if (serrated > 0 && !isProjectile) {
            hurt(target, attacker.damageSources().magic(), 0.75F * serrated);
        }
        int kinetic = gear.augments().getOrDefault("barelytinkered:kinetic_capacitor", 0);
        if (kinetic > 0 && attacker.getDeltaMovement().horizontalDistanceSqr() > 0.02) {
            hurt(target, attacker.damageSources().generic(), 1.5F * kinetic);
        }
        fireScriptHooks("attack", gear, stack, attacker.level(), attacker instanceof Player p ? p : null,
                attacker, target, target.blockPosition(), "", "mainhand", baseDamage, isProjectile);
    }

    /** Applies Looting bonus drops / XP orbs when a target is slain with Soul Snare. */
    public static void onEntityKilled(ServerLevel level, LivingEntity killer, LivingEntity victim) {
        ItemStack held = killer.getMainHandItem();
        GearInstanceData gear = TinkerStacks.readGear(held).orElse(null);
        if (gear == null || gear.broken()) {
            return;
        }
        int soul = gear.augments().getOrDefault("barelytinkered:soul_snare", 0);
        if (soul > 0) {
            level.addFreshEntity(new ExperienceOrb(level, victim.getX(), victim.getY() + 0.5, victim.getZ(), 3 * soul));
        }
        fireScriptHooks("kill", gear, held, level, killer instanceof Player p ? p : null,
                killer, victim, victim.blockPosition(), "", "mainhand", 0.0, false);
    }

    /** Fires script {@code hurt} hooks for worn modular armor when a player takes damage. */
    public static void onLivingDamage(LivingEntity victim, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (victim.level().isClientSide() || SCRIPT_HOOK_GUARD.get()
                || !com.itmecasey.barelytinkered.script.ScriptGameplayHooks.hasAny("hurt")) {
            return;
        }
        Player player = victim instanceof Player p ? p : null;
        if (player == null) {
            return;
        }
        LivingEntity attacker = source != null && source.getEntity() instanceof LivingEntity le ? le : null;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getItemBySlot(slot);
            GearInstanceData g = TinkerStacks.readGear(stack).orElse(null);
            if (g != null && !g.broken()) {
                fireScriptHooks("hurt", g, stack, player.level(), player, attacker, player, player.blockPosition(), "", slot.getName(), amount, false);
            }
        }
    }

    /** Per-tick armor & held augment effects: Night Optics and Magnet Coil. */
    public static void onPlayerTick(Player player) {
        Level level = player.level();
        if (level.isClientSide() || level.getGameTime() % 10L != 0L) {
            return;
        }
        TinkerEnchantments.sweep(player);
        // Helmet Night Optics
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        GearInstanceData helmGear = TinkerStacks.readGear(helmet).orElse(null);
        if (helmGear != null && !helmGear.broken() && helmGear.augments().containsKey("barelytinkered:night_optics")) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));
        }

        // Worn-armor augments: the highest level across the four worn pieces counts
        int saturation = 0, slowHunger = 0, swift = 0, spring = 0;
        boolean waterBreathing = false, fireWard = false;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            GearInstanceData g = TinkerStacks.readGear(player.getItemBySlot(slot)).orElse(null);
            if (g == null || g.broken()) {
                continue;
            }
            saturation = Math.max(saturation, g.augments().getOrDefault("barelytinkered:nourishing_weave", 0));
            slowHunger = Math.max(slowHunger, g.augments().getOrDefault("barelytinkered:hunger_ward", 0));
            swift = Math.max(swift, g.augments().getOrDefault("barelytinkered:swift_stride", 0));
            spring = Math.max(spring, g.augments().getOrDefault("barelytinkered:spring_heel", 0));
            waterBreathing |= g.augments().containsKey("barelytinkered:aquatic_lung");
            fireWard |= g.augments().containsKey("barelytinkered:ember_ward");
        }
        // Flight Core on the chestplate grants creative flight; it is taken away again when the piece is removed or breaks
        GearInstanceData chest = TinkerStacks.readGear(player.getItemBySlot(EquipmentSlot.CHEST)).orElse(null);
        boolean flightWorn = chest != null && !chest.broken() && chest.augments().containsKey("barelytinkered:flight_core");
        if (!player.isCreative() && !player.isSpectator()) {
            if (flightWorn && !GearFlight.canFly(player)) {
                GearFlight.allow(player, true);
                player.addTag("barelytinkered_flight");
                player.onUpdateAbilities();
            } else if (!flightWorn && player.entityTags().contains("barelytinkered_flight")) {
                player.removeTag("barelytinkered_flight");
                GearFlight.allow(player, false);
                if (!GearFlight.canFly(player)) {
                    player.getAbilities().flying = false;
                }
                player.onUpdateAbilities();
            }
        }
        if (waterBreathing) {
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 260, 0, true, false, false));
        }
        if (fireWard) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 260, 0, true, false, false));
        }
        if (swift > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, swift - 1, true, false, false));
        }
        if (spring > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 40, spring - 1, true, false, false));
        }
        if (slowHunger > 0 && player.getFoodData().getFoodLevel() > 0) {
            player.getFoodData().eat(0, 0.15F * slowHunger);                 // tops up saturation so food drains more slowly
        }
        if (saturation > 0 && level.getGameTime() % 40L == 0L && player.getFoodData().needsFood()) {
            player.getFoodData().eat(saturation >= 3 ? 2 : 1, 0.5F);        // a small meal every two seconds while hungry
        }

        // Magnet Coil from mainhand, chest, or legs
        int magnetLevel = 0;
        for (ItemStack candidate : List.of(player.getMainHandItem(), player.getItemBySlot(EquipmentSlot.CHEST), player.getItemBySlot(EquipmentSlot.LEGS))) {
            GearInstanceData g = TinkerStacks.readGear(candidate).orElse(null);
            if (g != null && !g.broken()) {
                magnetLevel = Math.max(magnetLevel, g.augments().getOrDefault("barelytinkered:magnet_coil", 0));
            }
        }
        if (magnetLevel > 0) {
            double radius = magnetLevel >= 2 ? 8.0 : 4.5;
            AABB box = player.getBoundingBox().inflate(radius);
            Vec3 center = player.position().add(0, 0.75, 0);
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box)) {
                if (!item.hasPickUpDelay()) {
                    Vec3 pull = center.subtract(item.position()).normalize().scale(0.32);
                    item.setDeltaMovement(pull);
                }
            }
            for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, box)) {
                Vec3 pull = center.subtract(orb.position()).normalize().scale(0.32);
                orb.setDeltaMovement(pull);
            }
        }
        // Script trait/augment tick hooks (every 20 ticks across armor + mainhand)
        if (level.getGameTime() % 20L == 0L && com.itmecasey.barelytinkered.script.ScriptGameplayHooks.hasAny("tick")) {
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND}) {
                ItemStack stack = player.getItemBySlot(slot);
                GearInstanceData g = TinkerStacks.readGear(stack).orElse(null);
                if (g != null && !g.broken()) {
                    fireScriptHooks("tick", g, stack, level, player, player, null, player.blockPosition(), "", slot.getName(), 0.0, false);
                }
            }
        }
    }
}
