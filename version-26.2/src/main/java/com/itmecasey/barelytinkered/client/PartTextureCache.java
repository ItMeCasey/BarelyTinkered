package com.itmecasey.barelytinkered.client;

import com.itmecasey.barelytinkered.BarelyTinkered;
import com.itmecasey.barelytinkered.client.render.MaterialPalette;
import com.itmecasey.barelytinkered.client.render.PaletteRampGenerator;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Generates and caches material-tinted DynamicTextures for part and armor overlays. */
public final class PartTextureCache {
    public record CacheKey(String partId, String materialId) {}

    private static final Map<CacheKey, Identifier> DYNAMIC_TEX_IDS = new ConcurrentHashMap<>();
    private static final Map<String, NativeImage> GREYSCALE_SOURCES = new ConcurrentHashMap<>();

    private PartTextureCache() {}

    public static Identifier getOrCreateTintedTexture(String partId, String materialId, MaterialPalette palette) {
        CacheKey key = new CacheKey(partId, materialId);
        return DYNAMIC_TEX_IDS.computeIfAbsent(key, k -> buildAndRegister(partId, materialId, palette));
    }

    private static Identifier buildAndRegister(String partId, String materialId, MaterialPalette palette) {
        String shortPart = stripNamespace(partId);
        String shortMat = stripNamespace(materialId);
        NativeImage src = loadGreyscaleSource(shortPart);
        if (src == null) {
            return Identifier.fromNamespaceAndPath(BarelyTinkered.MODID, "textures/item/part/" + shortPart + ".png");
        }
        int width = src.getWidth();
        int height = src.getHeight();
        int[] ramp = PaletteRampGenerator.getOrCreateRamp(palette);

        NativeImage output = new NativeImage(width, height, false);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = src.getPixel(x, y);
                int tinted = PaletteRampGenerator.tintArgb(argb, ramp);
                output.setPixel(x, y, tinted);
            }
        }
        Identifier texId = Identifier.fromNamespaceAndPath(BarelyTinkered.MODID, "dynamic_part/" + shortPart + "_" + shortMat);
        Minecraft.getInstance().getTextureManager().register(texId, new DynamicTexture(() -> texId.toString(), output));
        return texId;
    }

    private static NativeImage loadGreyscaleSource(String shortPart) {
        return GREYSCALE_SOURCES.computeIfAbsent(shortPart, name -> {
            Identifier loc = Identifier.fromNamespaceAndPath(BarelyTinkered.MODID, "textures/item/part/" + name + ".png");
            try {
                var res = Minecraft.getInstance().getResourceManager().getResource(loc);
                if (res.isEmpty()) return null;
                try (InputStream in = res.get().open()) {
                    return NativeImage.read(in);
                }
            } catch (Exception e) {
                BarelyTinkered.LOGGER.warn("Could not read greyscale part texture {}", loc, e);
                return null;
            }
        });
    }

    private static String stripNamespace(String id) {
        int idx = id.indexOf(':');
        return idx >= 0 ? id.substring(idx + 1) : id;
    }

    public static void clear() {
        DYNAMIC_TEX_IDS.clear();
        GREYSCALE_SOURCES.values().forEach(NativeImage::close);
        GREYSCALE_SOURCES.clear();
    }
}
