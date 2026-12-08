package com.itmecasey.barelytinkered.client.screen;

import com.itmecasey.barelytinkered.core.GuiTheme;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** The mode button on a station's title line, right justified: a moon, half disc or sun glyph that switches the screens between dark, medium and light. */
final class ThemeButton {
    static final int W = 18;
    static final int H = 10;
    static final int X = 151;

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
        String[] rows = t.glyph();
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length(); c++) {
                if (rows[r].charAt(c) == '#') {
                    g.fill(X + 5 + c, y + 2 + r - 1, X + 6 + c, y + 3 + r - 1, t.text);
                }
            }
        }
        if (hovered) {
            g.renderTooltip(Minecraft.getInstance().font, Component.literal(t.label()), mouseX, mouseY);
        }
    }
}
