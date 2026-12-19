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

    private static final List<Row> FALLBACK_ROWS = build();

    private GearBlueprints() {}

    public static List<Row> rows() {
        TinkerDataRegistry reg = TinkerDataRegistry.instance();
        reg.ensureLoadedFromClasspath();
        var assemblies = reg.allAssemblies();
        if (assemblies.isEmpty()) {
            return FALLBACK_ROWS;
        }
        java.util.Map<String, List<Row>> grouped = new java.util.LinkedHashMap<>();
        for (String h : new String[] { "Tools", "Weapons", "Ranged", "Armor" }) {
            grouped.put(h, new ArrayList<>());
        }
        for (AssemblyRecipeDef recipe : assemblies) {
            GearTypeDef custom = reg.getGearType(recipe.gearType()).orElse(null);
            GearType base = custom != null ? custom.baseType() : GearType.fromItemId(recipe.gearType());
            String group = !recipe.group().isBlank() ? recipe.group()
                    : (custom != null ? custom.group() : GearTypeDef.defaultGroup(base));
            String label = !recipe.label().isBlank() ? recipe.label()
                    : (custom != null && !custom.displayName().isBlank() ? custom.displayName() : titleCase(recipe.gearType()));
            List<PartSlot> slots = new ArrayList<>();
            for (List<String> req : recipe.requiredSlots()) {
                if (!req.isEmpty()) {
                    slots.add(new PartSlot(req.get(0), false));
                }
            }
            for (String optPart : recipe.optionalParts()) {
                slots.add(new PartSlot(optPart, true));
            }
            grouped.computeIfAbsent(group, k -> new ArrayList<>()).add(new Row(label, base, List.copyOf(slots)));
        }
        List<Row> out = new ArrayList<>();
        for (var e : grouped.entrySet()) {
            if (!e.getValue().isEmpty()) {
                out.add(heading(e.getKey()));
                out.addAll(e.getValue());
            }
        }
        return List.copyOf(out);
    }

    private static String titleCase(String id) {
        String raw = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        String[] segs = raw.split("_");
        StringBuilder sb = new StringBuilder();
        for (String s : segs) {
            if (s.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(s.charAt(0))).append(s.substring(1));
        }
        return sb.toString();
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
