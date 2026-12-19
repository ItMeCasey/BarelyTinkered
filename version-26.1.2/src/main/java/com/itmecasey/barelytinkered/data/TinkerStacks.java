package com.itmecasey.barelytinkered.data;

import com.itmecasey.barelytinkered.BarelyTinkered;
import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.core.GearInstanceData;
import com.itmecasey.barelytinkered.core.GearInstanceData.ComputedGearStats;
import com.itmecasey.barelytinkered.core.GearInstanceData.PartInstance;
import com.itmecasey.barelytinkered.core.GearStatCalculator;
import com.itmecasey.barelytinkered.core.GearType;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import com.itmecasey.barelytinkered.data.TinkerDataComponents.GearComponentData;
import com.itmecasey.barelytinkered.data.TinkerDataComponents.PartEntry;
import com.itmecasey.barelytinkered.item.ModularPartItem;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Block;

/** Converts between Minecraft ItemStacks and pure-logic GearInstanceData / PartInstance records. */
public final class TinkerStacks {
    private static final Identifier REACH_MOD_ID = Identifier.fromNamespaceAndPath(BarelyTinkered.MODID, "telescopic_reach");
    private static final Identifier ENTITY_REACH_MOD_ID = Identifier.fromNamespaceAndPath(BarelyTinkered.MODID, "telescopic_entity_reach");
    private static final Identifier LEGACY_ARMOR_MOD_ID = Identifier.fromNamespaceAndPath(BarelyTinkered.MODID, "modular_armor");
    private static final Identifier LEGACY_TOUGH_MOD_ID = Identifier.fromNamespaceAndPath(BarelyTinkered.MODID, "modular_toughness");
    private static final Identifier LEGACY_KB_MOD_ID = Identifier.fromNamespaceAndPath(BarelyTinkered.MODID, "modular_kb");
    private static final Identifier LEGACY_SPEED_MOD_ID = Identifier.fromNamespaceAndPath(BarelyTinkered.MODID, "modular_speed");

    private static Identifier armorModId(String base, EquipmentSlot slot) {
        return Identifier.fromNamespaceAndPath(BarelyTinkered.MODID, base + "_" + slot.getName());
    }

    private TinkerStacks() {}

    public static ItemStack createPartStack(String partId, String materialId) {
        String normalizedPart = normalizeId(partId);
        String normalizedMat = normalizeMaterialId(materialId);
        PartInstance part = new PartInstance(normalizedPart, normalizedMat);
        ModularPartItem shape = ModContent.partItem(normalizedPart);
        if (shape != null) {
            ItemStack stack = new ItemStack(shape);
            stack.set(TinkerDataComponents.MATERIAL, normalizedMat);
            stack.set(DataComponents.CUSTOM_MODEL_DATA, partModelData(part));
            return stack;
        }
        ItemStack stack = new ItemStack(ModContent.item("modular_part"));
        stack.set(TinkerDataComponents.PART_DATA, new PartEntry(normalizedPart, normalizedMat));
        stack.set(DataComponents.CUSTOM_MODEL_DATA, partModelData(part));
        return stack;
    }

    public static String partModelId(PartInstance part) {
        TinkerDataRegistry reg = TinkerDataRegistry.instance();
        reg.ensureLoadedFromClasspath();
        var def = reg.getPart(part.partId()).orElse(null);
        if (def != null && !def.modelTemplate().isBlank()) {
            return shortId(def.modelTemplate());
        }
        return shortId(part.partId());
    }

    public static String normalizeMaterialId(String materialId) {
        if (materialId == null || materialId.isBlank()) {
            return BarelyTinkered.MODID + ":iron";
        }
        return materialId.contains(":") ? materialId : BarelyTinkered.MODID + ":" + materialId;
    }

    public static String normalizeId(String id) {
        if (id == null || id.isBlank()) {
            return "";
        }
        return id.contains(":") ? id : BarelyTinkered.MODID + ":" + id;
    }

