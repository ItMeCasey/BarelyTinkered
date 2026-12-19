package com.itmecasey.barelytinkered.compat;

import com.itmecasey.barelytinkered.BarelyTinkered;
import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.core.AlloyRecipeDef;
import com.itmecasey.barelytinkered.core.AugmentDef;
import com.itmecasey.barelytinkered.core.GearInstanceData;
import com.itmecasey.barelytinkered.core.GearInstanceData.PartInstance;
import com.itmecasey.barelytinkered.core.GearType;
import com.itmecasey.barelytinkered.core.GearStatCalculator;
import com.itmecasey.barelytinkered.core.MaterialDef;
import com.itmecasey.barelytinkered.core.PartDef;
import com.itmecasey.barelytinkered.core.StationServices;
import com.itmecasey.barelytinkered.core.StationType;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What every recipe viewer plugin shows, built from {@link TinkerDataRegistry} and {@link StationServices}, the same rules the game
 * runs: one page for each part a station can make from each material, one for each gear type the Assembly Table builds, one for each
 * alloy and one for each augment. No viewer classes are used here, so it loads with or without any viewer installed.
 */
public final class ViewerData {
    private ViewerData() {
    }

    public enum Kind {
        FORGING("forging_anvil", "forging_anvil"),
        SEWING("sewing_machine", "sewing_machine"),
        BENCH("part_bench", "part_bench"),
        ASSEMBLY("assembly_table", "assembly_table"),
        ALLOY("alloying", "smeltry"),
        AUGMENT("augments", "assembly_table");

        private final String path;
        private final String station;

        Kind(String path, String station) {
            this.path = path;
            this.station = station;
        }

        public String path() {
            return path;
        }

        /** The item that stands for the category: the station block. */
        public ItemStack stationStack() {
            return new ItemStack(ModContent.item(station));
        }

        public Component title() {
            return Component.translatable("viewer.barelytinkered." + path);
        }
    }

    /** One page: a list of alternatives for each input slot, the outputs and an optional line of text under them. */
    public record Page(Kind kind, String id, List<List<ItemStack>> inputs, List<ItemStack> outputs, Component note) {
    }

    /** The parts of each gear type that the Assembly Table accepts (the required ones; a binding collar is optional on most). */
    static final Map<GearType, List<String>> ASSEMBLY = new LinkedHashMap<>();

    static {
        ASSEMBLY.put(GearType.PICKAXE, List.of("pickaxe_head", "tool_handle"));
        ASSEMBLY.put(GearType.AXE, List.of("axe_blade", "tool_handle"));
        ASSEMBLY.put(GearType.SHOVEL, List.of("shovel_head", "tool_handle"));
        ASSEMBLY.put(GearType.HAMMER, List.of("heavy_plate", "tool_handle"));
        ASSEMBLY.put(GearType.TRINITY_TOOL, List.of("pickaxe_head", "axe_blade", "shovel_head", "tool_handle"));
        ASSEMBLY.put(GearType.SWORD, List.of("sword_blade", "sword_crossguard", "tool_handle"));
        ASSEMBLY.put(GearType.SCIMITAR, List.of("scimitar_blade", "sword_crossguard", "tool_handle"));
        ASSEMBLY.put(GearType.CLEAVER, List.of("cleaver_blade", "long_shaft"));
        ASSEMBLY.put(GearType.SPEAR, List.of("spear_tip", "long_shaft"));
        ASSEMBLY.put(GearType.JAVELIN, List.of("javelin_head", "long_shaft"));
        ASSEMBLY.put(GearType.WARHAMMER, List.of("warhammer_head", "long_shaft"));
        ASSEMBLY.put(GearType.THROWING_KNIFE, List.of("throwing_blade", "tool_handle"));
        ASSEMBLY.put(GearType.BOW, List.of("bow_limb", "bow_limb", "bowstring", "tool_handle"));
        ASSEMBLY.put(GearType.CROSSBOW, List.of("crossbow_stock", "crossbow_prod", "bowstring"));
        ASSEMBLY.put(GearType.ARROW, List.of("arrow_tip", "arrow_shaft", "armor_lining"));
        ASSEMBLY.put(GearType.BOLT, List.of("bolt_tip", "bolt_shaft", "armor_lining"));
        ASSEMBLY.put(GearType.HELMET, List.of("helmet_core", "armor_plate", "armor_lining"));
        ASSEMBLY.put(GearType.CHESTPLATE, List.of("chest_core", "armor_plate", "armor_lining"));
        ASSEMBLY.put(GearType.LEGGINGS, List.of("leggings_core", "armor_plate", "armor_lining"));
        ASSEMBLY.put(GearType.BOOTS, List.of("boots_core", "armor_plate", "armor_lining"));
    }

