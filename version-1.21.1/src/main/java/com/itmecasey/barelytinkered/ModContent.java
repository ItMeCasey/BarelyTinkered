package com.itmecasey.barelytinkered;

import com.itmecasey.barelytinkered.block.AssemblyTableBlockEntity;
import com.itmecasey.barelytinkered.block.ForgingAnvilBlockEntity;
import com.itmecasey.barelytinkered.block.SmeltryBlockEntity;
import com.itmecasey.barelytinkered.block.PartBenchBlockEntity;
import com.itmecasey.barelytinkered.block.SewingMachineBlockEntity;
import com.itmecasey.barelytinkered.block.StationBlock;
import com.itmecasey.barelytinkered.core.AugmentDef;
import com.itmecasey.barelytinkered.core.GearInstanceData.PartInstance;
import com.itmecasey.barelytinkered.core.GearStatCalculator;
import com.itmecasey.barelytinkered.core.GearType;
import com.itmecasey.barelytinkered.core.StationServices;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import com.itmecasey.barelytinkered.data.TinkerDataComponents;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import com.itmecasey.barelytinkered.entity.ModularProjectileEntity;
import com.itmecasey.barelytinkered.item.AugmentItem;
import com.itmecasey.barelytinkered.item.ForgingHammerItem;
import com.itmecasey.barelytinkered.item.ModularAmmoItem;
import com.itmecasey.barelytinkered.item.ModularArmorItem;
import com.itmecasey.barelytinkered.item.ModularBowItem;
import com.itmecasey.barelytinkered.item.ModularCrossbowItem;
import com.itmecasey.barelytinkered.item.ModularGearItem;
import com.itmecasey.barelytinkered.item.ModularPartItem;
import com.itmecasey.barelytinkered.menu.AssemblyTableMenu;
import com.itmecasey.barelytinkered.menu.ForgingAnvilMenu;
import com.itmecasey.barelytinkered.menu.SmeltryMenu;
import com.itmecasey.barelytinkered.menu.PartBenchMenu;
import com.itmecasey.barelytinkered.menu.SewingMachineMenu;
import java.util.LinkedHashMap;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Every block, item, block entity, menu, data component, and entity registered by Barely Tinkered. */
public final class ModContent {
    public static final String MODID = BarelyTinkered.MODID;

    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static final Map<String, ModularPartItem> PART_SHAPE_ITEMS = new LinkedHashMap<>();
    private static final Map<PartInstance, ModularPartItem> LEGACY_PART_VARIANTS = new LinkedHashMap<>();
    private static final Map<String, Item> LEGACY_GEAR_SHIMS = new LinkedHashMap<>();
    private static final Map<Item, Item> LEGACY_TO_CANONICAL_GEAR = new LinkedHashMap<>();
    private static final String[] DEFAULT_MATERIALS = {"iron", "wood", "leather", "string", "flint", "wool"};

    public static final Block FORGING_ANVIL;
    public static final Block SMELTRY;
    public static final Block SEWING_MACHINE;
    public static final Block PART_BENCH;
    public static final Block ASSEMBLY_TABLE;

    public static final BlockEntityType<ForgingAnvilBlockEntity> FORGING_ANVIL_BE;
    public static final BlockEntityType<SmeltryBlockEntity> SMELTRY_BE;
    public static final BlockEntityType<SewingMachineBlockEntity> SEWING_MACHINE_BE;
    public static final BlockEntityType<PartBenchBlockEntity> PART_BENCH_BE;
    public static final BlockEntityType<AssemblyTableBlockEntity> ASSEMBLY_TABLE_BE;

    /** The shared worn model: a plating and a mail layer dyed with the core's material color, and a fixed leather lining. Every number is overridden by the stack. */
    public static final ArmorMaterial ARMOR_MATERIAL = new ArmorMaterial(
            java.util.Map.of(ArmorItem.Type.HELMET, 1, ArmorItem.Type.CHESTPLATE, 1, ArmorItem.Type.LEGGINGS, 1, ArmorItem.Type.BOOTS, 1),
            15, SoundEvents.ARMOR_EQUIP_IRON, () -> Ingredient.EMPTY,
            List.of(new ArmorMaterial.Layer(id("modular_plating"), "", true),
                    new ArmorMaterial.Layer(id("modular_mail"), "", true),
                    new ArmorMaterial.Layer(id("modular_lining"), "", false)),
            0.0F, 0.0F);
    public static final Holder<ArmorMaterial> ARMOR_MATERIAL_HOLDER = Holder.direct(ARMOR_MATERIAL);

