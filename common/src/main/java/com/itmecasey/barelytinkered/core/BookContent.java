package com.itmecasey.barelytinkered.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * What the guide book shows: four chapters (Materials, Parts, Augments, Stations) built from the loaded data, so materials, parts and
 * augments added by a datapack or a script appear in the book too. No Minecraft types.
 */
public final class BookContent {
    /**
     * The picture beside an entry: a "part" icon is a part item in a material (id is the part, material the material), an "item" icon is
     * a plain item or block item of this mod by its short name (an augment, or a station drawn as the block).
     */
    public record Icon(String kind, String id, String material) {
        public static Icon part(String partId, String materialId) {
            return new Icon("part", partId, materialId);
        }

        public static Icon item(String name) {
            return new Icon("item", name, "");
        }
    }

    /** One book entry: a title, a short right-hand label, lines of text, and the icon drawn beside it. */
    public record Entry(String title, String label, List<String> lines, Icon icon) {}

    public record Chapter(String name, List<Entry> entries) {}

    private static final Map<String, String> EFFECT = Map.ofEntries(
            Map.entry("aoe_mining", "Widens the mined area by one block on every side per level."),
            Map.entry("vein_mining", "Breaks a connected vein: 12, 24 or 40 blocks."),
            Map.entry("fortune", "Fortune on the blocks you mine."),
            Map.entry("silk_touch", "Silk touch on the blocks you mine."),
            Map.entry("auto_smelt_fire", "Smelts what you mine."),
            Map.entry("magnet", "Pulls drops and items toward you."),
            Map.entry("reach", "Extra reach."),
            Map.entry("bleed_pierce", "Bleeding and armor piercing hits."),
            Map.entry("lifesteal", "Heals you when you hit."),
            Map.entry("looting_xp", "More experience from kills."),
            Map.entry("kinetic_boost", "Extra damage while you are moving."),
            Map.entry("night_vision", "Night vision."),
            Map.entry("water_breathing", "Breathe underwater."),
            Map.entry("fire_resistance", "Resist fire."),
            Map.entry("saturation", "Restores food and saturation over time."),
            Map.entry("slow_hunger", "Hunger drains slower."),
            Map.entry("speed", "Speed boost."),
            Map.entry("jump_boost", "Jump boost."),
            Map.entry("creative_flight", "Creative flight."),
            Map.entry("mining_speed", "Mining speed: +25%, +50% and +100% at levels 1 to 3."),
            Map.entry("durability", "Durability +25% per level up to +100% at level 4; at level 5 the gear cannot lose durability."),
            Map.entry("expansion", "Gives two slots for the one it takes, and permanently lowers the gear's base stats by a rolled 8% to 32%."));

    private static final Map<String, String> CATEGORY = Map.of(
            "harvest_tools", "Tools", "melee_weapons", "Melee", "ranged_weapons", "Ranged", "throwable_weapons", "Thrown",
            "helmet", "Helmet", "chestplate", "Chestplate", "leggings", "Leggings", "boots", "Boots",
            "pickaxe", "Pickaxe", "shovel", "Shovel");

    private static final Map<String, String> MAKES = Map.of(
            "head", "heads and blades", "handle", "handles", "binding", "bindings", "armor_plate", "armor plates", "armor_lining", "armor linings");

    private BookContent() {}

    public static List<Chapter> chapters(TinkerDataRegistry registry) {
        return List.of(materials(registry), parts(registry), augments(registry), stations(registry));
    }

    public static Chapter materials(TinkerDataRegistry registry) {
        List<MaterialDef> mats = new ArrayList<>(registry.allMaterials());
        mats.sort(Comparator.comparingInt(MaterialDef::tier).thenComparing(MaterialDef::id));
        List<Entry> out = new ArrayList<>();
        for (MaterialDef m : mats) {
            List<String> lines = new ArrayList<>();
            lines.add("Made from " + ingredients(m) + (m.requiresExternalTag() ? ", which another mod must add." : "."));
            List<String> makes = new ArrayList<>();
            for (Map.Entry<String, String> e : MAKES.entrySet()) {
                if (m.parts().containsKey(e.getKey())) {
                    makes.add(e.getValue());
                }
            }
            makes.sort(Comparator.naturalOrder());
            lines.add("Makes " + String.join(", ", makes) + ".");
            MaterialDef.CategoryStats head = m.parts().get("head");
            if (head != null) {
                lines.add("Head: durability " + head.durability() + ", mining speed " + trim(head.miningSpeed()) + ", damage " + trim(head.attackDamage()) + ".");
            }
            Set<String> traits = new LinkedHashSet<>();
            for (MaterialDef.CategoryStats s : m.parts().values()) {
                for (TraitInstance t : s.traits()) {
                    traits.add(pretty(t.id()));
                }
            }
            if (!traits.isEmpty()) {
                lines.add("Traits: " + String.join(", ", traits) + ".");
            }
            out.add(new Entry(pretty(m.id()), "Tier " + m.tier(), lines, materialIcon(m)));
        }
        return new Chapter("Materials", out);
    }

