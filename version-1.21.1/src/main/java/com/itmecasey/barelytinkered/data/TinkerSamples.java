package com.itmecasey.barelytinkered.data;

import com.itmecasey.barelytinkered.core.GearInstanceData.PartInstance;
import com.itmecasey.barelytinkered.core.GearType;
import com.itmecasey.barelytinkered.core.StationServices;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ItemStack;

/**
 * One finished sample of every gear type and one sample part. They fill the creative tab and are the default stack of each item, so
 * the item viewers draw a real picture instead of an empty item with no parts.
 */
public final class TinkerSamples {
    private static final Map<GearType, String[]> GEAR = new EnumMap<>(GearType.class);

    static {
        GEAR.put(GearType.PICKAXE, new String[] {"pickaxe_head:steel", "tool_handle:wood", "binding_collar:leather"});
        GEAR.put(GearType.AXE, new String[] {"axe_blade:iron", "tool_handle:wood"});
        GEAR.put(GearType.SHOVEL, new String[] {"shovel_head:copper", "tool_handle:wood"});
        GEAR.put(GearType.TRINITY_TOOL, new String[] {"pickaxe_head:iron", "axe_blade:copper", "shovel_head:gold", "tool_handle:wood"});
        GEAR.put(GearType.HAMMER, new String[] {"heavy_plate:steel", "tool_handle:wood"});
        GEAR.put(GearType.CLEAVER, new String[] {"cleaver_blade:iron", "tool_handle:wood"});
        GEAR.put(GearType.SPEAR, new String[] {"spear_tip:flint", "long_shaft:wood"});
        GEAR.put(GearType.JAVELIN, new String[] {"javelin_head:iron", "tool_handle:wood"});
        GEAR.put(GearType.WARHAMMER, new String[] {"warhammer_head:steel", "tool_handle:wood"});
        GEAR.put(GearType.THROWING_KNIFE, new String[] {"throwing_knife_head:iron", "tool_handle:wood"});
        GEAR.put(GearType.SWORD, new String[] {"sword_blade:damascus_steel", "sword_crossguard:bronze", "tool_handle:steel"});
        GEAR.put(GearType.SCIMITAR, new String[] {"scimitar_blade:bronze", "sword_crossguard:brass", "tool_handle:wood"});
        GEAR.put(GearType.BOW, new String[] {"bow_limb:wood", "bow_limb:wood", "bowstring:string", "tool_handle:wood"});
        GEAR.put(GearType.CROSSBOW, new String[] {"crossbow_stock:wood", "crossbow_prod:iron", "bowstring:string"});
        GEAR.put(GearType.ARROW, new String[] {"arrow_tip:flint", "arrow_shaft:wood", "armor_lining:wool"});
        GEAR.put(GearType.BOLT, new String[] {"bolt_tip:iron", "bolt_shaft:wood", "armor_lining:wool"});
        GEAR.put(GearType.HELMET, new String[] {"helmet_core:iron", "armor_plate:iron", "armor_lining:leather"});
        GEAR.put(GearType.CHESTPLATE, new String[] {"chest_core:nethersteel", "armor_plate:steel", "armor_lining:phantom_membrane"});
        GEAR.put(GearType.LEGGINGS, new String[] {"leggings_core:iron", "armor_plate:iron", "armor_lining:leather"});
        GEAR.put(GearType.BOOTS, new String[] {"boots_core:iron", "armor_plate:iron", "armor_lining:leather"});
    }

    private TinkerSamples() {}

    /** A finished sample of this gear type, or an empty stack if its parts are not available (for example a datapack removed one). */
    public static ItemStack gear(GearType type) {
        String[] entries = GEAR.get(type);
        if (entries == null) {
            return ItemStack.EMPTY;
        }
        TinkerDataRegistry registry = TinkerDataRegistry.instance();
        registry.ensureLoadedFromClasspath();
        List<PartInstance> parts = new ArrayList<>();
        for (String entry : entries) {
            String[] pm = entry.split(":");
            parts.add(new PartInstance("barelytinkered:" + pm[0], "barelytinkered:" + pm[1]));
        }
        return StationServices.tryAssemble(parts, registry)
                .map(r -> TinkerStacks.createGearStack(r.gear(), 1))
                .orElse(ItemStack.EMPTY);
    }

    public static List<ItemStack> allGear() {
        List<ItemStack> out = new ArrayList<>();
        for (GearType type : GearType.values()) {
            ItemStack stack = gear(type);
            if (!stack.isEmpty()) {
                out.add(stack);
            }
        }
        return out;
    }

    /** The part shown for the part item's own entry in a viewer: an iron pickaxe head. */
    public static ItemStack part() {
        return TinkerStacks.createPartStack("barelytinkered:pickaxe_head", "barelytinkered:iron");
    }
}