    public static final MenuType<ForgingAnvilMenu> FORGING_ANVIL_MENU = new MenuType<>(ForgingAnvilMenu::new, FeatureFlags.VANILLA_SET);
    public static final MenuType<SmeltryMenu> SMELTRY_MENU = new MenuType<>(SmeltryMenu::new, FeatureFlags.VANILLA_SET);
    public static final MenuType<SewingMachineMenu> SEWING_MACHINE_MENU = new MenuType<>(SewingMachineMenu::new, FeatureFlags.VANILLA_SET);
    public static final MenuType<PartBenchMenu> PART_BENCH_MENU = new MenuType<>(PartBenchMenu::new, FeatureFlags.VANILLA_SET);
    public static final MenuType<AssemblyTableMenu> ASSEMBLY_TABLE_MENU = new MenuType<>(AssemblyTableMenu::new, FeatureFlags.VANILLA_SET);

    public static final EntityType<ModularProjectileEntity> MODULAR_PROJECTILE = EntityType.Builder
            .<ModularProjectileEntity>of(ModularProjectileEntity::new, MobCategory.MISC)
            .sized(0.5F, 0.5F)
            .clientTrackingRange(4)
            .updateInterval(20)
            .build("modular_projectile");

    private static final List<String> AUGMENT_NAMES = List.of(
            "silken_mesh", "prospector_lens", "thermal_core", "blasting_charge",
            "vein_resonator", "telescopic_shaft", "serrated_edge", "siphoning_fang",
            "kinetic_capacitor", "soul_snare", "night_optics", "magnet_coil",
            "nourishing_weave", "hunger_ward", "aquatic_lung", "ember_ward", "swift_stride", "spring_heel", "flight_core", "hollow_lattice", "haste_core", "eternal_core"
    );

    static {
        FORGING_ANVIL = block("forging_anvil", new StationBlock(blockProps("forging_anvil").noOcclusion().mapColor(MapColor.METAL).strength(4.0F, 12.0F).sound(SoundType.ANVIL).requiresCorrectToolForDrops(), ForgingAnvilBlockEntity::new));
        SMELTRY = block("smeltry", new com.itmecasey.barelytinkered.block.SmeltryBlock(blockProps("smeltry").noOcclusion().mapColor(MapColor.STONE).strength(3.5F, 8.0F).sound(SoundType.STONE).requiresCorrectToolForDrops(), SmeltryBlockEntity::new));
        SEWING_MACHINE = block("sewing_machine", new StationBlock(blockProps("sewing_machine").noOcclusion().mapColor(MapColor.WOOD).strength(2.5F, 5.0F).sound(SoundType.WOOD), SewingMachineBlockEntity::new));
        PART_BENCH = block("part_bench", new StationBlock(blockProps("part_bench").noOcclusion().mapColor(MapColor.WOOD).strength(2.5F, 5.0F).sound(SoundType.WOOD), PartBenchBlockEntity::new));
        ASSEMBLY_TABLE = block("assembly_table", new StationBlock(blockProps("assembly_table").noOcclusion().mapColor(MapColor.METAL).strength(3.5F, 8.0F).sound(SoundType.METAL).requiresCorrectToolForDrops(), AssemblyTableBlockEntity::new));

        FORGING_ANVIL_BE = BlockEntityType.Builder.of(ForgingAnvilBlockEntity::new, FORGING_ANVIL).build(null);
        SMELTRY_BE = BlockEntityType.Builder.of(SmeltryBlockEntity::new, SMELTRY).build(null);
        SEWING_MACHINE_BE = BlockEntityType.Builder.of(SewingMachineBlockEntity::new, SEWING_MACHINE).build(null);
        PART_BENCH_BE = BlockEntityType.Builder.of(PartBenchBlockEntity::new, PART_BENCH).build(null);
        ASSEMBLY_TABLE_BE = BlockEntityType.Builder.of(AssemblyTableBlockEntity::new, ASSEMBLY_TABLE).build(null);

        item("forging_hammer", new ForgingHammerItem(itemProps("forging_hammer")));
        item("thread_spool", new Item(itemProps("thread_spool")));
        item("guide_book", new com.itmecasey.barelytinkered.item.GuideBookItem(itemProps("guide_book")));
        item("beeswax_resin", new Item(itemProps("beeswax_resin")));
        item("extraction_catalyst", new Item(itemProps("extraction_catalyst")));
        item("modular_part", new ModularPartItem(itemProps("modular_part"), null));
        registerBundledParts();

        for (String alloy : List.of("bronze_ingot", "steel_ingot", "brass_ingot", "electrum_ingot", "damascus_steel_ingot", "nethersteel_ingot")) {
            item(alloy, new Item(itemProps(alloy)));
        }

        for (String aug : AUGMENT_NAMES) {
            item("augment_" + aug, new AugmentItem(MODID + ":" + aug, itemProps("augment_" + aug)));
        }

        for (GearType gt : GearType.values()) {
            Item gearItem = switch (gt) {
                case BOW -> new ModularBowItem(itemProps(gt.itemId()));
                case CROSSBOW -> new ModularCrossbowItem(itemProps(gt.itemId()));
                case ARROW, BOLT -> new ModularAmmoItem(gt, itemProps(gt.itemId()));
                case HELMET, CHESTPLATE, LEGGINGS, BOOTS -> new ModularArmorItem(gt, ARMOR_MATERIAL_HOLDER, itemProps(gt.itemId()));
                default -> new ModularGearItem(gt, itemProps(gt.itemId()));
            };
            item(gt.itemId(), gearItem);
        }
    }