    private static GearType resolveGearType(ItemStack stack, String rawGearType) {
        if (rawGearType != null && !rawGearType.isBlank()) {
            return GearType.fromItemId(rawGearType);
        }
        return GearType.fromItemId(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
    }

    private static boolean needsGearHydration(ItemStack stack, GearComponentData data) {
        if (data.parts().isEmpty()) {
            return false;
        }
        TinkerDataRegistry reg = TinkerDataRegistry.instance();
        String rawType = data.gearType();
        if (rawType == null || rawType.isBlank() || rawType.startsWith("modular_")) {
            return true;
        }
        var customDef = reg.getGearType(rawType).orElse(null);
        if (rawType.contains(":") && customDef == null) {
            return true;
        }
        for (PartEntry p : data.parts()) {
            if (!p.partId().contains(":") || !p.materialId().contains(":")) {
                return true;
            }
        }
        for (String k : data.augments().keySet()) {
            if (!k.contains(":")) {
                return true;
            }
        }
        if (stack.get(DataComponents.CUSTOM_MODEL_DATA) == null) {
            return true;
        }
        GearType type = customDef != null ? customDef.baseType() : resolveGearType(stack, rawType);
        if (type.isHarvestTool() && stack.get(DataComponents.TOOL) == null) {
            return true;
        }
        if (type.isArmor() && !data.broken() && stack.get(DataComponents.DYED_COLOR) == null) {
            return true;
        }
        return false;
    }

    private static CustomModelData partModelData(PartInstance part) {
        return new CustomModelData(List.of(), List.of(), List.of(partModelId(part)), List.of(tintColor(part.materialId())));
    }

    public static CustomModelData partModelData(PartInstance part, int highlightRgb) {
        return new CustomModelData(List.of(), List.of(), List.of(partModelId(part)), List.of(brightenTint(highlightRgb)));
    }

    /** Upgrades a saved generic part in a player's inventory while keeping its stack components. */
    public static ItemStack upgradeLegacyPart(ItemStack stack) {
        return upgradeLegacyStack(stack);
    }

    /**
     * Migrates pre-Option-A stacks in place: legacy parts ({@code modular_part}, {@code parts/*}),
     * Forge legacy gear shims ({@code modular_*}), unnormalized {@code gear_data.gear_type} or
     * shorthand {@code material} components (keeping {@code custom_model_data} tint in sync), and
     * pre-2026.12.7 shared armor modifier IDs.
     */
    public static ItemStack upgradeLegacyStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return stack;
        }
        // 1. Legacy part items (modular_part or parts/<material>/<part>) -> canonical part-shape item + material component
        if (stack.is(ModContent.item("modular_part"))
                || (stack.getItem() instanceof ModularPartItem mp && mp.legacyVariant() != null)) {
            PartInstance part = readPart(stack).orElse(null);
            if (part == null) {
                return stack;
            }
            ModularPartItem shape = ModContent.partItem(part.partId());
            if (shape == null) {
                return stack;
            }
            String mat = normalizeMaterialId(part.materialId());
            ItemStack upgraded = stack.transmuteCopy(shape);
            upgraded.remove(TinkerDataComponents.PART_DATA);
            upgraded.set(TinkerDataComponents.MATERIAL, mat);
            upgraded.set(DataComponents.CUSTOM_MODEL_DATA, partModelData(new PartInstance(part.partId(), mat)));
            return upgraded;
        }
        // 2. Canonical part-shape item: normalize shorthand material id and sync tint color
        if (stack.getItem() instanceof ModularPartItem mp && mp.partId() != null) {
            String rawMat = stack.get(TinkerDataComponents.MATERIAL);
            String mat;
            boolean changed = false;
            if (rawMat == null || rawMat.isBlank()) {
                PartEntry legacy = stack.get(TinkerDataComponents.PART_DATA);
                mat = legacy != null ? normalizeMaterialId(legacy.materialId()) : mp.defaultMaterialId();
                stack.set(TinkerDataComponents.MATERIAL, mat);
                if (legacy != null) {
                    stack.remove(TinkerDataComponents.PART_DATA);
                }
                changed = true;
            } else {
                mat = normalizeMaterialId(rawMat);
                if (!mat.equals(rawMat)) {
                    stack.set(TinkerDataComponents.MATERIAL, mat);
                    changed = true;
                }
            }
            int wantTint = tintColor(mat);
            CustomModelData cmd = stack.get(DataComponents.CUSTOM_MODEL_DATA);
            if (changed || cmd == null || cmd.colors().isEmpty() || cmd.colors().get(0) != wantTint) {
                stack.set(DataComponents.CUSTOM_MODEL_DATA, partModelData(new PartInstance(mp.partId(), mat)));
            }
            return stack;
        }
        // 3. Forge legacy modular_* gear shim -> canonical unprefixed gear item (preserving all components)
        Item canonical = ModContent.canonicalGearFor(stack.getItem());
        ItemStack target = stack;
        if (canonical != null) {
            target = stack.transmuteCopy(canonical);
        }
        // 4. Normalize gear_data (legacy "modular_*" or shorthand /give IDs) and auto-hydrate derived components
        GearComponentData data = target.get(TinkerDataComponents.GEAR_DATA);
        if (data != null && needsGearHydration(target, data)) {
            GearInstanceData gear = readGear(target).orElse(null);
            if (gear != null) {
                writeGear(target, gear);
            }
        } else {
            upgradeLegacyArmorAttributes(target);
        }
        return target;
    }

    /** Rewrites saved modular armor stacks that still carry pre-fix shared attribute modifier IDs so worn pieces stack. */
    public static boolean upgradeLegacyArmorAttributes(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ItemAttributeModifiers mods = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (mods == null || mods.modifiers().isEmpty()) {
            return false;
        }
        boolean legacy = false;
        for (ItemAttributeModifiers.Entry entry : mods.modifiers()) {
            var id = entry.modifier().id();
            if (id.equals(LEGACY_ARMOR_MOD_ID) || id.equals(LEGACY_TOUGH_MOD_ID)
                    || id.equals(LEGACY_KB_MOD_ID) || id.equals(LEGACY_SPEED_MOD_ID)) {
                legacy = true;
                break;
            }
        }
        if (!legacy) {
            return false;
        }
        GearInstanceData gear = readGear(stack).orElse(null);
        if (gear == null || !gear.gearType().isArmor()) {
            return false;
        }
        applyAttributesAndToolComponent(stack, gear);
        return true;
    }

    /**
     * Color the item models multiply the greyscale layers by: the material's highlight color scaled up until its brightest channel is full,
     * which keeps the hue but makes the result as bright as the material allows (a dark palette would otherwise give near-black tools).
     */
    public static int tintColor(String materialId) {
        TinkerDataRegistry reg = TinkerDataRegistry.instance();
        reg.ensureLoadedFromClasspath();
        return brightenTint(reg.getMaterial(materialId).map(m -> m.palette().highlightRgb()).orElse(0xFFFFFF));
    }

    private static int brightenTint(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int max = Math.max(1, Math.max(r, Math.max(g, b)));
        float scale = 255.0F / max;
        return (Math.min(255, Math.round(r * scale)) << 16) | (Math.min(255, Math.round(g * scale)) << 8) | Math.min(255, Math.round(b * scale));
    }

    private static String shortId(String id) {
        int idx = id.indexOf(':');
        return idx >= 0 ? id.substring(idx + 1) : id;
    }

    /** The worn model shared by every modular armor piece; its plating and mail layers are dyed with the core's material color. */
    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.item.equipment.EquipmentAsset> WORN_ARMOR =
            net.minecraft.resources.ResourceKey.create(net.minecraft.world.item.equipment.EquipmentAssets.ROOT_ID, ModContent.id("modular"));

    /** The dye color for worn armor: the material of the armor core part, white when the piece has no core. */
    private static int armorDyeColor(GearInstanceData gear) {
        TinkerDataRegistry reg = TinkerDataRegistry.instance();
        for (PartInstance p : gear.parts()) {
            var def = reg.getPart(p.partId()).orElse(null);
            if (def != null && def.category().equals("armor_core")) {
                return tintColor(p.materialId());
            }
        }
        return 0xFFFFFF;
    }

    /** Roles a part can play when it is drawn on a finished piece of gear. The index is the position in the stack's custom_model_data. */
    private static final int ROLE_HANDLE = 0;
    private static final int ROLE_BINDING = 1;
    private static final int ROLE_GUARD = 2;
    private static final int ROLE_HEAD = 3;
    private static final int ROLE_STRING = 4;
    private static final int ROLE_FLETCHING = 5;
    /** A Trinity Tool draws its axe blade and shovel head in two roles of their own, so each keeps its own material color. */
    private static final int ROLE_HEAD_AXE = 6;
    private static final int ROLE_HEAD_SHOVEL = 7;
    private static final int ROLES = 8;

    private static int trinityRole(String partId) {
        return switch (shortId(partId)) {
            case "axe_blade" -> ROLE_HEAD_AXE;
            case "shovel_head" -> ROLE_HEAD_SHOVEL;
            case "pickaxe_head" -> ROLE_HEAD;
            default -> -1;
        };
    }

    /** Which role a part draws as on this gear, by the part's category, or -1 when it has no layer of its own. */
    private static int roleOf(GearType gear, String category) {
        return switch (category) {
            case "handle", "shaft", "crossbow_stock" -> ROLE_HANDLE;
            case "binding" -> ROLE_BINDING;
            case "guard" -> ROLE_GUARD;
            case "head", "blade_or_head", "projectile_tip", "crossbow_prod", "bow_limb", "armor_core" -> ROLE_HEAD;
            case "bowstring" -> ROLE_STRING;
            case "armor_lining" -> gear.isAmmo() ? ROLE_FLETCHING : -1;
            default -> -1;
        };
    }

    /**
     * What the item definition reads to stack the shared part sprites: one string and one tint color per role. The string is the part's id,
     * which picks that part's sprite; the color is that part's material. The same part therefore looks the same on every tool that uses it.
     */
    private static CustomModelData gearModelData(GearInstanceData gear) {
        TinkerDataRegistry reg = TinkerDataRegistry.instance();
        String[] ids = new String[ROLES];
        int[] colors = new int[ROLES];
        java.util.Arrays.fill(ids, "");
        java.util.Arrays.fill(colors, 0xFFFFFF);
        for (PartInstance p : gear.parts()) {
            var def = reg.getPart(p.partId()).orElse(null);
            if (def == null) {
                continue;
            }
            int role = gear.gearType() == GearType.TRINITY_TOOL ? trinityRole(p.partId()) : -1;
            if (role < 0) {
                role = roleOf(gear.gearType(), def.category());
            }
            if (role >= 0 && ids[role].isEmpty()) {
                ids[role] = partModelId(p);
                colors[role] = tintColor(p.materialId());
            }
        }
        List<Integer> colorList = new ArrayList<>(ROLES);
        for (int c : colors) {
            colorList.add(c);
        }
        return new CustomModelData(List.of(), List.of(), List.of(ids), colorList);
    }

    public static Optional<PartInstance> readPart(ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        if (stack.getItem() instanceof ModularPartItem item) {
            if (item.legacyVariant() != null) {
                return Optional.of(item.legacyVariant());
            }
            if (item.partId() != null) {
                String mat = stack.get(TinkerDataComponents.MATERIAL);
                if (mat != null && !mat.isBlank()) {
                    return Optional.of(new PartInstance(item.partId(), normalizeMaterialId(mat)));
                }
                PartEntry legacy = stack.get(TinkerDataComponents.PART_DATA);
                if (legacy != null) {
                    return Optional.of(new PartInstance(item.partId(), normalizeMaterialId(legacy.materialId())));
                }
                return Optional.of(new PartInstance(item.partId(), item.defaultMaterialId()));
            }
        }
        PartEntry entry = stack.get(TinkerDataComponents.PART_DATA);
        if (entry == null) {
            return Optional.empty();
        }
        return Optional.of(new PartInstance(entry.partId(), normalizeMaterialId(entry.materialId())));
    }

    public static ItemStack createGearStack(GearInstanceData gear, int count) {
        Item item = ModContent.item(gear.gearType().itemId());
        if (item == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item, Math.max(1, count));
        writeGear(stack, gear);
        return stack;
    }

    public static Optional<GearInstanceData> readGear(ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        GearComponentData data = stack.get(TinkerDataComponents.GEAR_DATA);
        if (data == null || data.parts().isEmpty()) {
            return Optional.empty();
        }
        TinkerDataRegistry registry = TinkerDataRegistry.instance();
        registry.ensureLoadedFromClasspath();
        com.itmecasey.barelytinkered.core.GearTypeDef custom = registry.getGearType(data.gearType()).orElse(null);
        GearType type = custom != null ? custom.baseType() : resolveGearType(stack, data.gearType());
        String customGearId = custom != null ? custom.id() : "";
        List<PartInstance> parts = data.parts().stream()
                .map(p -> new PartInstance(normalizeId(p.partId()), normalizeMaterialId(p.materialId())))
                .toList();
        Map<String, Integer> augments = data.augments();
        boolean needsAugNorm = false;
        for (String key : augments.keySet()) {
            if (!key.contains(":")) {
                needsAugNorm = true;
                break;
            }
        }
        if (needsAugNorm) {
            Map<String, Integer> norm = new LinkedHashMap<>();
            augments.forEach((k, v) -> norm.put(normalizeId(k), v));
            augments = norm;
        }
        ComputedGearStats stats = GearStatCalculator.compute(type, custom, parts, augments, registry);
        int dmg = stack.getOrDefault(DataComponents.DAMAGE, 0);
        boolean broken = data.broken() || (!type.isAmmo() && dmg >= stats.maxDurability());
        return Optional.of(new GearInstanceData(type, parts, augments, data.bonusSlots(), dmg, broken, stats, customGearId));
    }

    public static void writeGear(ItemStack stack, GearInstanceData gear) {
        List<PartEntry> entries = gear.parts().stream()
                .map(p -> new PartEntry(p.partId(), p.materialId()))
                .toList();
        stack.set(TinkerDataComponents.GEAR_DATA, new GearComponentData(
                gear.effectiveGearId(), entries, gear.augments(), gear.bonusSlots(), gear.broken()
        ));

        GearType type = gear.gearType();
        ComputedGearStats s = gear.stats();
        stack.set(DataComponents.CUSTOM_MODEL_DATA, gearModelData(gear));
        if (!type.isAmmo()) {
            stack.set(DataComponents.MAX_DAMAGE, Math.max(1, s.maxDurability()));
            stack.set(DataComponents.DAMAGE, Math.min(gear.damage(), Math.max(1, s.maxDurability())));
            // An unbreakable piece (Eternal Core at level 5) also tells vanilla not to damage it.
            if (gear.unbreakable(TinkerDataRegistry.instance())) {
                stack.set(DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE);
            } else {
                stack.remove(DataComponents.UNBREAKABLE);
            }
            stack.set(DataComponents.ENCHANTABLE, new Enchantable(15));
        }

        applyAttributesAndToolComponent(stack, gear);
    }

    private static void applyAttributesAndToolComponent(ItemStack stack, GearInstanceData gear) {
        GearType type = gear.gearType();
        ComputedGearStats s = gear.stats();
        ItemAttributeModifiers.Builder attrs = ItemAttributeModifiers.builder();

        if (!gear.broken() && !type.isAmmo()) {
            if (type.isArmor()) {
                EquipmentSlot slot = armorSlotFor(type);
                EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(slot);
                stack.set(DataComponents.DYED_COLOR, new DyedItemColor(armorDyeColor(gear)));
                stack.set(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.DYED_COLOR, true));
                if (s.armor() > 0) {
                    attrs.add(Attributes.ARMOR, new AttributeModifier(armorModId("modular_armor", slot), s.armor(), AttributeModifier.Operation.ADD_VALUE), group);
                }
                if (s.toughness() > 0) {
                    attrs.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(armorModId("modular_toughness", slot), s.toughness(), AttributeModifier.Operation.ADD_VALUE), group);
                }
                if (s.knockbackResistance() > 0) {
                    attrs.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(armorModId("modular_kb", slot), s.knockbackResistance(), AttributeModifier.Operation.ADD_VALUE), group);
                }
                if (s.movementSpeed() != 0) {
                    attrs.add(Attributes.MOVEMENT_SPEED, new AttributeModifier(armorModId("modular_speed", slot), s.movementSpeed(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE), group);
                }
            } else {
                double dmg = Math.max(1.0, s.attackDamage());
                attrs.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, dmg - 1.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
                attrs.add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, s.attackSpeed(), AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);

                int reachLevel = gear.augments().getOrDefault("barelytinkered:telescopic_shaft", 0);
                if (reachLevel > 0) {
                    attrs.add(Attributes.BLOCK_INTERACTION_RANGE, new AttributeModifier(REACH_MOD_ID, reachLevel, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
                    attrs.add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(ENTITY_REACH_MOD_ID, reachLevel * 0.75, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
                }
            }
        }
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, attrs.build());

        if (type.isHarvestTool()) {
            stack.set(DataComponents.TOOL, buildToolComponent(type, s, gear.broken()));
        }
    }

    private static Tool buildToolComponent(GearType type, ComputedGearStats s, boolean broken) {
        if (broken) {
            return new Tool(List.of(), 1.0F, 1, false);
        }
        List<TagKey<Block>> mineables = switch (type) {
            case AXE -> List.of(BlockTags.MINEABLE_WITH_AXE);
            case SHOVEL -> List.of(BlockTags.MINEABLE_WITH_SHOVEL);
            case TRINITY_TOOL -> List.of(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.MINEABLE_WITH_AXE, BlockTags.MINEABLE_WITH_SHOVEL);
            default -> List.of(BlockTags.MINEABLE_WITH_PICKAXE);
        };
        TagKey<Block> incorrect = switch (s.miningLevel()) {
            case 0 -> BlockTags.INCORRECT_FOR_WOODEN_TOOL;
            case 1 -> BlockTags.INCORRECT_FOR_STONE_TOOL;
            case 2 -> BlockTags.INCORRECT_FOR_IRON_TOOL;
            case 3 -> BlockTags.INCORRECT_FOR_DIAMOND_TOOL;
            default -> BlockTags.INCORRECT_FOR_NETHERITE_TOOL;
        };
        var blocks = BuiltInRegistries.BLOCK;
        List<Tool.Rule> rules = new ArrayList<>();
        rules.add(Tool.Rule.deniesDrops(blocks.getOrThrow(incorrect)));
        for (TagKey<Block> mineable : mineables) {
            rules.add(Tool.Rule.minesAndDrops(blocks.getOrThrow(mineable), (float) s.miningSpeed()));
        }
        return new Tool(rules, 1.0F, 1, true);
    }

    public static EquipmentSlot armorSlotFor(GearType type) {
        return switch (type) {
            case HELMET -> EquipmentSlot.HEAD;
            case CHESTPLATE -> EquipmentSlot.CHEST;
            case LEGGINGS -> EquipmentSlot.LEGS;
            default -> EquipmentSlot.FEET;
        };
    }

    public static Equippable armorEquipment(GearType type) {
        return Equippable.builder(armorSlotFor(type)).setAsset(WORN_ARMOR).build();
    }

    public static Component formatPartName(String partId, String materialId) {
        String p = prettyId(partId);
        String m = prettyId(materialId);
        return Component.literal(m + " " + p);
    }

    public static String prettyId(String id) {
        String raw = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        if (raw.startsWith("modular_")) {
            raw = raw.substring("modular_".length());   // gear is named "Steel Pickaxe", not "Steel Modular Pickaxe"
        }
        String[] parts = raw.split("_");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(parts[i].charAt(0))).append(parts[i].substring(1));
        }
        return sb.toString();
    }
}
