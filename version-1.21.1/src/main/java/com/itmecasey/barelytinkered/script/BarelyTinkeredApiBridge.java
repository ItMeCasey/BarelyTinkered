package com.itmecasey.barelytinkered.script;

import com.itmecasey.barelytinkered.api.ApiBackend;
import com.itmecasey.barelytinkered.api.BarelyTinkeredApi;
import com.itmecasey.barelytinkered.api.GearSnapshot;
import com.itmecasey.barelytinkered.api.HookContext;
import com.itmecasey.barelytinkered.api.HookType;
import com.itmecasey.barelytinkered.api.PartSnapshot;
import com.itmecasey.barelytinkered.api.TinkerEvent;
import com.itmecasey.barelytinkered.api.TinkerEventType;
import com.itmecasey.barelytinkered.api.TinkerStackApi;
import com.itmecasey.barelytinkered.core.GearInstanceData;
import com.itmecasey.barelytinkered.core.GearInstanceData.PartInstance;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.world.item.ItemStack;

/**
 * Internal bridge connecting the public {@code com.itmecasey.barelytinkered.api} package to the runtime implementation.
 */
final class BarelyTinkeredApiBridge {
    private static final ApiBackend API_BACKEND = new ApiBackend() {
        @Override
        public String add(String group, String json) {
            return switch (group) {
                case GROUP_MATERIALS -> TinkerScripts.API.addMaterial(json);
                case GROUP_PARTS -> TinkerScripts.API.addPart(json);
                case GROUP_GEAR_TYPES -> TinkerScripts.API.addGearType(json);
                case GROUP_ASSEMBLIES -> TinkerScripts.API.addAssembly(json);
                case GROUP_AUGMENTS -> TinkerScripts.API.addAugment(json);
                case GROUP_ALLOYS -> TinkerScripts.API.addAlloy(json);
                default -> "unknown group " + group;
            };
        }

        @Override
        public boolean remove(String group, String id) {
            String kind = switch (group) {
                case GROUP_MATERIALS -> "material";
                case GROUP_PARTS -> "part";
                case GROUP_GEAR_TYPES -> "gear_type";
                case GROUP_ASSEMBLIES -> "assembly";
                case GROUP_AUGMENTS -> "augment";
                case GROUP_ALLOYS -> "alloy";
                default -> "";
            };
            return !kind.isEmpty() && TinkerScripts.API.remove(kind, id);
        }

        @Override
        public List<String> list(String group) {
            return switch (group) {
                case GROUP_MATERIALS -> TinkerScripts.API.materials();
                case GROUP_PARTS -> TinkerScripts.API.parts();
                case GROUP_GEAR_TYPES -> TinkerScripts.API.gearTypes();
                case GROUP_ASSEMBLIES -> TinkerScripts.API.assemblies();
                case GROUP_AUGMENTS -> TinkerScripts.API.augments();
                case GROUP_ALLOYS -> TinkerScripts.API.alloys();
                default -> List.of();
            };
        }

        @Override
        public boolean has(String group, String id) {
            return switch (group) {
                case GROUP_MATERIALS -> TinkerScripts.API.hasMaterial(id);
                case GROUP_PARTS -> TinkerScripts.API.hasPart(id);
                case GROUP_GEAR_TYPES -> TinkerScripts.API.hasGearType(id);
                case GROUP_ASSEMBLIES -> TinkerScripts.API.hasAssembly(id);
                case GROUP_AUGMENTS -> TinkerScripts.API.hasAugment(id);
                case GROUP_ALLOYS -> TinkerScripts.API.alloys().contains(id);
                default -> false;
            };
        }

        @Override
        public int materialTier(String id) {
            return TinkerScripts.API.materialTier(id);
        }

        @Override
        public void onTrait(String traitId, HookType hook, Consumer<HookContext> listener) {
            if (hook == null || listener == null) return;
            ScriptGameplayHooks.onTrait(traitId, hook.id(), ctx -> listener.accept(toHookContext(ctx, hook)));
        }

        @Override
        public void onAugment(String augmentId, HookType hook, Consumer<HookContext> listener) {
            if (hook == null || listener == null) return;
            ScriptGameplayHooks.onAugment(augmentId, hook.id(), ctx -> listener.accept(toHookContext(ctx, hook)));
        }

        @Override
        public void onEvent(TinkerEventType type, Consumer<TinkerEvent> listener) {
            if (type == null || listener == null) return;
            ScriptEvents.on(type.id(), e -> listener.accept(new TinkerEvent(
                    type, e.player, e.playerName, e.stack, e.station, e.partId, e.materialId, e.augmentId, e.gearType)));
        }
    };

