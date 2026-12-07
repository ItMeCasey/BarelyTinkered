package com.itmecasey.barelytinkered.client.render;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Orders modular part layers and caps visible augment overlay badges. */
public final class GearLayerResolver {
    public record PartLayer(String partId, String materialId, int renderLayer) {}

    public record ResolvedVisualLayers(List<PartLayer> partLayers, List<String> augmentOverlays) {}

    private GearLayerResolver() {}

    public static ResolvedVisualLayers resolve(
            List<PartLayer> rawParts,
            List<String> installedAugments,
            int maxOverlayBadges
    ) {
        List<PartLayer> sorted = new ArrayList<>(rawParts);
        sorted.sort(Comparator.comparingInt(PartLayer::renderLayer)
                .thenComparing(PartLayer::partId));

        int limit = Math.max(0, Math.min(maxOverlayBadges, installedAugments.size()));
        List<String> overlays = List.copyOf(installedAugments.subList(0, limit));
        return new ResolvedVisualLayers(List.copyOf(sorted), overlays);
    }
}
