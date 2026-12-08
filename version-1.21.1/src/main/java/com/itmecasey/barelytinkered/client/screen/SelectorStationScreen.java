package com.itmecasey.barelytinkered.client.screen;

import com.itmecasey.barelytinkered.BarelyTinkered;
import com.itmecasey.barelytinkered.core.GuiTheme;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
    private final Map<GuiTheme, ResourceLocation> backgrounds = new HashMap<>();
    private int scroll;
    private boolean draggingBar;
    private int lastSelected = -1;

    protected SelectorStationScreen(M menu, Inventory inventory, Component title, String textureName) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.station = textureName;
    }

    /** Row labels, in the order of the menu's button ids. */
    protected abstract List<String> labels();

    protected abstract int selectedIndex();

    protected abstract void select(int index);

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        GuiTheme theme = ThemeButton.theme();
        ResourceLocation background = backgrounds.computeIfAbsent(theme,
                t -> ResourceLocation.fromNamespaceAndPath(BarelyTinkered.MODID, "textures/gui/" + t.folder + "/" + station + ".png"));
        g.blit(background, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        drawList(g, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        GuiTheme theme = ThemeButton.theme();
        g.drawString(font, title, 8, 5, theme.title, false);
        ThemeButton.draw(g, theme, 3, ThemeButton.hit(mouseX - leftPos, mouseY - topPos, 3), mouseX - leftPos, mouseY - topPos);
    }

    private void drawList(GuiGraphics g, int mouseX, int mouseY) {
        GuiTheme theme = ThemeButton.theme();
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
                g.fill(leftPos + LIST_X, topPos + y, leftPos + LIST_X + LIST_W, topPos + y + ROW_H, theme.selected);
            } else if (hovered) {
                g.fill(leftPos + LIST_X, topPos + y, leftPos + LIST_X + LIST_W, topPos + y + ROW_H, theme.hover);
            }
            g.pose().pushPose();
            g.pose().scale(TEXT_SCALE, TEXT_SCALE, 1.0F);
            g.drawString(font, fit(labels.get(index)),
                    (int) ((leftPos + LIST_X + 1) / TEXT_SCALE), (int) ((topPos + y + 2) / TEXT_SCALE), index == selected ? theme.selectedText : theme.text, false);
            g.pose().popPose();
        }
        if (labels.size() > ROWS) {
            int trackH = ROWS * ROW_H;
            int thumbH = Math.max(6, trackH * ROWS / labels.size());
            int maxScroll = labels.size() - ROWS;
            int thumbY = LIST_Y + (trackH - thumbH) * scroll / maxScroll;
            g.fill(leftPos + LIST_X + LIST_W + 6, topPos + thumbY, leftPos + LIST_X + LIST_W + 10, topPos + thumbY + thumbH, theme.thumb);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double relX = mouseX - leftPos;
        double relY = mouseY - topPos;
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
        return super.mouseClicked(mouseX, mouseY, button);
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
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (draggingBar) {
            dragTo(mouseY - topPos);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingBar = false;
        return super.mouseReleased(mouseX, mouseY, button);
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
