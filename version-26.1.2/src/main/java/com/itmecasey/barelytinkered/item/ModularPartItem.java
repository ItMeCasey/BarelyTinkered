package com.itmecasey.barelytinkered.item;

import com.itmecasey.barelytinkered.core.GearInstanceData.PartInstance;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Represents a modular component (tool head, handle, armor plate, bow limb, etc.).
 * Canonical part-shape items carry {@code partId} + {@code defaultMaterialId} with material in a data component.
 * Legacy {@code parts/<material>/<part>} shims carry {@code legacyVariant} and auto-migrate on tick/container open.
 */
public class ModularPartItem extends Item {
    private final String partId;
    private final String defaultMaterialId;
    private final PartInstance legacyVariant;

    public ModularPartItem(Properties properties, PartInstance legacyVariant) {
        super(properties.stacksTo(1));
        this.partId = null;
        this.defaultMaterialId = null;
        this.legacyVariant = legacyVariant;
    }

    public ModularPartItem(Properties properties, String partId, String defaultMaterialId) {
        super(properties.stacksTo(1));
        this.partId = partId;
        this.defaultMaterialId = defaultMaterialId;
        this.legacyVariant = null;
    }

    public String partId() {
        return partId;
    }

    public String defaultMaterialId() {
        return defaultMaterialId;
    }

    public PartInstance legacyVariant() {
        return legacyVariant;
    }

    public boolean isLegacy() {
        return partId == null;
    }

    @Override
    public ItemStack getDefaultInstance() {
        if (partId != null && defaultMaterialId != null) {
            return TinkerStacks.createPartStack(partId, defaultMaterialId);
        }
        return super.getDefaultInstance();
    }

    @Override
    public Component getName(ItemStack stack) {
        return TinkerStacks.readPart(stack)
                .map(p -> TinkerStacks.formatPartName(p.partId(), p.materialId()))
                .orElseGet(() -> super.getName(stack));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        TinkerStacks.readPart(stack).ifPresent(p -> {
            out.accept(Component.literal("Part: " + TinkerStacks.prettyId(p.partId())).withStyle(ChatFormatting.GRAY));
            for (String line : TinkerTooltips.partBonus(com.itmecasey.barelytinkered.core.TinkerDataRegistry.instance(), p).split(", ")) {
                if (!line.isEmpty()) {
                    out.accept(Component.literal(line).withStyle(ChatFormatting.AQUA));
                }
            }
        });
    }
}
