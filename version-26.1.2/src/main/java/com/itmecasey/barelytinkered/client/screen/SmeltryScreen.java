package com.itmecasey.barelytinkered.client.screen;

import com.itmecasey.barelytinkered.BarelyTinkered;
import com.itmecasey.barelytinkered.core.GuiTheme;
import com.itmecasey.barelytinkered.menu.SmeltryMenu;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The Smeltry screen: two ingot slots, a fuel slot, a progress arrow and the output. No recipe list: the Smeltry picks the alloy from the ingots. */
public class SmeltryScreen extends AbstractContainerScreen<SmeltryMenu> {
    private static final int ARROW_X = 92;
    private static final int ARROW_Y = 38;
    private static final int ARROW_LEN = 24;

    private final Map<GuiTheme, Identifier> backgrounds = new HashMap<>();

    public SmeltryScreen(SmeltryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        GuiTheme theme = ThemeButton.theme();
        Identifier background = backgrounds.computeIfAbsent(theme,
                t -> Identifier.fromNamespaceAndPath(BarelyTinkered.MODID, "textures/gui/" + t.folder + "/smeltry.png"));
        g.blit(RenderPipelines.GUI_TEXTURED, background, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        GuiTheme theme = ThemeButton.theme();
        g.text(font, title, 8, 5, theme.title, false);
        ThemeButton.draw(g, theme, 3, ThemeButton.hit(mouseX - leftPos, mouseY - topPos, 3), mouseX, mouseY);
    }

    @Override
    protected void extractSlots(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        // menu-relative coordinates: the pose is already translated by leftPos and topPos here
        int total = menu.total();
        int filled = total <= 0 ? 0 : Math.min(ARROW_LEN, menu.progress() * ARROW_LEN / total);
        int color = ThemeButton.theme().heading;
        for (int col = 0; col < filled; col++) {
            for (int row = -8; row < 8; row++) {
                if (arrowPixel(col, row)) {
                    g.fill(ARROW_X + col, ARROW_Y + row, ARROW_X + col + 1, ARROW_Y + row + 1, color);
                }
            }
        }
        super.extractSlots(g, mouseX, mouseY);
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
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (ThemeButton.hit(event.x() - leftPos, event.y() - topPos, 3)) {
            ThemeButton.click();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }
}
