package com.itmecasey.barelytinkered.api;

import static org.junit.jupiter.api.Assertions.*;

import com.itmecasey.barelytinkered.core.GearInstanceData.PartInstance;
import com.itmecasey.barelytinkered.core.StationServices;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import com.itmecasey.barelytinkered.script.ScriptContent;
import com.itmecasey.barelytinkered.script.ScriptEvents;
import com.itmecasey.barelytinkered.script.ScriptGameplayHooks;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BarelyTinkeredApiTest {
    private final TinkerDataRegistry registry = TinkerDataRegistry.instance();

    private ApiBackend testBackend() {
        return new ApiBackend() {
            @Override
            public String add(String group, String json) {
                String err = ScriptContent.add(group, json);
                if (err.isEmpty()) {
                    registry.refresh();
                }
                return err;
            }

            @Override
            public boolean remove(String group, String id) {
                boolean ok = ScriptContent.remove(group, id);
                if (ok) {
                    registry.refresh();
                }
                return ok;
            }

            @Override
            public List<String> list(String group) {
                return switch (group) {
                    case GROUP_MATERIALS -> registry.allMaterials().stream().map(m -> m.id()).toList();
                    case GROUP_PARTS -> registry.allParts().stream().map(p -> p.id()).toList();
                    case GROUP_GEAR_TYPES -> registry.allGearTypes().stream().map(g -> g.id()).toList();
                    case GROUP_ASSEMBLIES -> registry.allAssemblies().stream().map(a -> a.id()).toList();
                    case GROUP_AUGMENTS -> registry.allAugments().stream().map(a -> a.id()).toList();
                    case GROUP_ALLOYS -> registry.allAlloys().stream().map(a -> a.id()).toList();
                    default -> List.of();
                };
            }

            @Override
            public boolean has(String group, String id) {
                return list(group).contains(id);
            }

            @Override
            public int materialTier(String id) {
                return registry.getMaterial(id).map(m -> m.tier()).orElse(-1);
            }

            @Override
            public void onTrait(String traitId, HookType hook, Consumer<HookContext> listener) {
                ScriptGameplayHooks.onTrait(traitId, hook.id(), ctx -> listener.accept(
                        new HookContext(ctx.id, hook, ctx.level, ctx.player, ctx.attacker, ctx.target,
                                ctx.world, ctx.pos, ctx.blockId, ctx.slot, ctx.stack, null, ctx.damage, ctx.isProjectile, null)));
            }

            @Override
            public void onAugment(String augmentId, HookType hook, Consumer<HookContext> listener) {
                ScriptGameplayHooks.onAugment(augmentId, hook.id(), ctx -> listener.accept(
                        new HookContext(ctx.id, hook, ctx.level, ctx.player, ctx.attacker, ctx.target,
                                ctx.world, ctx.pos, ctx.blockId, ctx.slot, ctx.stack, null, ctx.damage, ctx.isProjectile, null)));
            }

            @Override
            public void onEvent(TinkerEventType type, Consumer<TinkerEvent> listener) {
                ScriptEvents.on(type.id(), e -> listener.accept(new TinkerEvent(
                        type, e.player, e.playerName, e.stack, e.station, e.partId, e.materialId, e.augmentId, e.gearType)));
            }
        };
    }

    @BeforeEach
    void setup() {
        BarelyTinkeredApi.resetForTests();
        ScriptContent.clear();
        ScriptEvents.clear();
        ScriptGameplayHooks.clear();
        registry.reloadFromClasspath();
    }

    @AfterEach
    void teardown() {
        BarelyTinkeredApi.resetForTests();
        ScriptContent.clear();
        ScriptEvents.clear();
        ScriptGameplayHooks.clear();
        registry.reloadFromClasspath();
    }

    @Test
    void preInitCallsBufferAndFlushWhenBackendInstalls() {
        assertFalse(BarelyTinkeredApi.isAvailable());
        BarelyTinkeredApi.registerMaterial(MaterialBuilder.create("myaddon:buffered")
                .tier(5)
                .palette("#112233", "#445566", "#778899")
                .ingredientItem("minecraft:emerald")
                .head(800, 9.0, 4, 4.5, 0.1));
        AtomicInteger pluginRuns = new AtomicInteger();
        BarelyTinkeredApi.registerPlugin(new BarelyTinkeredPlugin() {
            @Override public String id() { return "test"; }
            @Override public void register(BarelyTinkeredRegistry r) { pluginRuns.incrementAndGet(); }
        });

        assertTrue(registry.getMaterial("myaddon:buffered").isEmpty());
        BarelyTinkeredApi.installBackend(testBackend());

        assertTrue(BarelyTinkeredApi.isAvailable());
        assertEquals(1, pluginRuns.get());
        assertTrue(BarelyTinkeredApi.hasMaterial("myaddon:buffered"));
        assertEquals(5, BarelyTinkeredApi.materialTier("myaddon:buffered"));
    }

    @Test
    void fluentBuildersRegisterMaterialsPartsWeaponArmorToolAugmentAndAlloy() {
        BarelyTinkeredApi.installBackend(testBackend());

        assertEquals("", BarelyTinkeredApi.registerMaterial(MaterialBuilder.create("myaddon:mythril")
                .tier(4)
                .palette("#1a3b5c", "#3a84b8", "#9be2ff")
                .ingredientTag("c:ingots/mythril")
                .head(900, 10.0, 4, 5.0, 0.2)
                .handle(1.2, 1.1, 1)
                .armorCore(500, 6.0, 3.0, 0.15)));

        assertEquals("", BarelyTinkeredApi.registerPart(PartBuilder.create("myaddon:halberd_head")
                .station(Station.FORGING_ANVIL)
                .category("head")
                .materialCost(3)
                .modelTemplate("spear_tip")
                .statWeights(1.2, 0.8, 1.35, 0.85, 1.0, 1.0)));

        assertEquals("", BarelyTinkeredApi.registerGearType(GearTypeBuilder.create("myaddon:halberd")
                .displayName("Halberd")
                .baseType(BaseGearType.SPEAR)
                .categories("barelytinkered:melee_weapons", "myaddon:halberd")
                .damageBonus(4.0)
                .aoe(1, 1, 1)
                .bonusUpgradeSlots(1)
                .group("Weapons")));

        assertEquals("", BarelyTinkeredApi.registerAssembly(AssemblyBuilder.create("myaddon:halberd", "myaddon:halberd")
                .label("Halberd")
                .group("Weapons")
                .require("myaddon:halberd_head")
                .requireAny("barelytinkered:long_shaft", "barelytinkered:tool_handle")
                .optional("barelytinkered:binding_collar")));

        assertEquals("", BarelyTinkeredApi.registerGearType(GearTypeBuilder.create("myaddon:paladin_helm")
                .displayName("Paladin Helm")
                .baseType(BaseGearType.HELMET)
                .categories("barelytinkered:armor", "myaddon:paladin_armor")
                .armorBonus(2.0)
                .toughnessBonus(1.5)
                .durabilityMultiplier(1.3)
                .group("Armor")));

        assertEquals("", BarelyTinkeredApi.registerAssembly(AssemblyBuilder.create("myaddon:paladin_helm", "myaddon:paladin_helm")
                .label("Paladin Helm")
                .group("Armor")
                .require("barelytinkered:helmet_core")
                .require("barelytinkered:armor_plate")
                .require("barelytinkered:armor_lining")
                .optional("barelytinkered:binding_collar")));

        assertEquals("", BarelyTinkeredApi.registerAugment(AugmentBuilder.create("myaddon:frost_edge")
                .displayItem("minecraft:blue_ice")
                .maxLevel(2)
                .slotCostPerLevel(1)
                .applicableCategories("myaddon:halberd", "barelytinkered:melee_weapons")
                .addLevel(l -> l.attackDamageBonus(2.5))
                .addLevel(l -> l.attackDamageBonus(5.0))));

        assertEquals("", BarelyTinkeredApi.registerAlloy(AlloyBuilder.create("myaddon:mythril_alloy")
                .resultItem("minecraft:iron_ingot", 2)
                .resultMaterial("myaddon:mythril")
                .inputItem("minecraft:lapis_lazuli", 2)
                .inputTag("c:ingots/steel", 1)
                .requiresFlux(true)
                .duration(240)));

        assertTrue(BarelyTinkeredApi.hasPart("myaddon:halberd_head"));
        assertTrue(BarelyTinkeredApi.hasGearType("myaddon:halberd"));
        assertTrue(BarelyTinkeredApi.hasGearType("myaddon:paladin_helm"));
        assertTrue(BarelyTinkeredApi.hasAssembly("myaddon:halberd"));
        assertTrue(BarelyTinkeredApi.hasAugment("myaddon:frost_edge"));
        assertTrue(BarelyTinkeredApi.hasAlloy("myaddon:mythril_alloy"));

        // Assemble custom weapon + socket augment
        var halberd = StationServices.tryAssemble(List.of(
                new PartInstance("myaddon:halberd_head", "myaddon:mythril"),
                new PartInstance("barelytinkered:long_shaft", "barelytinkered:wood")
        ), registry).orElseThrow();
        assertEquals("myaddon:halberd", halberd.gear().effectiveGearId());
        assertEquals("Halberd", halberd.gear().displayLabel(registry));
        var socketed = StationServices.trySocketAugment(halberd.gear(), "myaddon:frost_edge", registry).orElseThrow();
        assertEquals(halberd.gear().stats().attackDamage() + 2.5, socketed.stats().attackDamage(), 0.01);

        // Assemble custom armor
        var helm = StationServices.tryAssemble(List.of(
                new PartInstance("barelytinkered:helmet_core", "myaddon:mythril"),
                new PartInstance("barelytinkered:armor_plate", "barelytinkered:steel"),
                new PartInstance("barelytinkered:armor_lining", "barelytinkered:leather")
        ), registry).orElseThrow();
        assertEquals("myaddon:paladin_helm", helm.gear().effectiveGearId());
        assertEquals("Paladin Helm", helm.gear().displayLabel(registry));
        assertTrue(helm.gear().stats().armor() >= 8.0);
    }

    @Test
    void hooksAndEventsForwardThroughPublicApi() {
        BarelyTinkeredApi.installBackend(testBackend());
        AtomicInteger hookHits = new AtomicInteger();
        AtomicInteger eventHits = new AtomicInteger();
        BarelyTinkeredApi.onAugment("myaddon:frost_edge", HookType.ATTACK, ctx -> hookHits.addAndGet(ctx.level));
        BarelyTinkeredApi.onEvent(TinkerEventType.GEAR_ASSEMBLED, e -> {
            if ("myaddon:halberd".equals(e.gearType())) {
                eventHits.incrementAndGet();
            }
        });

        ScriptGameplayHooks.fire(ScriptGameplayHooks.KIND_AUGMENT, "myaddon:frost_edge", "attack",
                new ScriptGameplayHooks.Context("myaddon:frost_edge", "attack", 2,
                        null, null, null, null, null, "", "mainhand", null, null, 5.0, false, null));
        ScriptEvents.fire(new ScriptEvents.Event("gearAssembled", null, "Dev", null, "assembly_table", "", "", "", "myaddon:halberd"));

        assertEquals(2, hookHits.get());
        assertEquals(1, eventHits.get());
    }
}
