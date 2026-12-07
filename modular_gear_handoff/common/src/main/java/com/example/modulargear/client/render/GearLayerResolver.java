package com.example.modulargear.client.render;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

public final class GearLayerResolver {
    public record PartLayer(ResourceLocation partId, ResourceLocation materialId, int renderLayer) {}

    public record ResolvedVisualLayers(List<PartLayer> partLayers, List<ResourceLocation> augmentOverlays) {}

    private GearLayerResolver() {}

    public static ResolvedVisualLayers resolve(
            List<PartLayer> rawParts,
            List<ResourceLocation> installedAugments,
            int maxOverlayBadges
    ) {
        List<PartLayer> sorted = new ArrayList<>(rawParts);
        sorted.sort(Comparator.comparingInt(PartLayer::renderLayer)
                .thenComparing(p -> p.partId().toString()));

        int limit = Math.max(0, Math.min(maxOverlayBadges, installedAugments.size()));
        List<ResourceLocation> overlays = List.copyOf(installedAugments.subList(0, limit));
        return new ResolvedVisualLayers(List.copyOf(sorted), overlays);
    }
}