    private static final String[] PREFERRED_MATERIALS = {"steel", "wood", "string", "leather", "wool", "flint"};

    /** A random-level augment always shows level 1 on its page, so the page does not change between runs. */
    private static final java.util.Random LOWEST_ROLL = new java.util.Random() {
        @Override
        public int nextInt(int bound) {
            return 0;
        }
    };

    private static volatile List<Page> cache;

    /** Every page of every kind. Built on first use and again after {@link #reset()}. */
    public static List<Page> all() {
        List<Page> pages = cache;
        if (pages == null) {
            pages = build();
            cache = pages;
        }
        return pages;
    }

    public static void reset() {
        cache = null;
    }

    public static List<Page> pages(Kind kind) {
        List<Page> out = new ArrayList<>();
        for (Page page : all()) {
            if (page.kind() == kind) {
                out.add(page);
            }
        }
        return out;
    }

    public static boolean hasPages(Kind kind) {
        for (Page page : all()) {
            if (page.kind() == kind) {
                return true;
            }
        }
        return false;
    }

    private static List<Page> build() {
        TinkerDataRegistry registry = TinkerDataRegistry.instance();
        registry.ensureLoadedFromClasspath();
        List<Page> pages = new ArrayList<>();
        addParts(registry, pages);
        addAssembly(registry, pages);
        addAlloys(registry, pages);
        addAugments(registry, pages);
        BarelyTinkered.LOGGER.info("Built {} recipe viewer pages", pages.size());
        return pages;
    }

    private static void addParts(TinkerDataRegistry registry, List<Page> pages) {
        for (StationType station : new StationType[] {StationType.FORGING_ANVIL, StationType.SEWING_MACHINE, StationType.PART_BENCH}) {
            Kind kind = station == StationType.FORGING_ANVIL ? Kind.FORGING : station == StationType.SEWING_MACHINE ? Kind.SEWING : Kind.BENCH;
            for (PartDef part : registry.partsForStation(station)) {
                for (MaterialDef mat : registry.allMaterials()) {
                    int available = part.materialCost();
                    if (StationServices.tryCraftPart(station, part.id(), mat.id(), available, true, true, registry).isEmpty()) {
                        continue;
                    }
                    List<ItemStack> material = materialItems(mat, part.materialCost());
                    if (material.isEmpty()) {
                        continue;
                    }
                    List<List<ItemStack>> inputs = new ArrayList<>();
                    inputs.add(material);
                    if (station == StationType.FORGING_ANVIL) {
                        inputs.add(List.of(new ItemStack(ModContent.item("forging_hammer"))));
                    } else if (station == StationType.SEWING_MACHINE) {
                        inputs.add(List.of(new ItemStack(ModContent.item("thread_spool")), new ItemStack(Items.STRING)));
                    }
                    pages.add(new Page(kind, shortId(part.id()) + "/" + shortId(mat.id()), inputs,
                            List.of(TinkerStacks.createPartStack(part.id(), mat.id())), Component.literal(TinkerStacks.prettyId(part.id()))));
                }
            }
        }
    }