    private ModContent() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    private static BlockBehaviour.Properties blockProps(String name) {
        return BlockBehaviour.Properties.of();
    }

    private static Item.Properties itemProps(String name) {
        return new Item.Properties();
    }

    private static Block block(String name, Block block) {
        BLOCKS.put(name, block);
        ITEMS.put(name, new BlockItem(block, itemProps(name)));
        return block;
    }

    private static void item(String name, Item item) {
        ITEMS.put(name, item);
    }

    private static void registerBundledParts() {
        TinkerDataRegistry registry = TinkerDataRegistry.bundledDefinitions();
        for (var part : registry.allParts()) {
            String partPath = ResourceLocation.parse(part.id()).getPath();
            String defaultMat = defaultMaterialId(part, registry);
            ModularPartItem shapeItem = new ModularPartItem(itemProps(partPath), part.id(), defaultMat);
            item(partPath, shapeItem);
            PART_SHAPE_ITEMS.put(part.id(), shapeItem);
            for (var material : registry.allMaterials()) {
                if (!GearStatCalculator.supportsPart(material, part)) {
                    continue;
                }
                String path = "parts/" + ResourceLocation.parse(material.id()).getPath() + "/" + partPath;
                PartInstance variant = new PartInstance(part.id(), material.id());
                ModularPartItem item = new ModularPartItem(itemProps(path), variant);
                item(path, item);
                LEGACY_PART_VARIANTS.put(variant, item);
            }
        }
    }

    private static String defaultMaterialId(com.itmecasey.barelytinkered.core.PartDef part, TinkerDataRegistry registry) {
        for (String name : DEFAULT_MATERIALS) {
            var mat = registry.getMaterial(MODID + ":" + name).orElse(null);
            if (mat != null && GearStatCalculator.supportsPart(mat, part)) {
                return mat.id();
            }
        }
        for (var mat : registry.allMaterials()) {
            if (GearStatCalculator.supportsPart(mat, part)) {
                return mat.id();
            }
        }
        return MODID + ":iron";
    }

    public static ModularPartItem partItem(String partId) {
        if (partId == null) {
            return null;
        }
        String full = partId.contains(":") ? partId : MODID + ":" + partId;
        return PART_SHAPE_ITEMS.get(full);
    }

    public static Collection<ModularPartItem> partShapeItems() {
        return List.copyOf(PART_SHAPE_ITEMS.values());
    }

    public static ModularPartItem partVariant(PartInstance part) {
        return LEGACY_PART_VARIANTS.get(part);
    }

    public static Collection<ModularPartItem> legacyPartVariants() {
        return List.copyOf(LEGACY_PART_VARIANTS.values());
    }

    public static Collection<Item> legacyGearShims() {
        return List.copyOf(LEGACY_GEAR_SHIMS.values());
    }

    public static Item canonicalGearFor(Item item) {
        return LEGACY_TO_CANONICAL_GEAR.get(item);
    }

    public static List<Item> legacyItems() {
        List<Item> out = new java.util.ArrayList<>(1 + LEGACY_PART_VARIANTS.size() + LEGACY_GEAR_SHIMS.size());
        Item fallback = ITEMS.get("modular_part");
        if (fallback != null) {
            out.add(fallback);
        }
        out.addAll(LEGACY_PART_VARIANTS.values());
        out.addAll(LEGACY_GEAR_SHIMS.values());
        return out;
    }

    /** NeoForge registry aliases: redirects saved modular_* gear IDs to their clean unprefixed IDs on load. */
    public static void registerItemAliases(BiConsumer<ResourceLocation, ResourceLocation> out) {
        for (GearType gt : GearType.values()) {
            out.accept(id(gt.legacyItemId()), id(gt.itemId()));
        }
    }

