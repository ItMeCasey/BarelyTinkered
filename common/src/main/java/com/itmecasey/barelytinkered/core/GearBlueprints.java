package com.itmecasey.barelytinkered.core;

import java.util.ArrayList;
import java.util.List;

/**
 * The gear list the Assembly Table shows on its left and the parts each gear type needs, in the order of the table's four input slots.
 * Display only: assembling still goes by {@link StationServices#detectGearType}.
 */
public final class GearBlueprints {
    /** One input slot of a blueprint: the part that goes there and whether the gear can be built without it. */
    public record PartSlot(String partId, boolean optional) {}

    /** A row of the list: a heading when {@code type} is null, otherwise a gear type with its part slots. */
    public record Row(String label, GearType type, List<PartSlot> slots) {
        public boolean heading() {
            return type == null;
        }
    }

    private static final List<Row> ROWS = build();

    private GearBlueprints() {}

    public static List<Row> rows() {
        return ROWS;
    }

    private static PartSlot req(String part) {
        return new PartSlot("barelytinkered:" + part, false);
    }

    private static PartSlot opt(String part) {
        return new PartSlot("barelytinkered:" + part, true);
    }

    private static Row heading(String label) {
        return new Row(label, null, List.of());
    }

    private static Row gear(String label, GearType type, PartSlot... slots) {
        return new Row(label, type, List.of(slots));
    }

    private static List<Row> build() {
        List<Row> rows = new ArrayList<>();
        rows.add(heading("Tools"));
        rows.add(gear("Pickaxe", GearType.PICKAXE, req("pickaxe_head"), req("tool_handle"), opt("binding_collar")));
        rows.add(gear("Axe", GearType.AXE, req("axe_blade"), req("tool_handle"), opt("binding_collar")));
        rows.add(gear("Shovel", GearType.SHOVEL, req("shovel_head"), req("tool_handle"), opt("binding_collar")));
        rows.add(gear("Hammer", GearType.HAMMER, req("heavy_plate"), req("tool_handle"), opt("binding_collar")));
        rows.add(gear("Trinity Tool", GearType.TRINITY_TOOL, req("pickaxe_head"), req("axe_blade"), req("shovel_head"), req("tool_handle"), opt("binding_collar")));
        rows.add(heading("Weapons"));
        rows.add(gear("Sword", GearType.SWORD, req("sword_blade"), req("sword_crossguard"), req("tool_handle"), opt("binding_collar")));
        rows.add(gear("Scimitar", GearType.SCIMITAR, req("scimitar_blade"), req("sword_crossguard"), req("tool_handle"), opt("binding_collar")));
        rows.add(gear("Cleaver", GearType.CLEAVER, req("cleaver_blade"), req("tool_handle"), opt("binding_collar")));
        rows.add(gear("Spear", GearType.SPEAR, req("spear_tip"), req("long_shaft"), opt("binding_collar")));
        rows.add(gear("Warhammer", GearType.WARHAMMER, req("warhammer_head"), req("tool_handle"), opt("binding_collar")));
        rows.add(gear("Javelin", GearType.JAVELIN, req("javelin_head"), req("tool_handle"), opt("binding_collar")));
        rows.add(gear("Throwing Knife", GearType.THROWING_KNIFE, req("throwing_knife_head"), req("tool_handle"), opt("binding_collar")));
        rows.add(heading("Ranged"));
        rows.add(gear("Bow", GearType.BOW, req("bow_limb"), req("bow_limb"), req("bowstring"), req("tool_handle"), opt("binding_collar")));
        rows.add(gear("Crossbow", GearType.CROSSBOW, req("crossbow_stock"), req("crossbow_prod"), req("bowstring"), opt("binding_collar")));
        rows.add(gear("Arrows", GearType.ARROW, req("arrow_tip"), req("arrow_shaft"), req("armor_lining")));
        rows.add(gear("Bolts", GearType.BOLT, req("bolt_tip"), req("bolt_shaft"), req("armor_lining")));
        rows.add(heading("Armor"));
        rows.add(gear("Helmet", GearType.HELMET, req("helmet_core"), req("armor_plate"), req("armor_lining"), opt("binding_collar")));
        rows.add(gear("Chestplate", GearType.CHESTPLATE, req("chest_core"), req("armor_plate"), req("armor_lining"), opt("binding_collar")));
        rows.add(gear("Leggings", GearType.LEGGINGS, req("leggings_core"), req("armor_plate"), req("armor_lining"), opt("binding_collar")));
        rows.add(gear("Boots", GearType.BOOTS, req("boots_core"), req("armor_plate"), req("armor_lining"), opt("binding_collar")));
        return List.copyOf(rows);
    }

    /** The material a ghost icon of this part is drawn in: a plain one that makes the part, so the picture shows its shape. */
    public static String ghostMaterial(String partId) {
        String part = partId.substring(partId.indexOf(':') + 1);
        return switch (part) {
            case "bowstring" -> "barelytinkered:string";
            case "armor_lining", "binding_collar" -> "barelytinkered:leather";
            case "tool_handle", "long_shaft", "bow_limb", "crossbow_stock", "arrow_shaft", "bolt_shaft" -> "barelytinkered:wood";
            default -> "barelytinkered:iron";
        };
    }
}
