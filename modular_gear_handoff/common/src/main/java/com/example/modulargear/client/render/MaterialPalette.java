package com.example.modulargear.client.render;

import java.util.Objects;

public record MaterialPalette(String id, int shadowRgb, int primaryRgb, int highlightRgb) {
    public MaterialPalette {
        Objects.requireNonNull(id, "id");
    }

    public static int parseHexRgb(String hex) {
        String cleaned = hex.startsWith("#") ? hex.substring(1) : hex;
        return Integer.parseInt(cleaned, 16) & 0x00FFFFFF;
    }
}