    /** Forge legacy gear shims: keeps old modular_* IDs loadable until TinkerEvents transmutes them cleanly. */
    public static void registerLegacyGearShims(BiConsumer<String, Item> out) {
        if (LEGACY_GEAR_SHIMS.isEmpty()) {
            for (GearType gt : GearType.values()) {
                String legacyId = gt.legacyItemId();
                Item shim = switch (gt) {
                    case BOW -> new ModularBowItem(itemProps(legacyId));
                    case CROSSBOW -> new ModularCrossbowItem(itemProps(legacyId));
                    case ARROW, BOLT -> new ModularAmmoItem(gt, itemProps(legacyId));
                    case HELMET, CHESTPLATE, LEGGINGS, BOOTS -> new ModularArmorItem(gt, ARMOR_MATERIAL_HOLDER, itemProps(legacyId));
                    default -> new ModularGearItem(gt, itemProps(legacyId));
                };
                LEGACY_GEAR_SHIMS.put(legacyId, shim);
                LEGACY_TO_CANONICAL_GEAR.put(shim, ITEMS.get(gt.itemId()));
            }
        }
        LEGACY_GEAR_SHIMS.forEach(out);
    }

    public static Item item(String name) {
        return ITEMS.get(name);
    }

    public static Block block(String name) {
        return BLOCKS.get(name);
    }

    public static void registerBlocks(BiConsumer<String, Block> out) { BLOCKS.forEach(out); }
    public static void registerItems(BiConsumer<String, Item> out) { ITEMS.forEach(out); }
    public static void registerArmorMaterials(BiConsumer<String, ArmorMaterial> out) { out.accept("modular", ARMOR_MATERIAL); }
    public static void registerDataComponents(BiConsumer<String, DataComponentType<?>> out) { TinkerDataComponents.register(out); }

    public static void registerBlockEntities(BiConsumer<String, BlockEntityType<?>> out) {
        out.accept("forging_anvil", FORGING_ANVIL_BE);
        out.accept("smeltry", SMELTRY_BE);
        out.accept("sewing_machine", SEWING_MACHINE_BE);
        out.accept("part_bench", PART_BENCH_BE);
        out.accept("assembly_table", ASSEMBLY_TABLE_BE);
    }

    public static void registerMenus(BiConsumer<String, MenuType<?>> out) {
        out.accept("forging_anvil", FORGING_ANVIL_MENU);
        out.accept("smeltry", SMELTRY_MENU);
        out.accept("sewing_machine", SEWING_MACHINE_MENU);
        out.accept("part_bench", PART_BENCH_MENU);
        out.accept("assembly_table", ASSEMBLY_TABLE_MENU);
    }

    public static void registerEntities(BiConsumer<String, EntityType<?>> out) {
        out.accept("modular_projectile", MODULAR_PROJECTILE);
    }

    public static CreativeModeTab creativeTab() {
        return CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.barelytinkered.main"))
                .icon(() -> new ItemStack(ASSEMBLY_TABLE))
                .displayItems((params, output) -> {
                    TinkerDataRegistry reg = TinkerDataRegistry.instance();
                    reg.ensureLoadedFromClasspath();
                    output.accept(FORGING_ANVIL);
                    output.accept(SMELTRY);
                    output.accept(SEWING_MACHINE);
                    output.accept(PART_BENCH);
                    output.accept(ASSEMBLY_TABLE);
                    for (String k : List.of("forging_hammer", "thread_spool", "beeswax_resin", "extraction_catalyst", "guide_book",
                            "bronze_ingot", "steel_ingot", "brass_ingot", "electrum_ingot", "damascus_steel_ingot", "nethersteel_ingot")) {
                        output.accept(ITEMS.get(k));
                    }
                    for (AugmentDef aug : reg.allAugments()) {
                        Item augItem = ITEMS.get("augment_" + aug.id().split(":")[1]);
                        if (augItem != null) output.accept(augItem);
                    }
                    // One representative stack per part shape (material is stored as a data component).
                    for (ModularPartItem partItem : PART_SHAPE_ITEMS.values()) {
                        output.accept(partItem.getDefaultInstance());
                    }
                    // One assembled sample of every gear type, so the item viewers list real gear instead of blank defaults.
                    for (ItemStack sample : com.itmecasey.barelytinkered.data.TinkerSamples.allGear()) {
                        output.accept(sample);
                    }
                })
                .build();
    }
}
