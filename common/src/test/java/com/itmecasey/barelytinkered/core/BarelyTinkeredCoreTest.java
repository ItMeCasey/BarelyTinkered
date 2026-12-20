package com.itmecasey.barelytinkered.core;

import static org.junit.jupiter.api.Assertions.*;

import com.itmecasey.barelytinkered.client.render.GearLayerResolver;
import com.itmecasey.barelytinkered.client.render.MaterialPalette;
import com.itmecasey.barelytinkered.client.render.PaletteRampGenerator;
import com.itmecasey.barelytinkered.core.GearInstanceData.PartInstance;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class BarelyTinkeredCoreTest {
    private static TinkerDataRegistry registry;

    @BeforeAll
    static void setup() {
        registry = TinkerDataRegistry.instance();
        registry.reloadFromClasspath();
    }

    @Test
    void gearTypesUseUnprefixedIdsAndAcceptLegacyModularIds() {
        for (GearType gt : GearType.values()) {
            assertFalse(gt.itemId().startsWith("modular_"), gt.name());
            assertEquals("modular_" + gt.itemId(), gt.legacyItemId());
            assertEquals(gt, GearType.fromItemId(gt.itemId()));
            assertEquals(gt, GearType.fromItemId(gt.legacyItemId()));
            assertEquals(gt, GearType.fromItemId("barelytinkered:" + gt.legacyItemId()));
        }
    }

    @Test
    void bundledRegistryLoadsAllExpectedDefinitions() {
        assertEquals(28, registry.allMaterials().size());
        assertEquals(31, registry.allParts().size());
        assertEquals(22, registry.allAugments().size());
        assertEquals(6, registry.allAlloys().size());
    }

    @Test
    void stationRolesEnforcedForPartCrafting() {
        // Pickaxe head is Forging Anvil only and needs a hammer
        assertTrue(StationServices.tryCraftPart(StationType.PART_BENCH, "barelytinkered:pickaxe_head", "barelytinkered:steel", 5, false, false, registry).isEmpty());
        assertTrue(StationServices.tryCraftPart(StationType.FORGING_ANVIL, "barelytinkered:pickaxe_head", "barelytinkered:steel", 5, false, false, registry).isEmpty());
        var forged = StationServices.tryCraftPart(StationType.FORGING_ANVIL, "barelytinkered:pickaxe_head", "barelytinkered:steel", 5, true, true, registry);
        assertTrue(forged.isPresent());
        assertEquals(3, forged.get().materialConsumed());
        assertTrue(forged.get().consumesFlux());

        // Armor lining is Sewing Machine only and needs secondary thread/wax catalyst
        assertTrue(StationServices.tryCraftPart(StationType.SEWING_MACHINE, "barelytinkered:armor_lining", "barelytinkered:leather", 5, false, false, registry).isEmpty());
        assertTrue(StationServices.tryCraftPart(StationType.SEWING_MACHINE, "barelytinkered:armor_lining", "barelytinkered:wood", 5, false, true, registry).isEmpty());
        assertTrue(StationServices.tryCraftPart(StationType.SEWING_MACHINE, "barelytinkered:armor_lining", "barelytinkered:leather", 5, false, true, registry).isPresent());
    }

    @Test
    void alloyRecipesMatchRawMetalsAndCatalysts() {
        var inputs = List.of(
                new StationServices.AlloyInputSlot("minecraft:iron_ingot", Set.of("c:ingots/iron"), 2),
                new StationServices.AlloyInputSlot("minecraft:coal", Set.of("minecraft:coals"), 2)
        );
        assertTrue(StationServices.findMatchingAlloy(inputs, false, registry).isEmpty());
        var alloy = StationServices.findMatchingAlloy(inputs, true, registry);
        assertTrue(alloy.isPresent());
        assertEquals("barelytinkered:steel_ingot", alloy.get().resultItem());
        assertEquals(2, alloy.get().resultCount());
    }

    @Test
    void assembleAllMajorGearTypesAndBatchAmmo() {
        var pick = StationServices.tryAssemble(List.of(
                new PartInstance("barelytinkered:pickaxe_head", "barelytinkered:steel"),
                new PartInstance("barelytinkered:tool_handle", "barelytinkered:wood"),
                new PartInstance("barelytinkered:binding_collar", "barelytinkered:leather")
        ), registry);
        assertTrue(pick.isPresent());
        assertEquals(GearType.PICKAXE, pick.get().gear().gearType());
        assertEquals(1, pick.get().outputCount());
        assertTrue(pick.get().gear().stats().maxDurability() > 600);

        var warhammer = StationServices.tryAssemble(List.of(
                new PartInstance("barelytinkered:warhammer_head", "barelytinkered:damascus_steel"),
                new PartInstance("barelytinkered:long_shaft", "barelytinkered:steel")
        ), registry);
        assertTrue(warhammer.isPresent());
        assertEquals(GearType.WARHAMMER, warhammer.get().gear().gearType());

        var arrows = StationServices.tryAssemble(List.of(
                new PartInstance("barelytinkered:arrow_tip", "barelytinkered:flint"),
                new PartInstance("barelytinkered:arrow_shaft", "barelytinkered:wood"),
                new PartInstance("barelytinkered:armor_lining", "barelytinkered:string")
        ), registry);
        assertTrue(arrows.isPresent());
        assertEquals(GearType.ARROW, arrows.get().gear().gearType());
        assertEquals(12, arrows.get().outputCount());

        var chest = StationServices.tryAssemble(List.of(
                new PartInstance("barelytinkered:chest_core", "barelytinkered:steel"),
                new PartInstance("barelytinkered:armor_plate", "barelytinkered:nethersteel"),
                new PartInstance("barelytinkered:armor_lining", "barelytinkered:phantom_membrane")
        ), registry);
        assertTrue(chest.isPresent());
        assertEquals(GearType.CHESTPLATE, chest.get().gear().gearType());
        assertTrue(chest.get().gear().stats().armor() >= 6.5, "armor=" + chest.get().gear().stats().armor());
    }

    @Test
    void augmentSocketingIncompatibilitiesExtractionRepairAndPartSwap() {
        var assembled = StationServices.tryAssemble(List.of(
                new PartInstance("barelytinkered:pickaxe_head", "barelytinkered:iron"),
                new PartInstance("barelytinkered:tool_handle", "barelytinkered:wood")
        ), registry).orElseThrow().gear();

        var withBlast = StationServices.trySocketAugment(assembled, "barelytinkered:blasting_charge", registry).orElseThrow();
        assertEquals(1, withBlast.augments().get("barelytinkered:blasting_charge"));
        // Vein resonator is incompatible with blasting charge
        assertTrue(StationServices.trySocketAugment(withBlast, "barelytinkered:vein_resonator", registry).isEmpty());

        // Extraction requires catalyst
        assertTrue(StationServices.tryExtractAugment(withBlast, false, registry).isEmpty());
        var extracted = StationServices.tryExtractAugment(withBlast, true, registry).orElseThrow();
        assertEquals("barelytinkered:blasting_charge", extracted.extractedAugmentId());
        assertTrue(extracted.gear().augments().isEmpty());

        // Broken at max durability and repaired
        GearInstanceData broken = withBlast.withDamage(withBlast.stats().maxDurability());
        assertTrue(broken.broken());
        var repaired = StationServices.tryRepair(broken, "barelytinkered:iron", 2, registry).orElseThrow();
        assertFalse(repaired.gear().broken());
        assertTrue(repaired.gear().damage() < broken.damage());

        // In-place part swap upgrades head while keeping augment
        var swapped = StationServices.trySwapPart(withBlast, new PartInstance("barelytinkered:pickaxe_head", "barelytinkered:netherite"), registry).orElseThrow();
        assertEquals(1, swapped.augments().get("barelytinkered:blasting_charge"));
        assertTrue(swapped.stats().maxDurability() > withBlast.stats().maxDurability());
    }

    @Test
    void hollowLatticeIsPermanentRollsItsPenaltyAndNetsOneSlot() {
        var assembled = StationServices.tryAssemble(List.of(
                new PartInstance("barelytinkered:pickaxe_head", "barelytinkered:iron"),
                new PartInstance("barelytinkered:tool_handle", "barelytinkered:wood")
        ), registry).orElseThrow().gear();
        String id = "barelytinkered:hollow_lattice";
        int baseSlots = assembled.totalUpgradeSlots();

        // The roll covers 1 to 4 and every level lowers the base stats more than the one before.
        int lastDurability = assembled.stats().maxDurability();
        for (int roll = 0; roll < 4; roll++) {
            final int fixed = roll;
            var socketed = StationServices.trySocketAugment(assembled, id, registry, new java.util.Random() {
                @Override
                public int nextInt(int bound) {
                    return fixed;
                }
            }).orElseThrow();
            assertEquals(roll + 1, socketed.augments().get(id));
            assertTrue(socketed.stats().maxDurability() < lastDurability || roll == 0);
            assertTrue(socketed.stats().maxDurability() < assembled.stats().maxDurability());
            assertTrue(socketed.stats().miningSpeed() < assembled.stats().miningSpeed());
            lastDurability = socketed.stats().maxDurability();
            // Costs 1 slot, gives 2: one more free slot than before.
            assertEquals(baseSlots + 2, socketed.totalUpgradeSlots());
            assertEquals(1, socketed.usedUpgradeSlots(registry));
            assertEquals(baseSlots + 1, socketed.remainingUpgradeSlots(registry));
        }

        var socketed = StationServices.trySocketAugment(assembled, id, registry).orElseThrow();
        assertTrue(socketed.augments().get(id) >= 1 && socketed.augments().get(id) <= 4);
        // Only one per item, and it can never be extracted.
        assertTrue(StationServices.trySocketAugment(socketed, id, registry).isEmpty());
        assertTrue(StationServices.tryExtractAugment(socketed, true, registry).isEmpty());
        // Another augment can still be removed from the same gear.
        var withBlast = StationServices.trySocketAugment(socketed, "barelytinkered:blasting_charge", registry).orElseThrow();
        var extracted = StationServices.tryExtractAugment(withBlast, true, registry).orElseThrow();
        assertEquals("barelytinkered:blasting_charge", extracted.extractedAugmentId());
        assertEquals(socketed.augments().get(id), extracted.gear().augments().get(id));
    }

    @Test
    void trinityToolTakesThreeHeadsAndAveragesThem() {
        var trinity = StationServices.tryAssemble(List.of(
                new PartInstance("barelytinkered:pickaxe_head", "barelytinkered:iron"),
                new PartInstance("barelytinkered:axe_blade", "barelytinkered:iron"),
                new PartInstance("barelytinkered:shovel_head", "barelytinkered:iron"),
                new PartInstance("barelytinkered:tool_handle", "barelytinkered:wood")
        ), registry).orElseThrow().gear();
        assertEquals(GearType.TRINITY_TOOL, trinity.gearType());
        assertTrue(trinity.gearType().isHarvestTool());
        for (String category : List.of("barelytinkered:pickaxe", "barelytinkered:axe", "barelytinkered:shovel")) {
            assertTrue(trinity.gearType().matchesAnyCategory(List.of(category)));
        }

        var pickaxe = StationServices.tryAssemble(List.of(
                new PartInstance("barelytinkered:pickaxe_head", "barelytinkered:iron"),
                new PartInstance("barelytinkered:tool_handle", "barelytinkered:wood")
        ), registry).orElseThrow().gear();
        // Three heads are averaged, not added, and the versatility cost keeps it below a single-purpose tool.
        assertTrue(trinity.stats().maxDurability() < pickaxe.stats().maxDurability() * 1.5);
        assertTrue(trinity.stats().miningSpeed() < pickaxe.stats().miningSpeed() * 1.5);
        assertEquals(pickaxe.stats().miningLevel(), trinity.stats().miningLevel());

        // Two heads, or three heads without a handle, are not a Trinity Tool.
        assertTrue(StationServices.tryAssemble(List.of(
                new PartInstance("barelytinkered:pickaxe_head", "barelytinkered:iron"),
                new PartInstance("barelytinkered:axe_blade", "barelytinkered:iron"),
                new PartInstance("barelytinkered:tool_handle", "barelytinkered:wood")
        ), registry).isEmpty());
        assertTrue(GearBlueprints.rows().stream().anyMatch(r -> r.type() == GearType.TRINITY_TOOL));
        // Pickaxe augments fit it.
        assertTrue(StationServices.trySocketAugment(trinity, "barelytinkered:blasting_charge", registry).isPresent());
    }

    @Test
    void fifthSlotTakesAnOptionalBindingOnTrinityToolAndBow() {
        var heads = List.of(
                new PartInstance("barelytinkered:pickaxe_head", "barelytinkered:iron"),
                new PartInstance("barelytinkered:axe_blade", "barelytinkered:iron"),
                new PartInstance("barelytinkered:shovel_head", "barelytinkered:iron"),
                new PartInstance("barelytinkered:tool_handle", "barelytinkered:wood"));
        var plain = StationServices.tryAssemble(heads, registry).orElseThrow().gear();
        var withBinding = StationServices.tryAssemble(List.of(heads.get(0), heads.get(1), heads.get(2), heads.get(3),
                new PartInstance("barelytinkered:binding_collar", "barelytinkered:leather")), registry).orElseThrow().gear();
        assertEquals(GearType.TRINITY_TOOL, withBinding.gearType());
        assertEquals(5, withBinding.parts().size());
        assertTrue(withBinding.stats().maxDurability() > plain.stats().maxDurability());

        var bow = List.of(
                new PartInstance("barelytinkered:bow_limb", "barelytinkered:wood"),
                new PartInstance("barelytinkered:bow_limb", "barelytinkered:wood"),
                new PartInstance("barelytinkered:bowstring", "barelytinkered:string"),
                new PartInstance("barelytinkered:tool_handle", "barelytinkered:wood"));
        assertEquals(GearType.BOW, StationServices.tryAssemble(bow, registry).orElseThrow().gear().gearType());
        var bowWithBinding = new java.util.ArrayList<>(bow);
        bowWithBinding.add(new PartInstance("barelytinkered:binding_collar", "barelytinkered:leather"));
        assertEquals(GearType.BOW, StationServices.tryAssemble(bowWithBinding, registry).orElseThrow().gear().gearType());

        // A binding on its own with the wrong parts is still not a gear.
        var wrong = new java.util.ArrayList<>(heads.subList(0, 2));
        wrong.add(heads.get(3));
        wrong.add(new PartInstance("barelytinkered:binding_collar", "barelytinkered:leather"));
        assertTrue(StationServices.tryAssemble(wrong, registry).isEmpty());
        // The table shows five slots for both, the fifth optional.
        for (GearType type : List.of(GearType.TRINITY_TOOL, GearType.BOW)) {
            var row = GearBlueprints.rows().stream().filter(r -> r.type() == type).findFirst().orElseThrow();
            assertEquals(5, row.slots().size());
            assertTrue(row.slots().get(4).optional());
        }
    }

    @Test
    void hasteCoreCostsOneSlotAndEachExtraCoreRaisesTheBonus() {
        var tool = StationServices.tryAssemble(List.of(
                new PartInstance("barelytinkered:pickaxe_head", "barelytinkered:iron"),
                new PartInstance("barelytinkered:tool_handle", "barelytinkered:wood")
        ), registry).orElseThrow().gear();
        String haste = "barelytinkered:haste_core";
        double base = tool.stats().miningSpeed();
        var one = StationServices.trySocketAugment(tool, haste, registry).orElseThrow();
        var two = StationServices.trySocketAugment(one, haste, registry).orElseThrow();
        var three = StationServices.trySocketAugment(two, haste, registry).orElseThrow();
        assertEquals(3, three.augments().get(haste));
        // One slot however high the level, and the bonus is +25%, +50%, +100% of the tool's speed.
        assertEquals(1, one.usedUpgradeSlots(registry));
        assertEquals(1, three.usedUpgradeSlots(registry));
        assertEquals(base * 1.25, one.stats().miningSpeed(), 0.05);
        assertEquals(base * 1.5, two.stats().miningSpeed(), 0.05);
        assertEquals(base * 2.0, three.stats().miningSpeed(), 0.05);
        assertTrue(StationServices.trySocketAugment(three, haste, registry).isEmpty());
        // It works even when the other slots are full, and it stacks with Blasting Charge instead of excluding it.
        var blasted = StationServices.trySocketAugment(tool, "barelytinkered:blasting_charge", registry).orElseThrow();
        var both = StationServices.trySocketAugment(blasted, haste, registry).orElseThrow();
        assertEquals(blasted.stats().miningSpeed() * 1.25, both.stats().miningSpeed(), 0.05);
        // It is an ordinary augment: it can be extracted, one level at a time.
        var back = StationServices.tryExtractAugment(three, true, registry).orElseThrow();
        assertEquals(2, back.gear().augments().get(haste));
        assertEquals(1, back.gear().usedUpgradeSlots(registry));
        // Only harvest tools take it.
        var sword = StationServices.tryAssemble(List.of(
                new PartInstance("barelytinkered:sword_blade", "barelytinkered:iron"),
                new PartInstance("barelytinkered:sword_crossguard", "barelytinkered:iron"),
                new PartInstance("barelytinkered:tool_handle", "barelytinkered:wood")
        ), registry).orElseThrow().gear();
        assertTrue(StationServices.trySocketAugment(sword, haste, registry).isEmpty());
    }

    @Test
    void eternalCoreAddsDurabilityPerLevelAndIsUnbreakableAtFive() {
        var tool = StationServices.tryAssemble(List.of(
                new PartInstance("barelytinkered:pickaxe_head", "barelytinkered:iron"),
                new PartInstance("barelytinkered:tool_handle", "barelytinkered:wood")
        ), registry).orElseThrow().gear();
        String eternal = "barelytinkered:eternal_core";
        int base = tool.stats().maxDurability();
        var gear = tool;
        for (int level = 1; level <= 5; level++) {
            gear = StationServices.trySocketAugment(gear, eternal, registry).orElseThrow();
            double expected = level == 5 ? 2.0 : 1.0 + 0.25 * level;
            assertEquals(base * expected, gear.stats().maxDurability(), base * 0.02);
            assertEquals(1, gear.usedUpgradeSlots(registry));            // one slot at every level
            assertEquals(level == 5, gear.unbreakable(registry));      // and only level 5 is unbreakable
        }
        assertEquals(5, gear.augments().get(eternal));
        assertTrue(StationServices.trySocketAugment(gear, eternal, registry).isEmpty());
        // Taking one back drops it to level 4 and the gear can break again.
        var back = StationServices.tryExtractAugment(gear, true, registry).orElseThrow();
        assertEquals(4, back.gear().augments().get(eternal));
        assertFalse(back.gear().unbreakable(registry));
        // It fits armor and weapons too, not ammo.
        var chest = StationServices.tryAssemble(List.of(
                new PartInstance("barelytinkered:chest_core", "barelytinkered:iron"),
                new PartInstance("barelytinkered:armor_plate", "barelytinkered:iron"),
                new PartInstance("barelytinkered:armor_lining", "barelytinkered:leather")
        ), registry).orElseThrow().gear();
        assertTrue(StationServices.trySocketAugment(chest, eternal, registry).isPresent());
    }

    @Test
    void enchantmentPolicyFollowsVanillaSwitchAndModList() {
        var defaults = EnchantmentPolicy.Settings.DEFAULT;
        assertTrue(EnchantmentPolicy.allowed(defaults, "minecraft"));
        assertTrue(EnchantmentPolicy.allowed(defaults, "apotheosis"));
        // vanilla switched off, nothing else changed
        var noVanilla = new EnchantmentPolicy.Settings(false, "block", List.of());
        assertFalse(EnchantmentPolicy.allowed(noVanilla, "minecraft"));
        assertTrue(EnchantmentPolicy.allowed(noVanilla, "zenith"));
        // block list: the listed mods are blocked, every other mod is fine
        var block = new EnchantmentPolicy.Settings(true, "block", List.of("apotheosis", "Renchanted"));
        assertFalse(EnchantmentPolicy.allowed(block, "apotheosis"));
        assertFalse(EnchantmentPolicy.allowed(block, "renchanted"));
        assertTrue(EnchantmentPolicy.allowed(block, "zenith"));
        assertTrue(EnchantmentPolicy.allowed(block, "minecraft"));
        // allow list: only the listed mods may add enchantments
        var allow = new EnchantmentPolicy.Settings(true, "ALLOW", List.of("zenith", "enchancement"));
        assertTrue(EnchantmentPolicy.allowed(allow, "zenith"));
        assertTrue(EnchantmentPolicy.allowed(allow, "enchancement"));
        assertFalse(EnchantmentPolicy.allowed(allow, "apotheosis"));
        assertTrue(EnchantmentPolicy.allowed(allow, "minecraft"));
        // an empty allow list allows no mod; the vanilla switch still decides vanilla on its own
        var none = new EnchantmentPolicy.Settings(false, "allow", List.of());
        assertFalse(EnchantmentPolicy.allowed(none, "zenith"));
        assertFalse(EnchantmentPolicy.allowed(none, "minecraft"));
        assertEquals("zenith", EnchantmentPolicy.modIdOf("zenith:crescendo"));
        assertEquals("minecraft", EnchantmentPolicy.modIdOf("sharpness"));
        // the installed supplier is what allowed(modId) reads
        EnchantmentPolicy.install(() -> block);
        assertFalse(EnchantmentPolicy.allowed("apotheosis"));
        EnchantmentPolicy.install(() -> { throw new IllegalStateException("config not loaded"); });
        assertTrue(EnchantmentPolicy.allowed("apotheosis"));
        EnchantmentPolicy.install(() -> EnchantmentPolicy.Settings.DEFAULT);
    }

    @Test
    void bookHasFourChaptersBuiltFromTheLoadedData() {
        var chapters = BookContent.chapters(registry);
        assertEquals(List.of("Materials", "Parts", "Augments", "Stations"), chapters.stream().map(BookContent.Chapter::name).toList());
        assertEquals(registry.allMaterials().size(), chapters.get(0).entries().size());
        assertEquals(registry.allParts().size(), chapters.get(1).entries().size());
        assertEquals(registry.allAugments().size(), chapters.get(2).entries().size());
        assertEquals(5, chapters.get(3).entries().size());
        for (var chapter : chapters) {
            for (var entry : chapter.entries()) {
                assertFalse(entry.title().isBlank());
                assertNotNull(entry.icon(), entry.title());
                assertFalse(entry.lines().isEmpty(), entry.title());
                for (String line : entry.lines()) {
                    assertFalse(line.contains("null") || line.contains("barelytinkered:"), line);
                }
            }
        }
        // every station is drawn as its block, every augment as its item, every part and material as a part in a material
        assertEquals(List.of("forging_anvil", "smeltry", "sewing_machine", "part_bench", "assembly_table"), chapters.get(3).entries().stream().map(e -> e.icon().id()).toList());
        assertTrue(chapters.get(2).entries().stream().allMatch(e -> e.icon().kind().equals("item") && e.icon().id().startsWith("augment_")));
        assertTrue(chapters.get(1).entries().stream().allMatch(e -> e.icon().kind().equals("part") && registry.getMaterial(e.icon().material()).isPresent()));
        var smeltry = chapters.get(3).entries().stream().filter(e -> e.title().equals("Smeltry")).findFirst().orElseThrow();
        assertEquals(1 + registry.allAlloys().size(), smeltry.lines().size());
        assertTrue(smeltry.lines().stream().anyMatch(l -> l.startsWith("Bronze Ingot: 3 copper and 1 iron make 4, in 8 seconds")), smeltry.lines().toString());
        assertTrue(smeltry.lines().stream().anyMatch(l -> l.startsWith("Steel Ingot: 2 iron and 2 coal make 2, in 10 seconds")), smeltry.lines().toString());
        var iron = chapters.get(0).entries().stream().filter(e -> e.title().equals("Iron")).findFirst().orElseThrow();
        assertEquals("Tier 2", iron.label());
        assertTrue(iron.lines().stream().anyMatch(l -> l.startsWith("Head: durability 340")));
        var trinity = chapters.get(1).entries().stream().filter(e -> e.title().equals("Axe Blade")).findFirst().orElseThrow();
        assertTrue(trinity.lines().stream().anyMatch(l -> l.contains("Trinity Tool")));
        var hollow = chapters.get(2).entries().stream().filter(e -> e.title().equals("Hollow Lattice")).findFirst().orElseThrow();
        assertTrue(hollow.lines().stream().anyMatch(l -> l.startsWith("Permanent")));
        assertTrue(hollow.lines().stream().anyMatch(l -> l.contains("any gear")));
    }

    @Test
    void smeltryMakesAlloysWithoutAHammerAndEverySoundFileExists() throws java.io.IOException {
        var copperAndIron = List.of(
                new StationServices.AlloyInputSlot("minecraft:copper_ingot", Set.of("c:ingots/copper"), 3),
                new StationServices.AlloyInputSlot("minecraft:iron_ingot", Set.of("c:ingots/iron"), 1));
        var bronze = StationServices.findMatchingAlloy(copperAndIron, true, registry);
        assertTrue(bronze.isPresent());
        assertEquals("barelytinkered:bronze_ingot", bronze.get().resultItem());
        assertEquals(4, bronze.get().resultCount());
        assertTrue(StationServices.findMatchingAlloy(copperAndIron, false, registry).isEmpty());   // the fuel is still needed
        // every alloy recipe has a duration in ticks, from its JSON
        for (var alloy : registry.allAlloys()) {
            assertTrue(alloy.duration() >= 20, alloy.id());
        }
        assertEquals(160, bronze.get().duration());
        assertTrue(StationType.fromId("smeltry") == StationType.SMELTRY);
        // No part is made at the Smeltry: parts stay at the Forging Anvil, Sewing Machine and Part Bench.
        assertTrue(registry.partsForStation(StationType.SMELTRY).isEmpty());
        // The sound the station plays is mapped in sounds.json and the file is in the jar, like the other four.
        String sounds = new String(getClass().getResourceAsStream("/assets/barelytinkered/sounds.json").readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        for (String station : List.of("forging_anvil", "smeltry", "sewing_machine", "part_bench", "assembly_table")) {
            assertTrue(sounds.contains("\"station." + station + ".craft\""), station);
            assertNotNull(getClass().getResource("/assets/barelytinkered/sounds/station/" + station + ".ogg"), station);
        }
    }

    @Test
    void materialsFromOtherModsAreFoundByTheirIngotTagAndMakeParts() {
        // Any item another mod puts in the shared ingot tag is that material, whoever made the item.
        for (String metal : List.of("tin", "silver", "lead", "nickel", "zinc", "aluminum", "invar", "constantan", "cobalt", "osmium")) {
            var found = registry.findMaterialForItem("othermod:" + metal + "_ingot", Set.of("c:ingots/" + metal));
            assertTrue(found.isPresent(), metal);
            assertEquals("barelytinkered:" + metal, found.get().id());
            assertTrue(found.get().requiresExternalTag(), metal);
            // and the part comes out of the Forging Anvil like any other
            var part = StationServices.tryCraftPart(StationType.FORGING_ANVIL, "barelytinkered:pickaxe_head", found.get().id(), 5, true, true, registry);
            assertTrue(part.isPresent(), metal);
        }
        // an item in no matching tag is nothing
        assertTrue(registry.findMaterialForItem("othermod:mystery_ingot", Set.of("c:ingots/mystery")).isEmpty());
        // paper makes bindings and nothing else
        var paper = registry.findMaterialForItem("minecraft:paper", Set.of()).orElseThrow();
        assertEquals("barelytinkered:paper", paper.id());
        assertTrue(StationServices.tryCraftPart(StationType.SEWING_MACHINE, "barelytinkered:binding_collar", paper.id(), 5, false, true, registry).isPresent());
        assertTrue(StationServices.tryCraftPart(StationType.FORGING_ANVIL, "barelytinkered:pickaxe_head", paper.id(), 5, true, true, registry).isEmpty());
    }

    @Test
    void paletteRampAndLayerResolver() {
        MaterialPalette pal = new MaterialPalette("steel", 0x23272E, 0x4A525D, 0x8C98A8);
        int[] ramp = PaletteRampGenerator.getOrCreateRamp(pal);
        assertEquals(256, ramp.length);
        assertEquals(0x00000000, PaletteRampGenerator.tintArgb(0x00FFFFFF, ramp));
        assertNotEquals(0, PaletteRampGenerator.tintArgb(0xFF808080, ramp));

        var resolved = GearLayerResolver.resolve(
                List.of(
                        new GearLayerResolver.PartLayer("head", "steel", 2),
                        new GearLayerResolver.PartLayer("handle", "wood", 0)
                ),
                List.of("aug1", "aug2", "aug3"),
                2
        );
        assertEquals("handle", resolved.partLayers().get(0).partId());
        assertEquals(2, resolved.augmentOverlays().size());
    }

    @Test
    void gearItemDefinitionsHaveVisibleFallbackAndHideEmptyRoles() throws java.io.IOException {
        com.google.gson.Gson gson = new com.google.gson.Gson();
        for (GearType gt : GearType.values()) {
            for (String itemId : List.of(gt.itemId(), gt.legacyItemId())) {
                String path = "/assets/barelytinkered/items/" + itemId + ".json";
                try (var in = getClass().getResourceAsStream(path)) {
                    assertNotNull(in, "missing " + path);
                    var root = gson.fromJson(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8),
                            com.google.gson.JsonObject.class);
                    var model = root.getAsJsonObject("model");
                    assertEquals("minecraft:composite", model.get("type").getAsString(), path);
                    var layers = model.getAsJsonArray("models");
                    assertTrue(layers.size() > 0, path + " has no layers");
                    for (int i = 0; i < layers.size(); i++) {
                        var layer = layers.get(i).getAsJsonObject();
                        String ctx = path + " layer " + i;
                        assertEquals("minecraft:select", layer.get("type").getAsString(), ctx);
                        var fallback = layer.getAsJsonObject("fallback");
                        assertEquals("minecraft:model", fallback.get("type").getAsString(), ctx + " fallback must be a visible model");
                        var tints = fallback.getAsJsonArray("tints");
                        assertNotNull(tints, ctx + " fallback tints");
                        assertTrue(tints.size() > 0, ctx + " fallback tints empty");
                        int def = tints.get(0).getAsJsonObject().get("default").getAsInt();
                        assertTrue(def >= 0 && def <= 0xFFFFFF, ctx + " invalid default tint: " + def);
                        boolean hasEmptyCase = false;
                        for (var c : layer.getAsJsonArray("cases")) {
                            var caseObj = c.getAsJsonObject();
                            var when = caseObj.get("when");
                            if (when.isJsonPrimitive() && when.getAsString().isEmpty()
                                    && "minecraft:empty".equals(caseObj.getAsJsonObject("model").get("type").getAsString())) {
                                hasEmptyCase = true;
                            }
                        }
                        assertTrue(hasEmptyCase, ctx + " must hide omitted optional role when string is empty");
                    }
                }
            }
        }
    }
}
