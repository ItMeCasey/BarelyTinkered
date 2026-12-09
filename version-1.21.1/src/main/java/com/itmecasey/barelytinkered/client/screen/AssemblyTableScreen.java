package com.itmecasey.barelytinkered.client.screen;

import com.itmecasey.barelytinkered.BarelyTinkered;
import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.core.GearBlueprints;
import com.itmecasey.barelytinkered.core.GearInstanceData;
import com.itmecasey.barelytinkered.core.GuiTheme;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import com.itmecasey.barelytinkered.menu.AssemblyTableMenu;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Assembly Table: five mode tabs along the top and a stat drawer on the right showing the previewed gear. */
public class AssemblyTableScreen extends AbstractContainerScreen<AssemblyTableMenu> {
    private final Map<GuiTheme, ResourceLocation> backgrounds = new HashMap<>();
    private static final String[] TAB_NAMES = { "Assemble", "Socket", "Repair", "Disassemble", "Swap part" };
    private static final int TAB_X = 8;
    private static final int TAB_STEP = 24;
    private static final int TAB_W = 22;
    /** Tabs rise above the window: from TAB_TOP down to the frame, tall enough to hold a 16 pixel icon with room around it. */
    private static final int TAB_TOP = -6;
    private static final int TAB_BOTTOM = 18;
    private static final int LIST_PANEL_X = -74;
    private static final int LIST_X = -69;
    private static final int LIST_W = 62;
    private static final int LIST_Y = 33;
    private static final int ROW_H = 10;
    private static final int LIST_ROWS = 13;
    private static final float LIST_TEXT_SCALE = 0.7F;
    private static final int DRAWER_X = 178;
    private static final int DRAWER_W = 70;
    private static final int DRAWER_Y = 25;
    private static final int DRAWER_H = 150;
    private static final float DRAWER_TEXT_SCALE = 0.8F;

    private final Map<String, ItemStack> ghostStacks = new HashMap<>();
    private int listScroll;
    private int selectedRow = -1;
    private boolean draggingBar;

