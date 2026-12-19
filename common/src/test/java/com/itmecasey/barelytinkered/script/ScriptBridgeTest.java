package com.itmecasey.barelytinkered.script;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScriptBridgeTest {
    private final TinkerDataRegistry registry = TinkerDataRegistry.instance();

    @BeforeEach
    void load() {
        ScriptContent.clear();
        registry.reloadFromClasspath();
    }

    @AfterEach
    void restore() {
        ScriptContent.clear();
        registry.reloadFromClasspath();
        ScriptEvents.clear();
        ScriptGameplayHooks.clear();
    }

    @Test
    void scriptRemovalDropsADefinitionAndSurvivesAReload() {
        assertTrue(registry.getMaterial("barelytinkered:flint").isPresent());
        assertTrue(ScriptContent.remove(ScriptContent.MATERIALS, "barelytinkered:flint"));
        registry.refresh();
        assertTrue(registry.getMaterial("barelytinkered:flint").isEmpty());
        registry.reloadFromClasspath();
        assertTrue(registry.getMaterial("barelytinkered:flint").isEmpty(), "script changes are laid over every reload");
    }

    @Test
    void rejectedDefinitionsNeverReachTheRegistry() {
        assertFalse(ScriptContent.add(ScriptContent.MATERIALS, "{\"tier\":1}").isEmpty());
        assertFalse(ScriptContent.add(ScriptContent.MATERIALS, "not json").isEmpty());
        assertFalse(ScriptContent.add("nonsense", "{}").isEmpty());
        registry.refresh();
        assertEquals(28, registry.allMaterials().size());
    }

    @Test
    void sameIdReplacesAndEffectiveJsonCarriesTheChange() {
        JsonObject steel = registry.effectiveJson().get(0).stream()
                .filter(o -> o.get("id").getAsString().equals("barelytinkered:steel")).findFirst().orElseThrow();
        JsonObject changed = steel.deepCopy();
        changed.addProperty("tier", 9);
        assertEquals("", ScriptContent.add(ScriptContent.MATERIALS, changed.toString()));
        registry.refresh();
        assertEquals(9, registry.getMaterial("barelytinkered:steel").orElseThrow().tier());
        assertEquals(28, registry.allMaterials().size());
        assertTrue(registry.effectiveJson().get(0).stream().anyMatch(o -> o.get("tier").getAsInt() == 9));
    }

    @Test
    void aFailingListenerIsIsolatedFromTheOthers() {
        AtomicInteger seen = new AtomicInteger();
        ScriptEvents.on("partCrafted", e -> {
            throw new IllegalStateException("script bug");
        });
        ScriptEvents.on("partCrafted", e -> seen.incrementAndGet());
        ScriptEvents.fire(new ScriptEvents.Event("partCrafted", null, "x", null, "part_bench", "p", "m", "", ""));
        assertEquals(1, seen.get());
        assertTrue(ScriptEvents.hasListeners("partCrafted"));
        assertFalse(ScriptEvents.hasListeners("gearBroken"));
    }

    @Test
    void scriptsCanAddAugmentsAndAlloysWithEveryNewKey() {
        // an augment that costs one slot at any level, cannot be removed and gives two slots, like the ones the mod ships
        String augment = "{\"id\":\"mypack:deep_core\",\"display_item\":\"minecraft:diamond\",\"max_level\":3,\"slot_cost_per_level\":1,"
                + "\"flat_slot_cost\":true,\"permanent\":true,\"random_level\":false,\"bonus_slots\":2,"
                + "\"applicable_categories\":[\"barelytinkered:harvest_tools\"],\"incompatible_with\":[],"
                + "\"effect\":{\"type\":\"barelytinkered:durability\",\"levels\":[{\"durability_multiplier\":1.5},{\"durability_multiplier\":2.0},"
                + "{\"durability_multiplier\":2.0,\"unbreakable\":1}]}}";
        assertEquals("", ScriptContent.add(ScriptContent.AUGMENTS, augment));
        String alloy = "{\"id\":\"mypack:glass_steel\",\"result_item\":\"minecraft:iron_ingot\",\"result_count\":3,\"result_material\":\"barelytinkered:steel\","
                + "\"inputs\":[{\"tag\":\"c:ingots/iron\",\"count\":1},{\"item\":\"minecraft:quartz\",\"count\":1}],\"requires_flux\":false,\"duration\":300}";
        assertEquals("", ScriptContent.add(ScriptContent.ALLOYS, alloy));
        registry.refresh();
        var a = registry.getAugment("mypack:deep_core").orElseThrow();
        assertTrue(a.flatSlotCost() && a.permanent() && !a.randomLevel());
        assertEquals(2, a.bonusSlots());
        assertEquals(1.0, a.levelParams(3).get("unbreakable"));
        var b = registry.allAlloys().stream().filter(x -> x.id().equals("mypack:glass_steel")).findFirst().orElseThrow();
        assertEquals(300, b.duration());
        assertFalse(b.requiresFlux());
        // and a script alloy without a duration gets the default of 10 seconds
        String plain = alloy.replace(",\"duration\":300", "").replace("glass_steel", "plain_steel");
        assertEquals("", ScriptContent.add(ScriptContent.ALLOYS, plain));
        registry.refresh();
        assertEquals(200, registry.allAlloys().stream().filter(x -> x.id().equals("mypack:plain_steel")).findFirst().orElseThrow().duration());
    }

    @Test
    void modJsBridgeDoesNothingWithoutModJs() {
        assertFalse(ModJsBridge.install("BarelyTinkered", new Object()));
        assertTrue(ModJsBridge.clientScript("CLIENT"));
        assertFalse(ModJsBridge.clientScript("SERVER"));
        assertFalse(ModJsBridge.clientScript(null));
    }

    @Test
    void kubeJsHelperIsWrittenOnceAndNeverOverwritten(@TempDir Path dir) throws Exception {
        assertFalse(KubeJsBridge.install(dir), "no KubeJS on the test classpath");
        assertFalse(Files.exists(dir.resolve("kubejs")));
        assertTrue(KubeJsBridge.writeHelper(dir));
        Path file = dir.resolve("kubejs/startup_scripts/barelytinkered.js");
        assertTrue(Files.readString(file).contains("global.BarelyTinkered"));
        Files.writeString(file, "// mine");
        assertTrue(KubeJsBridge.writeHelper(dir));
        assertEquals("// mine", Files.readString(file));
    }

    @Test
    void fullCustomMaterialPartGearTypeAssemblyAndAugmentFlow() {
        String mat = "{\"id\":\"mypack:ruby\",\"tier\":3,\"color_palette\":{\"shadow\":\"#5a0a14\",\"primary\":\"#c0182c\",\"highlight\":\"#ff6a78\"},"
                + "\"ingredients\":[{\"item\":\"minecraft:amethyst_shard\"}],\"craftable\":true,"
                + "\"parts\":{\"head\":{\"durability\":600,\"mining_speed\":7.5,\"mining_level\":3,\"attack_damage\":4.0,\"attack_speed\":0.0},"
                + "\"handle\":{\"durability_multiplier\":1.2}}}";
        String part = "{\"id\":\"mypack:scythe_blade\",\"station\":\"forging_anvil\",\"category\":\"head\",\"material_cost\":2,"
                + "\"model_template\":\"axe_blade\",\"stat_weights\":{\"durability\":1.0,\"mining_speed\":1.0,\"attack_damage\":1.1,\"attack_speed\":1.0,\"armor\":1.0,\"toughness\":1.0}}";
        String gearType = "{\"id\":\"mypack:scythe\",\"display_name\":\"Scythe\",\"base_type\":\"axe\",\"group\":\"Weapons\","
                + "\"categories\":[\"barelytinkered:melee_weapons\",\"mypack:scythe\"],\"damage_bonus\":4.0,\"aoe_width\":3,\"bonus_upgrade_slots\":1}";
        String assembly = "{\"id\":\"mypack:scythe\",\"gear_type\":\"mypack:scythe\",\"label\":\"Scythe\",\"group\":\"Weapons\","
                + "\"required_slots\":[[\"mypack:scythe_blade\"],[\"barelytinkered:long_shaft\",\"barelytinkered:tool_handle\"]],"
                + "\"optional_parts\":[\"barelytinkered:binding_collar\"]}";
        String aug = "{\"id\":\"mypack:frost_edge\",\"display_item\":\"minecraft:blue_ice\",\"max_level\":2,\"slot_cost_per_level\":1,"
                + "\"applicable_categories\":[\"mypack:scythe\"],\"incompatible_with\":[],"
                + "\"effect\":{\"type\":\"mypack:frost\",\"levels\":[{\"attack_damage_bonus\":2.5},{\"attack_damage_bonus\":5.0}]}}";

        assertEquals("", ScriptContent.add(ScriptContent.MATERIALS, mat));
        assertEquals("", ScriptContent.add(ScriptContent.PARTS, part));
        assertEquals("", ScriptContent.add(ScriptContent.GEAR_TYPES, gearType));
        assertEquals("", ScriptContent.add(ScriptContent.ASSEMBLIES, assembly));
        assertEquals("", ScriptContent.add(ScriptContent.AUGMENTS, aug));
        registry.refresh();

        assertEquals("axe_blade", registry.getPart("mypack:scythe_blade").orElseThrow().modelTemplate());
        assertEquals("mypack:frost_edge", registry.findAugmentByItem("minecraft:blue_ice").orElseThrow().id());

        var parts = java.util.List.of(
                new com.itmecasey.barelytinkered.core.GearInstanceData.PartInstance("mypack:scythe_blade", "mypack:ruby"),
                new com.itmecasey.barelytinkered.core.GearInstanceData.PartInstance("barelytinkered:long_shaft", "barelytinkered:wood")
        );
        var built = com.itmecasey.barelytinkered.core.StationServices.tryAssemble(parts, registry).orElseThrow();
        assertEquals("mypack:scythe", built.gear().effectiveGearId());
        assertEquals("Scythe", built.gear().displayLabel(registry));
        assertEquals(3, built.gear().stats().nativeAoeWidth());
        assertEquals(4, built.gear().totalUpgradeSlots());
        double baseDmg = built.gear().stats().attackDamage();

        var socketed = com.itmecasey.barelytinkered.core.StationServices.trySocketAugment(built.gear(), "mypack:frost_edge", registry).orElseThrow();
        assertEquals(baseDmg + 2.5, socketed.stats().attackDamage(), 0.01);
        assertEquals("mypack:scythe", socketed.effectiveGearId());

        assertTrue(com.itmecasey.barelytinkered.core.GearBlueprints.rows().stream().anyMatch(r -> r.label().equals("Scythe")));

        assertTrue(ScriptContent.remove(ScriptContent.ASSEMBLIES, "mypack:scythe"));
        registry.refresh();
        assertTrue(com.itmecasey.barelytinkered.core.StationServices.tryAssemble(parts, registry).isEmpty());
    }

    @Test
    void gameplayHooksNormalizeIdsAndIsolateFailures() {
        AtomicInteger hits = new AtomicInteger();
        ScriptGameplayHooks.onAugment("frost_edge", "attack", ctx -> {
            throw new IllegalStateException("boom");
        });
        ScriptGameplayHooks.onAugment("barelytinkered:frost_edge", "attack", ctx -> hits.addAndGet(ctx.level));
        assertTrue(ScriptGameplayHooks.hasAny("attack"));
        assertFalse(ScriptGameplayHooks.hasAny("hurt"));
        var ctx = new ScriptGameplayHooks.Context("barelytinkered:frost_edge", "attack", 3,
                null, null, null, null, null, "", "mainhand", null, null, 5.0, false, null);
        ScriptGameplayHooks.fire(ScriptGameplayHooks.KIND_AUGMENT, "barelytinkered:frost_edge", "attack", ctx);
        assertEquals(3, hits.get());
    }
}