    private static void addAssembly(TinkerDataRegistry registry, List<Page> pages) {
        var assemblies = registry.allAssemblies();
        if (assemblies.isEmpty()) {
            for (Map.Entry<GearType, List<String>> e : ASSEMBLY.entrySet()) {
                List<PartInstance> parts = representativeParts(registry, e.getValue());
                if (parts == null) continue;
                var result = StationServices.tryAssemble(parts, registry);
                if (result.isEmpty() || result.get().gear().gearType() != e.getKey()) continue;
                List<List<ItemStack>> inputs = new ArrayList<>();
                for (PartInstance p : parts) inputs.add(List.of(TinkerStacks.createPartStack(p.partId(), p.materialId())));
                pages.add(new Page(Kind.ASSEMBLY, e.getKey().itemId(), inputs,
                        List.of(TinkerStacks.createGearStack(result.get().gear(), result.get().outputCount())),
                        Component.translatable("item.barelytinkered." + e.getKey().itemId())));
            }
            return;
        }
        for (com.itmecasey.barelytinkered.core.AssemblyRecipeDef recipe : assemblies) {
            List<PartInstance> parts = representativeParts(registry, recipe.representativeRequiredParts());
            if (parts == null) {
                continue;
            }
            var result = StationServices.tryAssemble(parts, registry);
            if (result.isEmpty()) {
                BarelyTinkered.LOGGER.warn("Viewer page for {} skipped: the Assembly Table does not build it from {}", recipe.id(), parts);
                continue;
            }
            GearInstanceData built = result.get().gear();
            List<List<ItemStack>> inputs = new ArrayList<>();
            for (PartInstance p : parts) {
                inputs.add(List.of(TinkerStacks.createPartStack(p.partId(), p.materialId())));
            }
            Component title = built.customGearId().isEmpty()
                    ? Component.translatable("item.barelytinkered." + built.gearType().itemId())
                    : Component.literal(built.displayLabel(registry));
            pages.add(new Page(Kind.ASSEMBLY, shortId(recipe.id()), inputs,
                    List.of(TinkerStacks.createGearStack(built, result.get().outputCount())), title));
        }
    }

    private static void addAlloys(TinkerDataRegistry registry, List<Page> pages) {
        for (AlloyRecipeDef alloy : registry.allAlloys()) {
            List<List<ItemStack>> inputs = new ArrayList<>();
            for (AlloyRecipeDef.IngredientSpec spec : alloy.inputs()) {
                List<ItemStack> options = new ArrayList<>();
                if (spec.item() != null && !spec.item().isEmpty()) {
                    itemStack(spec.item(), spec.count(), options);
                }
                if (spec.tag() != null && !spec.tag().isEmpty()) {
                    tagStacks(spec.tag(), spec.count(), options);
                }
                if (options.isEmpty()) {
                    inputs = null;
                    break;
                }
                inputs.add(options);
            }
            if (inputs == null) {
                continue;
            }
            if (alloy.requiresFlux()) {
                List<ItemStack> flux = new ArrayList<>();
                tagStacks("minecraft:coals", 1, flux);
                flux.add(new ItemStack(Items.BLAZE_POWDER));
                flux.add(new ItemStack(Items.REDSTONE));
                inputs.add(flux);
            }
            List<ItemStack> out = new ArrayList<>();
            itemStack(alloy.resultItem(), alloy.resultCount(), out);
            if (out.isEmpty()) {
                continue;
            }
            pages.add(new Page(Kind.ALLOY, shortId(alloy.id()), inputs, List.of(out.get(0)), Component.translatable("viewer.barelytinkered.alloy_note", alloy.duration() / 20)));
        }
    }

