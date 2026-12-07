package com.itmecasey.barelytinkered.client.render;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/** Generates 256-entry RGB lookup ramps from 3-stop MaterialPalette definitions. */
public final class PaletteRampGenerator {
    private static final Map<RampKey, int[]> RAMP_CACHE = new ConcurrentHashMap<>();

    private record RampKey(int shadow, int primary, int highlight) {}

    private PaletteRampGenerator() {}

    public static int[] getOrCreateRamp(MaterialPalette palette) {
        Objects.requireNonNull(palette, "palette");
        RampKey key = new RampKey(palette.shadowRgb(), palette.primaryRgb(), palette.highlightRgb());
        return RAMP_CACHE.computeIfAbsent(key, k -> buildRamp(k.shadow(), k.primary(), k.highlight()));
    }

    private static int[] buildRamp(int shadow, int primary, int highlight) {
        int[] ramp = new int[256];
        for (int lum = 0; lum < 256; lum++) {
            if (lum < 128) {
                float t = lum / 127.0f;
                ramp[lum] = lerpRgb(shadow, primary, t);
            } else {
                float t = (lum - 128) / 127.0f;
                ramp[lum] = lerpRgb(primary, highlight, t);
            }
        }
        return ramp;
    }

    public static int tintArgb(int argbPixel, int[] ramp) {
        int alpha = (argbPixel >>> 24) & 0xFF;
        if (alpha == 0) {
            return 0x00000000;
        }
        int r = (argbPixel >>> 16) & 0xFF;
        int g = (argbPixel >>> 8) & 0xFF;
        int b = argbPixel & 0xFF;

        int lum = Math.min(255, Math.max(0, (int) (0.299f * r + 0.587f * g + 0.114f * b)));
        int mappedRgb = ramp[lum];
        return (alpha << 24) | (mappedRgb & 0x00FFFFFF);
    }

    private static int lerpRgb(int a, int b, float t) {
        int ar = (a >>> 16) & 0xFF;
        int ag = (a >>> 8) & 0xFF;
        int ab = a & 0xFF;

        int br = (b >>> 16) & 0xFF;
        int bg = (b >>> 8) & 0xFF;
        int bb = b & 0xFF;

        int rr = Math.round(ar + (br - ar) * t);
        int rg = Math.round(ag + (bg - ag) * t);
        int rb = Math.round(ab + (bb - ab) * t);
        return ((rr & 0xFF) << 16) | ((rg & 0xFF) << 8) | (rb & 0xFF);
    }
}
