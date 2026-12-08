package com.itmecasey.barelytinkered.client.screen;

import com.itmecasey.barelytinkered.core.GuiTheme;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** The mode button on a station's title line, right justified: a square button with a pixelated gradient square that switches the screens between dark, medium and light. */
final class ThemeButton {
    static final int W = 10;
    static final int H = 10;
    static final int X = 159;
    /** The gradient is 6 x 6 pixels, white at the top left to black at the bottom right, dithered in five tones. */
    private static final int N = 6;
    private static final int[][] BAYER = {{0, 2}, {3, 1}};

    private ThemeButton() {}

    static Path gameDir() {
        return Minecraft.getInstance().gameDirectory.toPath();
    }

    static GuiTheme theme() {
        return GuiTheme.get(gameDir());
    }

    static boolean hit(double relX, double relY, int y) {
        return relX >= X && relX < X + W && relY >= y && relY < y + H;
    }

    static void click() {
        GuiTheme.cycle(gameDir());
    }

    /** Draws the button at the title line (menu-relative coordinates) and its name as a tooltip while the mouse is over it. */
    static void draw(GuiGraphics g, GuiTheme t, int y, boolean hovered, int mouseX, int mouseY) {
        g.fill(X, y, X + W, y + H, t.edge);
        g.fill(X + 1, y + 1, X + W - 1, y + H - 1, hovered ? (t.button + 0x00101010) : t.button);
        for (int r = 0; r < N; r++) {
            for (int c = 0; c < N; c++) {
                double tone = (r + c) / (2.0 * (N - 1));
                double level = Math.max(0, Math.min(4, Math.round(tone * 4 + BAYER[r & 1][c & 1] / 4.0 - 0.375))) / 4.0;
                int v = (int) Math.round(240 - level * 216);
                g.fill(X + 2 + c, y + 2 + r, X + 3 + c, y + 3 + r, 0xFF000000 | (v << 16) | (v << 8) | v);
            }
        }
        if (hovered) {
            g.renderTooltip(Minecraft.getInstance().font, Component.literal(t.label()), mouseX, mouseY);
        }
    }
}
