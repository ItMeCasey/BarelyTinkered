package com.itmecasey.barelytinkered.client.screen;

import com.itmecasey.barelytinkered.BarelyTinkered;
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
    private static final int LIST_X = 9;
    private static final int LIST_Y = 15;
    private static final int LIST_W = 57;
    private static final int ROW_H = 11;
    private static final int ROWS = 5;
    private static final float TEXT_SCALE = 0.7F;

    private final ResourceLocation background;
    private int scroll;
    private int lastSelected = -1;

    protected SelectorStationScreen(M menu, Inventory inventory, Component title, String textureName) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.background = ResourceLocation.fromNamespaceAndPath(BarelyTinkered.MODID, "textures/gui/" + textureName + ".png");
    }

    /** Row labels, in the order of the menu's button ids. */
    protected abstract List<String> labels();

    protected abstract int selectedIndex();

    protected abstract void select(int index);

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(background, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        drawList(g, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // Names and values only: no title or inventory caption.
    }

    private void drawList(GuiGraphics g, int mouseX, int mouseY) {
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
                g.fill(leftPos + LIST_X - 1, topPos + y, leftPos + LIST_X + LIST_W, topPos + y + ROW_H, 0xFF5A6B85);
            } else if (hovered) {
                g.fill(leftPos + LIST_X - 1, topPos + y, leftPos + LIST_X + LIST_W, topPos + y + ROW_H, 0x60FFFFFF);
            }
            g.pose().pushPose();
            g.pose().scale(TEXT_SCALE, TEXT_SCALE, 1.0F);
            g.drawString(font, font.plainSubstrByWidth(labels.get(index), (int) ((LIST_W - 2) / TEXT_SCALE)),
                    (int) ((leftPos + LIST_X + 1) / TEXT_SCALE), (int) ((topPos + y + 2) / TEXT_SCALE), index == selected ? 0xFFFFFFFF : 0xFFC8CEDA, false);
            g.pose().popPose();
        }
        if (labels.size() > ROWS) {
            int trackH = ROWS * ROW_H;
            int thumbH = Math.max(6, trackH * ROWS / labels.size());
            int maxScroll = labels.size() - ROWS;
            int thumbY = LIST_Y + (trackH - thumbH) * scroll / maxScroll;
            g.fill(leftPos + LIST_X + LIST_W + 3, topPos + thumbY, leftPos + LIST_X + LIST_W + 7, topPos + thumbY + thumbH, 0xFF8892A6);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double relX = mouseX - leftPos;
        double relY = mouseY - topPos;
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
