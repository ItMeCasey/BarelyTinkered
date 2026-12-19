package com.itmecasey.barelytinkered.client;

import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.core.GearType;
import com.itmecasey.barelytinkered.data.GearLayers;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import java.util.function.BiConsumer;
import net.minecraft.client.color.item.ItemColor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The tint of every layer of a modular item. 26.x does this in item definitions; on 1.21.1 an item color handler reads the stack: a part
 * item is tinted by its material, a piece of gear layer by layer by the material of the part that fills that layer's role, an ingot by its metal.
 */
public final class TinkerColors {
    private static final int ROLE_HEAD = 3;
    private static final String[] INGOTS = { "brass_ingot", "bronze_ingot", "damascus_steel_ingot", "electrum_ingot", "nethersteel_ingot", "steel_ingot" };
    // the metal colors the 26.2 build tints the vanilla ingot with (the material's primary color scaled to full brightness)
    private static final int[] INGOT_COLORS = { 0xFFC64E, 0xFFA060, 0x9BB0CB, 0xFFF04D, 0xFF7288, 0xA7B3C6 };

    private TinkerColors() {}

    private static int opaque(int rgb) {
        return 0xFF000000 | rgb;
    }

    /** Registers every handler through the loader's registration call (an item color and the items it applies to). */
    public static void register(BiConsumer<ItemColor, Item> out) {
        ItemColor partColor = (stack, tint) -> tint == 0
                ? opaque(TinkerStacks.readPart(stack).map(p -> TinkerStacks.tintColor(p.materialId())).orElse(0xFFFFFF))
                : 0xFFFFFFFF;
        out.accept(partColor, ModContent.item("modular_part"));
        ModContent.partShapeItems().forEach(item -> out.accept(partColor, item));
        ModContent.legacyPartVariants().forEach(item -> out.accept(partColor, item));
        for (GearType type : GearType.values()) {
            Item item = ModContent.item(type.itemId());
            if (item == null) {
                continue;
            }
            if (type.isArmor()) {
                out.accept((stack, tint) -> tint == 0 ? opaque(TinkerStacks.roleColors(stack)[ROLE_HEAD]) : 0xFFFFFFFF, item);
            } else {
                String id = type.itemId();
                out.accept((stack, tint) -> {
                    var cmd = stack.get(DataComponents.CUSTOM_MODEL_DATA);
                    int role = GearLayers.layerRole(id, cmd == null ? 0 : cmd.value(), tint);
                    return role < 0 ? 0xFFFFFFFF : opaque(TinkerStacks.roleColors(stack)[role]);
                }, item);
            }
        }
        for (Item shim : ModContent.legacyGearShims()) {
            Item canonical = ModContent.canonicalGearFor(shim);
            GearType type = canonical instanceof com.itmecasey.barelytinkered.item.ModularArmorItem a ? a.gearType()
                    : canonical instanceof com.itmecasey.barelytinkered.item.ModularGearItem g ? g.gearType()
                    : canonical instanceof com.itmecasey.barelytinkered.item.ModularAmmoItem am ? am.gearType()
                    : canonical instanceof com.itmecasey.barelytinkered.item.ModularBowItem ? GearType.BOW
                    : canonical instanceof com.itmecasey.barelytinkered.item.ModularCrossbowItem ? GearType.CROSSBOW : null;
            if (type == null) {
                continue;
            }
            if (type.isArmor()) {
                out.accept((stack, tint) -> tint == 0 ? opaque(TinkerStacks.roleColors(stack)[ROLE_HEAD]) : 0xFFFFFFFF, shim);
            } else {
                String id = type.itemId();
                out.accept((stack, tint) -> {
                    var cmd = stack.get(DataComponents.CUSTOM_MODEL_DATA);
                    int role = GearLayers.layerRole(id, cmd == null ? 0 : cmd.value(), tint);
                    return role < 0 ? 0xFFFFFFFF : opaque(TinkerStacks.roleColors(stack)[role]);
                }, shim);
            }
        }
        for (int i = 0; i < INGOTS.length; i++) {
            int color = opaque(INGOT_COLORS[i]);
            out.accept((stack, tint) -> tint == 0 ? color : 0xFFFFFFFF, ModContent.item(INGOTS[i]));
        }
    }
}