    public static Chapter parts(TinkerDataRegistry registry) {
        List<PartDef> parts = new ArrayList<>(registry.allParts());
        parts.sort(Comparator.comparing((PartDef p) -> p.station().ordinal()).thenComparing(PartDef::id));
        List<Entry> out = new ArrayList<>();
        for (PartDef p : parts) {
            List<String> lines = new ArrayList<>();
            lines.add("Made at the " + stationName(p.station()) + ", " + p.materialCost() + " material each.");
            List<String> gear = new ArrayList<>();
            for (GearBlueprints.Row row : GearBlueprints.rows()) {
                if (!row.heading() && row.slots().stream().anyMatch(s -> s.partId().equals(p.id()))) {
                    gear.add(row.label());
                }
            }
            if (!gear.isEmpty()) {
                lines.add("Goes into: " + String.join(", ", gear) + ".");
            }
            long materials = registry.allMaterials().stream().filter(m -> GearStatCalculator.supportsPart(m, p)).count();
            lines.add(materials + " materials can make it.");
            out.add(new Entry(pretty(p.id()), stationName(p.station()), lines, partIcon(p, registry)));
        }
        return new Chapter("Parts", out);
    }

    public static Chapter augments(TinkerDataRegistry registry) {
        List<AugmentDef> augs = new ArrayList<>(registry.allAugments());
        augs.sort(Comparator.comparing(AugmentDef::id));
        List<Entry> out = new ArrayList<>();
        for (AugmentDef a : augs) {
            List<String> lines = new ArrayList<>();
            String effect = EFFECT.get(shortId(a.effectType()));
            lines.add(effect != null ? effect : pretty(a.effectType()) + ".");
            lines.add("Fits: " + fits(a) + ".");
            String slots;
            if (a.randomLevel() || a.flatSlotCost()) {
                slots = a.slotCostPerLevel() + " slot at any level";
            } else {
                slots = a.slotCostPerLevel() + " slot" + (a.slotCostPerLevel() == 1 ? "" : "s") + " per level";
            }
            lines.add((a.maxLevel() > 1 && !a.randomLevel() ? "Up to level " + a.maxLevel() + ", " : "") + slots + ".");
            if (a.permanent()) {
                lines.add("Permanent: it cannot be taken out.");
            }
            if (!a.incompatibleWith().isEmpty()) {
                List<String> not = new ArrayList<>();
                a.incompatibleWith().forEach(x -> not.add(pretty(x)));
                lines.add("Cannot share a piece with " + String.join(", ", not) + ".");
            }
            out.add(new Entry(pretty(a.id()), a.maxLevel() > 1 && !a.randomLevel() ? "Level 1 to " + a.maxLevel() : "One level", lines,
                    Icon.item("augment_" + shortId(a.id()))));
        }
        return new Chapter("Augments", out);
    }

    public static Chapter stations(TinkerDataRegistry registry) {
        return new Chapter("Stations", List.of(
                new Entry("Forging Anvil", "Heads and cores", List.of(
                        "Forges the hard parts from metal: pickaxe heads, blades, tips and armor cores. Needs a Forging Hammer."),
                        Icon.item("forging_anvil")),
                new Entry("Smeltry", "Alloys", smeltryLines(registry), Icon.item("smeltry")),
                new Entry("Sewing Machine", "Soft parts", List.of(
                        "Sews armor linings and bindings from leather, string, wool, paper and phantom membrane. Needs thread."),
                        Icon.item("sewing_machine")),
                new Entry("Part Bench", "Wooden parts", List.of(
                        "Cuts handles, shafts, limbs and stocks from planks and other wood."),
                        Icon.item("part_bench")),
                new Entry("Assembly Table", "Gear and augments", List.of(
                        "Assemble: put the parts of a tool, weapon or armor piece in the ring of five slots. The fifth slot takes an optional binding.",
                        "Socket: add an augment to finished gear, or take one out with an extraction catalyst.",
                        "Repair: restore durability with the gear's own materials.",
                        "Disassemble: take a piece back apart into its parts.",
                        "Swap part: replace one part of finished gear with another."),
                        Icon.item("assembly_table"))));
    }

