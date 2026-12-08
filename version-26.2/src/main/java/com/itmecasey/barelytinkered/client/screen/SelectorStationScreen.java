package com.itmecasey.barelytinkered.client.screen;

import com.itmecasey.barelytinkered.BarelyTinkered;
import com.itmecasey.barelytinkered.core.GuiTheme;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * Shared screen for the stations that pick what to make from a scrolling list on the left
 * (Forging Anvil, Sewing Machine, Part Bench). The list panel is the dark area at 8,8 to 66,70 in the 176x166 background.
 */
abstract class SelectorStationScreen<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {
    private static final int LIST_X = 12;
    private static final int LIST_Y = 20;
    private static final int LIST_W = 54;
    private static final int ROW_H = 10;
    private static final int ROWS = 5;
    private static final float TEXT_SCALE = 0.6F;

    private final String station;
    private final Map<GuiTheme, Identifier> backgrounds = new HashMap<>();
    private int scroll;
    private boolean draggingBar;
    private int lastSelected = -1;

    protected SelectorStationScreen(M menu, Inventory inventory, Component title, String textureName) {
        super(menu, inventory, title, 176, 166);
        this.station = textureName;
    }

    /** Row labels, in the order of the menu's button ids. */
    protected abstract List<String> labels();

    protected abstract int selectedIndex();

    protected abstract void select(int index);

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        GuiTheme theme = ThemeButton.theme();
        Identifier background = backgrounds.computeIfAbsent(theme,
                t -> Identifier.fromNamespaceAndPath(BarelyTinkered.MODID, "textures/gui/" + t.folder + "/" + station + ".png"));
        g.blit(RenderPipelines.GUI_TEXTURED, background, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        GuiTheme theme = ThemeButton.theme();
        g.text(font, title, 8, 5, theme.title, false);
        int relX = mouseX - leftPos;
        int relY = mouseY - topPos;
        ThemeButton.draw(g, theme, 3, ThemeButton.hit(relX, relY, 3), mouseX, mouseY);
    }

    @Override
    protected void extractSlots(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        // The list lives in menu-relative coordinates (the pose is already translated by leftPos/topPos here).
        List<String> labels = labels();
        clampScroll(labels.size());
        int selected = selectedIndex();
        if (selected != lastSelected) {
            lastSelected = selected;
            if (selected < scroll) {
                scroll = selected;
            } else if (selected >= scroll + ROWS) {
                scroll = selected - ROWS + 1;
            }
            clampScroll(labels.size());
        }
        GuiTheme theme = ThemeButton.theme();
        int relX = mouseX - leftPos;
        int relY = mouseY - topPos;
        for (int row = 0; row < ROWS; row++) {
            int index = scroll + row;
            if (index >= labels.size()) {
                break;
            }
            int y = LIST_Y + row * ROW_H;
            boolean hovered = relX >= LIST_X && relX < LIST_X + LIST_W && relY >= y && relY < y + ROW_H;
            if (index == selected) {
                g.fill(LIST_X, y, LIST_X + LIST_W, y + ROW_H, theme.selected);
            } else if (hovered) {
                g.fill(LIST_X, y, LIST_X + LIST_W, y + ROW_H, theme.hover);
            }
            g.pose().pushMatrix();
            g.pose().scale(TEXT_SCALE, TEXT_SCALE);
            g.text(font, fit(labels.get(index)),
                    (int) ((LIST_X + 1) / TEXT_SCALE), (int) ((y + 2) / TEXT_SCALE), index == selected ? theme.selectedText : theme.text, false);
            g.pose().popMatrix();
        }
        if (labels.size() > ROWS) {
            int trackH = ROWS * ROW_H;
            int thumbH = Math.max(6, trackH * ROWS / labels.size());
            int maxScroll = labels.size() - ROWS;
            int thumbY = LIST_Y + (trackH - thumbH) * scroll / maxScroll;
            g.fill(LIST_X + LIST_W + 6, thumbY, LIST_X + LIST_W + 10, thumbY + thumbH, theme.thumb);
        }
        super.extractSlots(g, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double relX = event.x() - leftPos;
        double relY = event.y() - topPos;
        if (ThemeButton.hit(relX, relY, 3)) {
            ThemeButton.click();
            return true;
        }
        if (labels().size() > ROWS && relX >= LIST_X + LIST_W + 4 && relX < LIST_X + LIST_W + 11
                && relY >= LIST_Y - 1 && relY < LIST_Y + ROWS * ROW_H + 1) {
            draggingBar = true;
            dragTo(relY);
            return true;
        }
        if (relX >= LIST_X && relX < LIST_X + LIST_W && relY >= LIST_Y && relY < LIST_Y + ROWS * ROW_H) {
            int index = scroll + (int) ((relY - LIST_Y) / ROW_H);
            if (index < labels().size()) {
                select(index);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        double relX = x - leftPos;
        double relY = y - topPos;
        if (relX >= LIST_X && relX < LIST_X + LIST_W + 6 && relY >= LIST_Y && relY < LIST_Y + ROWS * ROW_H) {
            scroll -= (int) Math.signum(scrollY);
            clampScroll(labels().size());
            return true;
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    /** The label cut to fit the list panel, with two dots when it was shortened.
     */
    private String fit(String label) {
        int avail = (int) ((LIST_W - 3) / TEXT_SCALE);
        if (font.width(label) <= avail) {
            return label;
        }
        return font.plainSubstrByWidth(label, avail - font.width("..")) + "..";
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (draggingBar) {
            dragTo(event.y() - topPos);
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        draggingBar = false;
        return super.mouseReleased(event);
    }

    /** Moves the list so the scroll thumb follows the mouse, like a slider. */
    private void dragTo(double relY) {
        int size = labels().size();
        int max = size - ROWS;
        if (max <= 0) {
            return;
        }
        int trackH = ROWS * ROW_H;
        int thumbH = Math.max(6, trackH * ROWS / size);
        double t = (relY - LIST_Y - thumbH / 2.0) / (trackH - thumbH);
        scroll = (int) Math.round(Math.max(0.0, Math.min(1.0, t)) * max);
    }

    private void clampScroll(int size) {
        scroll = Math.max(0, Math.min(scroll, Math.max(0, size - ROWS)));
    }

    /** Sends the chosen row to the server menu. */
    protected final void sendButton(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }
}
