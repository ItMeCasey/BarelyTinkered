package com.itmecasey.barelytinkered.data;

import com.itmecasey.barelytinkered.core.MaterialDef;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Bridges Minecraft ItemStack IDs and TagKeys to pure-logic TinkerDataRegistry lookups. */
public final class TinkerItemTags {
    private TinkerItemTags() {}

    public static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    public static Set<String> itemTags(ItemStack stack) {
        Set<String> tags = new HashSet<>();
        BuiltInRegistries.ITEM.wrapAsHolder(stack.getItem()).tags().forEach(tagKey -> tags.add(tagKey.location().toString()));
        return tags;
    }

    public static Optional<MaterialDef> findMaterial(ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        TinkerDataRegistry registry = TinkerDataRegistry.instance();
        registry.ensureLoadedFromClasspath();
        return registry.findMaterialForItem(itemId(stack), itemTags(stack));
    }
}