    /** A part in this material to stand for it: a pickaxe head when it makes heads, otherwise its lining or binding. */
    private static Icon materialIcon(MaterialDef m) {
        String part = m.parts().containsKey("head") ? "barelytinkered:pickaxe_head"
                : m.parts().containsKey("armor_lining") ? "barelytinkered:armor_lining" : "barelytinkered:binding_collar";
        return Icon.part(part, m.id());
    }

    /** The part shown in a common material that can make it (iron, wood, leather or string first). */
    private static Icon partIcon(PartDef p, TinkerDataRegistry registry) {
        for (String preferred : List.of("barelytinkered:iron", "barelytinkered:wood", "barelytinkered:leather", "barelytinkered:string")) {
            var m = registry.getMaterial(preferred).orElse(null);
            if (m != null && GearStatCalculator.supportsPart(m, p)) {
                return Icon.part(p.id(), preferred);
            }
        }
        return Icon.part(p.id(), registry.allMaterials().stream().filter(m -> GearStatCalculator.supportsPart(m, p))
                .map(MaterialDef::id).findFirst().orElse("barelytinkered:iron"));
    }

    /** What the Smeltry does, then one line for each alloy it makes: what goes in, what comes out and how long it takes. */
    private static List<String> smeltryLines(TinkerDataRegistry registry) {
        List<String> lines = new ArrayList<>();
        lines.add("Put two kinds of ingot in the top slots and a fuel (coal, blaze powder or redstone) below them. It works by itself, and burns one piece of fuel for each batch.");
        List<AlloyRecipeDef> alloys = new ArrayList<>(registry.allAlloys());
        alloys.sort(Comparator.comparing(AlloyRecipeDef::id));
        for (AlloyRecipeDef a : alloys) {
            List<String> in = new ArrayList<>();
            for (AlloyRecipeDef.IngredientSpec spec : a.inputs()) {
                String name = spec.tag() != null && !spec.tag().isEmpty() ? tagName(spec.tag()) : pretty(spec.item()).toLowerCase(Locale.ROOT);
                in.add(spec.count() + " " + name);
            }
            lines.add(pretty(a.resultItem()) + ": " + String.join(" and ", in) + " make " + a.resultCount() + ", in " + (a.duration() / 20) + " seconds.");
        }
        return lines;
    }

    /** "c:ingots/copper" becomes "copper", "minecraft:coals" becomes "coal". */
    private static String tagName(String tag) {
        String path = tag.substring(tag.indexOf(':') + 1);
        String last = path.contains("/") ? path.substring(path.lastIndexOf('/') + 1) : path;
        return last.endsWith("s") && !path.contains("/") ? last.substring(0, last.length() - 1) : last.replace('_', ' ');
    }

    private static String fits(AugmentDef a) {
        Set<String> labels = new LinkedHashSet<>();
        for (String c : a.applicableCategories()) {
            labels.add(CATEGORY.getOrDefault(shortId(c), pretty(c)));
        }
        return labels.size() >= 7 ? "any gear" : String.join(", ", labels);
    }

    private static String ingredients(MaterialDef m) {
        List<String> names = new ArrayList<>();
        for (String tag : m.ingredientTags()) {
            String path = tag.substring(tag.indexOf(':') + 1);
            names.add(path.contains("/") ? pretty(path.substring(path.indexOf('/') + 1)).toLowerCase(Locale.ROOT) + (path.startsWith("ingots") ? " ingots" : "") : pretty(path).toLowerCase(Locale.ROOT));
        }
        for (String item : m.ingredientItems()) {
            names.add(pretty(item).toLowerCase(Locale.ROOT));
        }
        return names.isEmpty() ? "its own ingredient" : String.join(" or ", names);
    }

    private static String stationName(StationType s) {
        return switch (s) {
            case FORGING_ANVIL -> "Forging Anvil";
            case SEWING_MACHINE -> "Sewing Machine";
            case PART_BENCH -> "Part Bench";
            case ASSEMBLY_TABLE -> "Assembly Table";
            case SMELTRY -> "Smeltry";
        };
    }

    private static String shortId(String id) {
        return id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
    }

    private static String trim(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(Math.round(v * 100.0) / 100.0);
    }

    /** "barelytinkered:damascus_steel" becomes "Damascus Steel". */
    public static String pretty(String id) {
        StringBuilder sb = new StringBuilder();
        for (String word : shortId(id).split("_")) {
            if (word.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return sb.toString();
    }
}