    private static final TinkerStackApi.Backend STACK_BACKEND = new TinkerStackApi.Backend() {
        @Override
        public Optional<PartSnapshot> readPart(ItemStack stack) {
            return TinkerStacks.readPart(stack).map(p -> new PartSnapshot(p.partId(), p.materialId()));
        }

        @Override
        public Optional<GearSnapshot> readGear(ItemStack stack) {
            return TinkerStacks.readGear(stack).map(BarelyTinkeredApiBridge::toGearSnapshot);
        }

        @Override
        public ItemStack createPart(String partId, String materialId) {
            return TinkerStacks.createPartStack(partId, materialId);
        }

        @Override
        public ItemStack createAugment(String augmentId) {
            return TinkerScripts.API.makeAugment(augmentId);
        }

        @Override
        public ItemStack createGear(String gearType, List<PartSnapshot> parts, Map<String, Integer> augments) {
            if (parts == null || parts.isEmpty()) {
                return ItemStack.EMPTY;
            }
            List<PartInstance> list = new ArrayList<>(parts.size());
            for (PartSnapshot p : parts) {
                list.add(new PartInstance(p.partId(), p.materialId()));
            }
            return TinkerScripts.API.makeGear(gearType, list, augments);
        }

        @Override
        public ItemStack createGearFromJson(String json) {
            return TinkerScripts.API.makeGearFromJson(json);
        }
    };

    private BarelyTinkeredApiBridge() {}

    static void install() {
        TinkerStackApi.installBackend(STACK_BACKEND);
        BarelyTinkeredApi.installBackend(API_BACKEND);
    }

    private static GearSnapshot toGearSnapshot(GearInstanceData g) {
        List<PartSnapshot> parts = new ArrayList<>(g.parts().size());
        for (PartInstance p : g.parts()) {
            parts.add(new PartSnapshot(p.partId(), p.materialId()));
        }
        var s = g.stats();
        return new GearSnapshot(
                g.effectiveGearId(), g.gearType().itemId(), parts, g.augments(), s.traits(),
                g.damage(), s.maxDurability(), g.broken(), g.totalUpgradeSlots(),
                s.miningSpeed(), s.miningLevel(), s.attackDamage(), s.attackSpeed(),
                s.armor(), s.toughness(), s.nativeAoeWidth(), s.nativeAoeHeight(), s.nativeAoeDepth()
        );
    }

    private static HookContext toHookContext(ScriptGameplayHooks.Context ctx, HookType hook) {
        GearSnapshot gear = null;
        if (ctx.stack instanceof ItemStack st) {
            gear = TinkerStacks.readGear(st).map(BarelyTinkeredApiBridge::toGearSnapshot).orElse(null);
        }
        HookContext.HookActions actions = new HookContext.HookActions() {
            @Override public void addDamage(double amount) { ctx.addDamage(amount); }
            @Override public void igniteTarget(int seconds) { ctx.igniteTarget(seconds); }
            @Override public void healAttacker(double amount) { ctx.healAttacker(amount); }
            @Override public void healPlayer(double amount) { ctx.healPlayer(amount); }
            @Override public void feedPlayer(int nutrition, double saturation) { ctx.feedPlayer(nutrition, saturation); }
            @Override public void applyEffect(String who, String effectId, int durationTicks, int amplifier) { ctx.applyEffect(who, effectId, durationTicks, amplifier); }
            @Override public void addXp(int amount) { ctx.addXp(amount); }
            @Override public void dropItem(String itemId, int count) { ctx.dropItem(itemId, count); }
            @Override public void giveItem(String itemId, int count) { ctx.giveItem(itemId, count); }
        };
        return new HookContext(
                ctx.id, hook, ctx.level, ctx.player, ctx.attacker, ctx.target, ctx.world,
                ctx.pos, ctx.blockId, ctx.slot, ctx.stack, gear, ctx.damage, ctx.isProjectile, actions
        );
    }
}
