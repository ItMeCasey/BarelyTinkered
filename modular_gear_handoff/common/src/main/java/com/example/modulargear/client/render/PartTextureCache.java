package com.example.modulargear.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;

public final class PartTextureCache {
    public record CacheKey(ResourceLocation partId, ResourceLocation materialId) {}

    private final Map<CacheKey, NativeImage> tintedImages = new ConcurrentHashMap<>();

    public NativeImage getOrGenerate(
            ResourceLocation partId,
            ResourceLocation materialId,
            NativeImage greyscaleSource,
            MaterialPalette palette
    ) {
        CacheKey key = new CacheKey(partId, materialId);
        return tintedImages.computeIfAbsent(key, k -> {
            int width = greyscaleSource.getWidth();
            int height = greyscaleSource.getHeight();
            int[] ramp = PaletteRampGenerator.getOrCreateRamp(palette);

            NativeImage output = new NativeImage(width, height, false);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int rgba = greyscaleSource.getPixelRGBA(x, y);
                    int alpha = (rgba >>> 24) & 0xFF;
                    if (alpha == 0) {
                        output.setPixelRGBA(x, y, 0);
                        continue;
                    }
                    int r = rgba & 0xFF;
                    int g = (rgba >>> 8) & 0xFF;
                    int b = (rgba >>> 16) & 0xFF;
                    int lum = Math.min(255, Math.max(0, (int) (0.299f * r + 0.587f * g + 0.114f * b)));
                    int mappedRgb = ramp[lum];

                    int outR = (mappedRgb >>> 16) & 0xFF;
                    int outG = (mappedRgb >>> 8) & 0xFF;
                    int outB = mappedRgb & 0xFF;
                    int outRgba = (alpha << 24) | (outB << 16) | (outG << 8) | outR;
                    output.setPixelRGBA(x, y, outRgba);
                }
            }
            return output;
        });
    }

    public void clear() {
        tintedImages.values().forEach(NativeImage::close);
        tintedImages.clear();
    }
}