    public AssemblyTableScreen(AssemblyTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 184;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        GuiTheme theme = ThemeButton.theme();
        ResourceLocation background = backgrounds.computeIfAbsent(theme,
                t -> ResourceLocation.fromNamespaceAndPath(BarelyTinkered.MODID, "textures/gui/" + t.folder + "/assembly_table.png"));
        g.blit(background, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        g.blit(background, leftPos + DRAWER_X, topPos, DRAWER_X, 0, 78, 184);
        if (menu.activeMode() == AssemblyTableMenu.MODE_ASSEMBLE) {
            g.blit(background, leftPos + LIST_PANEL_X, topPos, DRAWER_X, 0, 78, 184);
            drawGearList(g, theme);
        }
        int active = menu.activeMode();
        for (int i = 0; i < TAB_NAMES.length; i++) {
            int x = leftPos + TAB_X + i * TAB_STEP;
            drawTab(g, theme, x, topPos + TAB_TOP, topPos + TAB_BOTTOM, i == active);
            g.renderItem(tabIcon(i), x + 3, topPos + TAB_TOP + 4);
            if (mouseX >= x && mouseX < x + TAB_W && mouseY >= topPos + TAB_TOP && mouseY < topPos + TAB_BOTTOM) {
                g.renderTooltip(font, Component.literal(TAB_NAMES[i]), mouseX, mouseY);
            }
        }
        drawDrawer(g);
    }

    /** A flat tab in the window's colors; the active one is the window's color and runs into it. */
    private static void drawTab(GuiGraphics g, GuiTheme theme, int x, int top, int bottom, boolean active) {
        g.fill(x, top, x + TAB_W, bottom, theme.edge);
        g.fill(x + 1, top + 1, x + TAB_W - 1, bottom, active ? theme.window : theme.panel);
        if (active) {
            g.fill(x + 1, bottom - 1, x + TAB_W - 1, bottom + 1, theme.window);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (menu.activeMode() == AssemblyTableMenu.MODE_ASSEMBLE) {
            drawGhosts(g, mouseX, mouseY);
        }
    }

    private static ItemStack tabIcon(int mode) {
        return switch (mode) {
            case AssemblyTableMenu.MODE_ASSEMBLE -> new ItemStack(ModContent.item("forging_hammer"));
            case AssemblyTableMenu.MODE_SOCKET -> new ItemStack(ModContent.item("augment_silken_mesh"));
            case AssemblyTableMenu.MODE_REPAIR -> new ItemStack(ModContent.item("steel_ingot"));
            case AssemblyTableMenu.MODE_DISASSEMBLE -> new ItemStack(Items.SHEARS);
            default -> new ItemStack(ModContent.item("thread_spool"));
        };
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        GuiTheme theme = ThemeButton.theme();
        g.drawString(font, title, 9, 22, theme.title, false);
        ThemeButton.draw(g, theme, 20, ThemeButton.hit(mouseX - leftPos, mouseY - topPos, 20), mouseX - leftPos, mouseY - topPos);
    }

    private void drawDrawer(GuiGraphics g) {
        GearInstanceData gear = menu.previewGear();
        int x = leftPos + DRAWER_X + 5;
        int y = topPos + DRAWER_Y + 5;
        if (gear == null) {
            return;
        }
        var s = gear.stats();
        String material = gear.parts().isEmpty() ? "" : TinkerStacks.prettyId(gear.parts().get(0).materialId()) + " ";
        y = drawLine(g, material + TinkerStacks.prettyId(gear.gearType().itemId().replace("modular_", "")), x, y, ThemeButton.theme().title);
        y = drawLine(g, "Durability " + (s.maxDurability() - gear.damage()) + "/" + s.maxDurability(), x, y, ThemeButton.theme().text);
        if (gear.gearType().isArmor()) {
            y = stat(g, "Armor", s.armor(), x, y);
            y = stat(g, "Toughness", s.toughness(), x, y);
        } else if (!gear.gearType().isAmmo()) {
            y = stat(g, "Damage", s.attackDamage(), x, y);
            y = stat(g, "Speed", s.attackSpeed(), x, y);
            if (gear.gearType().isHarvestTool()) {
                y = stat(g, "Mining", s.miningSpeed(), x, y);
                y = drawLine(g, "Tier " + s.miningLevel(), x, y, ThemeButton.theme().text);
            }
        }
        TinkerDataRegistry reg = TinkerDataRegistry.instance();
        y = drawLine(g, "Slots " + gear.usedUpgradeSlots(reg) + "/" + gear.totalUpgradeSlots(), x, y, ThemeButton.theme().text);
        for (var aug : gear.augments().entrySet()) {
            y = drawLine(g, TinkerStacks.prettyId(aug.getKey()) + " " + aug.getValue(), x, y, ThemeButton.theme().good);
        }
        for (var trait : s.traits().entrySet()) {
            y = drawLine(g, TinkerStacks.prettyId(trait.getKey()) + " " + trait.getValue(), x, y, ThemeButton.theme().heading);
        }
    }

    private void drawGearList(GuiGraphics g, GuiTheme theme) {
        List<GearBlueprints.Row> rows = GearBlueprints.rows();
        listScroll = Math.max(0, Math.min(listScroll, Math.max(0, rows.size() - LIST_ROWS)));
        for (int i = 0; i < LIST_ROWS; i++) {
            int index = listScroll + i;
            if (index >= rows.size()) {
                break;
            }
            GearBlueprints.Row row = rows.get(index);
            int y = topPos + LIST_Y + i * ROW_H;
            if (index == selectedRow) {
                g.fill(leftPos + LIST_X, y, leftPos + LIST_X + LIST_W, y + ROW_H, theme.selected);
            }
            g.pose().pushPose();
            g.pose().scale(LIST_TEXT_SCALE, LIST_TEXT_SCALE, 1.0F);
            int color = row.heading() ? theme.heading : (index == selectedRow ? theme.selectedText : theme.text);
            int indent = row.heading() ? 1 : 4;
            g.drawString(font, row.label(), (int) ((leftPos + LIST_X + indent) / LIST_TEXT_SCALE), (int) ((y + 2) / LIST_TEXT_SCALE), color, false);
            g.pose().popPose();
        }
        if (rows.size() > LIST_ROWS) {
            int trackH = LIST_ROWS * ROW_H;
            int thumbH = Math.max(6, trackH * LIST_ROWS / rows.size());
            int thumbY = topPos + LIST_Y + (trackH - thumbH) * listScroll / (rows.size() - LIST_ROWS);
            g.fill(leftPos + LIST_X + LIST_W - 3, thumbY, leftPos + LIST_X + LIST_W, thumbY + thumbH, theme.thumb);
        }
    }

    /** Faded part icons in the empty input slots of the chosen gear, showing which parts it needs and where they go. */
    private void drawGhosts(GuiGraphics g, int mouseX, int mouseY) {
        List<GearBlueprints.Row> rows = GearBlueprints.rows();
        if (selectedRow < 0 || selectedRow >= rows.size() || rows.get(selectedRow).heading()) {
            return;
        }
        List<GearBlueprints.PartSlot> needed = rows.get(selectedRow).slots();
        for (int i = 0; i < needed.size() && i < AssemblyTableMenu.STAGING_SLOTS; i++) {
            var slot = menu.slots.get(i);
            if (!slot.getItem().isEmpty()) {
                continue;
            }
            GearBlueprints.PartSlot part = needed.get(i);
            int sx = leftPos + slot.x;
            int sy = topPos + slot.y;
            g.renderItem(ghost(part.partId()), sx, sy);
            g.fill(sx, sy, sx + 16, sy + 16, (ThemeButton.theme().ghost & 0x00FFFFFF) | (part.optional() ? 0xC0000000 : 0x80000000));
            if (mouseX >= sx && mouseX < sx + 16 && mouseY >= sy && mouseY < sy + 16 && menu.getCarried().isEmpty()) {
                g.renderTooltip(font, Component.literal(TinkerStacks.prettyId(part.partId()) + (part.optional() ? " (optional)" : "")), mouseX, mouseY);
            }
        }
    }

    private ItemStack ghost(String partId) {
        return ghostStacks.computeIfAbsent(partId, id -> TinkerStacks.createPartStack(id, GearBlueprints.ghostMaterial(id)));
    }

    private int stat(GuiGraphics g, String label, double value, int x, int y) {
        return drawLine(g, label + " " + String.format(Locale.ROOT, "%.1f", value), x, y, ThemeButton.theme().text);
    }

    /** Draws one stat line small and wraps it inside the drawer; returns the y for the next line. */
    private int drawLine(GuiGraphics g, String text, int x, int y, int color) {
        for (var line : font.split(Component.literal(text), (int) ((DRAWER_W - 8) / DRAWER_TEXT_SCALE))) {
            if (y + 8 > topPos + DRAWER_Y + DRAWER_H) {
                return y;
            }
            g.pose().pushPose();
            g.pose().scale(DRAWER_TEXT_SCALE, DRAWER_TEXT_SCALE, 1.0F);
            g.drawString(font, line, (int) (x / DRAWER_TEXT_SCALE), (int) (y / DRAWER_TEXT_SCALE), color, false);
            g.pose().popPose();
            y += 8;
        }
        return y + 2;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double relX = mouseX - leftPos;
        double relY = mouseY - topPos;
        if (ThemeButton.hit(relX, relY, 20)) {
            ThemeButton.click();
            return true;
        }
        if (relY >= TAB_TOP && relY < TAB_BOTTOM) {
            for (int i = 0; i < TAB_NAMES.length; i++) {
                double tx = TAB_X + i * TAB_STEP;
                if (relX >= tx && relX < tx + TAB_W) {
                    if (minecraft != null && minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, i);
                    }
                    return true;
                }
            }
        }
        if (menu.activeMode() == AssemblyTableMenu.MODE_ASSEMBLE && GearBlueprints.rows().size() > LIST_ROWS
                && relX >= LIST_X + LIST_W - 5 && relX < LIST_X + LIST_W + 3 && relY >= LIST_Y - 1 && relY < LIST_Y + LIST_ROWS * ROW_H + 1) {
            draggingBar = true;
            dragTo(relY);
            return true;
        }
        if (menu.activeMode() == AssemblyTableMenu.MODE_ASSEMBLE && relX >= LIST_X && relX < LIST_X + LIST_W
                && relY >= LIST_Y && relY < LIST_Y + LIST_ROWS * ROW_H) {
            int index = listScroll + (int) ((relY - LIST_Y) / ROW_H);
            List<GearBlueprints.Row> rows = GearBlueprints.rows();
            if (index < rows.size() && !rows.get(index).heading()) {
                selectedRow = index == selectedRow ? -1 : index;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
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

    /** Moves the gear list so the scroll thumb follows the mouse, like a slider. */
    private void dragTo(double relY) {
        int size = GearBlueprints.rows().size();
        int max = size - LIST_ROWS;
        if (max <= 0) {
            return;
        }
        int trackH = LIST_ROWS * ROW_H;
        int thumbH = Math.max(6, trackH * LIST_ROWS / size);
        double t = (relY - LIST_Y - thumbH / 2.0) / (trackH - thumbH);
        listScroll = (int) Math.round(Math.max(0.0, Math.min(1.0, t)) * max);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        double relX = x - leftPos;
        double relY = y - topPos;
        if (menu.activeMode() == AssemblyTableMenu.MODE_ASSEMBLE && relX >= LIST_PANEL_X && relX < 0 && relY >= 24 && relY < 176) {
            int max = Math.max(0, GearBlueprints.rows().size() - LIST_ROWS);
            listScroll = Math.max(0, Math.min(max, listScroll - (int) Math.signum(scrollY)));
            return true;
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }
}
