package com.itmecasey.barelytinkered.client.screen;

import com.itmecasey.barelytinkered.BarelyTinkered;
import com.itmecasey.barelytinkered.core.GuiTheme;
import com.itmecasey.barelytinkered.menu.SmeltryMenu;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** The Smeltry screen: two ingot slots, a fuel slot, a progress arrow and the output. No recipe list: the Smeltry picks the alloy from the ingots. */
public class SmeltryScreen extends AbstractContainerScreen<SmeltryMenu> {
    private static final int ARROW_X = 92;
    private static final int ARROW_Y = 38;
    private static final int ARROW_LEN = 24;

    private final Map<GuiTheme, ResourceLocation> backgrounds = new HashMap<>();

    public SmeltryScreen(SmeltryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        GuiTheme theme = ThemeButton.theme();
        ResourceLocation background = backgrounds.computeIfAbsent(theme,
                t -> ResourceLocation.fromNamespaceAndPath(BarelyTinkered.MODID, "textures/gui/" + t.folder + "/smeltry.png"));
        g.blit(background, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int total = menu.total();
        int filled = total <= 0 ? 0 : Math.min(ARROW_LEN, menu.progress() * ARROW_LEN / total);
        for (int col = 0; col < filled; col++) {
            for (int row = -8; row < 8; row++) {
                if (arrowPixel(col, row)) {
                    g.fill(leftPos + ARROW_X + col, topPos + ARROW_Y + row, leftPos + ARROW_X + col + 1, topPos + ARROW_Y + row + 1, theme.heading);
                }
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        GuiTheme theme = ThemeButton.theme();
        g.drawString(font, title, 8, 5, theme.title, false);
        ThemeButton.draw(g, theme, 3, ThemeButton.hit(mouseX - leftPos, mouseY - topPos, 3), mouseX - leftPos, mouseY - topPos);
    }

    /** The progress arrow: 24 columns, a 4 pixel shaft for 16 of them and a head for the last 8. Columns up to the batch's progress are filled. */
    private static boolean arrowPixel(int col, int row) {
        if (col < 16) {
            return row >= -2 && row <= 1;
        }
        int h = 7 - (col - 16);
        return row >= -h && row < h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (ThemeButton.hit(mouseX - leftPos, mouseY - topPos, 3)) {
            ThemeButton.click();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
