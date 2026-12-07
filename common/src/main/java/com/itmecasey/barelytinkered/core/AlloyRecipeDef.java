package com.itmecasey.barelytinkered.core;

import java.util.List;

/** Forging Anvil alloying recipe combining raw metals/catalysts without a smeltery. */
public record AlloyRecipeDef(
        String id,
        String resultItem,
        int resultCount,
        String resultMaterial,
        List<IngredientSpec> inputs,
        boolean requiresFlux,
        int hammerDamage
) {
    public record IngredientSpec(String item, String tag, int count) {
        public boolean matches(String itemId, java.util.Set<String> itemTags) {
            if (item != null && !item.isEmpty() && item.equals(itemId)) {
                return true;
            }
            return tag != null && !tag.isEmpty() && itemTags.contains(tag);
        }
    }
}