    private static void addAugments(TinkerDataRegistry registry, List<Page> pages) {
        for (AugmentDef augment : registry.allAugments()) {
            List<ItemStack> gearOptions = new ArrayList<>();
            List<ItemStack> sockets = new ArrayList<>();
            var assemblies = registry.allAssemblies();
            if (!assemblies.isEmpty()) {
                for (com.itmecasey.barelytinkered.core.AssemblyRecipeDef recipe : assemblies) {
                    List<PartInstance> parts = representativeParts(registry, recipe.representativeRequiredParts());
                    if (parts == null) continue;
                    var built = StationServices.tryAssemble(parts, registry);
                    if (built.isEmpty() || built.get().gear().gearType().isAmmo()
                            || !built.get().gear().matchesAnyCategory(augment.applicableCategories(), registry)) {
                        continue;
                    }
                    var socketed = StationServices.trySocketAugment(built.get().gear(), augment.id(), registry, LOWEST_ROLL);
                    gearOptions.add(TinkerStacks.createGearStack(built.get().gear(), 1));
                    sockets.add(TinkerStacks.createGearStack(socketed.orElse(built.get().gear()), 1));
                }
            } else {
                for (Map.Entry<GearType, List<String>> e : ASSEMBLY.entrySet()) {
                    if (e.getKey().isAmmo() || !e.getKey().matchesAnyCategory(augment.applicableCategories())) {
                        continue;
                    }
                    List<PartInstance> parts = representativeParts(registry, e.getValue());
                    if (parts == null) {
                        continue;
                    }
                    var built = StationServices.tryAssemble(parts, registry);
                    if (built.isEmpty()) {
                        continue;
                    }
                    var socketed = StationServices.trySocketAugment(built.get().gear(), augment.id(), registry, LOWEST_ROLL);
                    gearOptions.add(TinkerStacks.createGearStack(built.get().gear(), 1));
                    sockets.add(TinkerStacks.createGearStack(socketed.orElse(built.get().gear()), 1));
                }
            }
            List<ItemStack> item = new ArrayList<>();
            itemStack(augment.displayItem(), 1, item);
            if (gearOptions.isEmpty() || item.isEmpty()) {
                continue;
            }
            Component note = augment.randomLevel()
                    ? Component.translatable("viewer.barelytinkered.augment_note_random", augment.maxLevel())
                    : Component.translatable(augment.flatSlotCost() ? "viewer.barelytinkered.augment_note_flat" : "viewer.barelytinkered.augment_note",
                            augment.maxLevel(), augment.slotCostPerLevel());
            if (augment.permanent()) {
                note = Component.empty().append(note).append(Component.translatable("viewer.barelytinkered.augment_permanent"));
            }
            pages.add(new Page(Kind.AUGMENT, shortId(augment.id()), List.of(gearOptions, item), sockets, note));
        }
    }

    /** One material per part, preferring the common ones, that the part accepts; null when a part has none. */
    static List<PartInstance> representativeParts(TinkerDataRegistry registry, List<String> partIds) {
        List<PartInstance> out = new ArrayList<>();
        for (String rawId : partIds) {
            String fullId = rawId.contains(":") ? rawId : "barelytinkered:" + rawId;
            PartDef part = registry.getPart(fullId).orElse(null);
            if (part == null) {
                return null;
            }
            MaterialDef chosen = null;
            for (String name : PREFERRED_MATERIALS) {
                MaterialDef m = registry.getMaterial("barelytinkered:" + name).orElse(null);
                if (m != null && m.craftable() && GearStatCalculator.supportsPart(m, part)) {
                    chosen = m;
                    break;
                }
            }
            if (chosen == null) {
                for (MaterialDef m : registry.allMaterials()) {
                    if (m.craftable() && GearStatCalculator.supportsPart(m, part)) {
                        chosen = m;
                        break;
                    }
                }
            }
            if (chosen == null) {
                return null;
            }
            out.add(new PartInstance(part.id(), chosen.id()));
        }
        return out;
    }

    private static List<ItemStack> materialItems(MaterialDef mat, int count) {
        List<ItemStack> out = new ArrayList<>();
        for (String id : mat.ingredientItems()) {
            itemStack(id, count, out);
        }
        for (String tag : mat.ingredientTags()) {
            tagStacks(tag, count, out);
        }
        return out;
    }

    private static void itemStack(String id, int count, List<ItemStack> out) {
        ResourceLocation identifier = ResourceLocation.tryParse(id);
        if (identifier == null) {
            return;
        }
        Item item = BuiltInRegistries.ITEM.getOptional(identifier).orElse(null);
        if (item != null && item != Items.AIR) {
            out.add(new ItemStack(item, count));
        }
    }

    private static void tagStacks(String tag, int count, List<ItemStack> out) {
        ResourceLocation identifier = ResourceLocation.tryParse(tag);
        if (identifier == null) {
            return;
        }
        BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, identifier))
                .ifPresent(set -> set.forEach(holder -> out.add(new ItemStack(holder.value(), count))));
    }

    /** An id in this mod's namespace. Plugin classes are loaded before registration, so they must not touch ModContent in static code. */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("barelytinkered", path);
    }

    static String shortId(String id) {
        int i = id.indexOf(':');
        return i < 0 ? id : id.substring(i + 1);
    }
}
