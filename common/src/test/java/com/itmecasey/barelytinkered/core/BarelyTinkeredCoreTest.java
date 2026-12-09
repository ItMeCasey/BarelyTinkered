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
    void bundledRegistryLoadsAllExpectedDefinitions() {
        assertEquals(28, registry.allMaterials().size());
        assertEquals(31, registry.allParts().size());
        assertEquals(20, registry.allAugments().size());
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
        assertTrue(StationServices.findMatchingAlloy(inputs, true, false, registry).isEmpty());
        var alloy = StationServices.findMatchingAlloy(inputs, true, true, registry);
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
}
