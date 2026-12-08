package com.itmecasey.barelytinkered.client.screen;

import com.itmecasey.barelytinkered.BarelyTinkered;
import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.core.GearInstanceData;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import com.itmecasey.barelytinkered.menu.AssemblyTableMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Assembly Table: five mode tabs along the top and a stat drawer on the right showing the previewed gear. */
public class AssemblyTableScreen extends AbstractContainerScreen<AssemblyTableMenu> {
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath(BarelyTinkered.MODID, "textures/gui/assembly_table.png");
    private static final String[] TAB_NAMES = { "Assemble", "Socket", "Repair", "Disassemble", "Swap part" };
    private static final int TAB_X = 8;
    private static final int TAB_STEP = 28;
    private static final int TAB_W = 24;
    private static final int TAB_H = 15;
    private static final int DRAWER_X = 178;
    private static final int DRAWER_W = 70;
    private static final int DRAWER_Y = 25;
    private static final int DRAWER_H = 150;
    private static final float DRAWER_TEXT_SCALE = 0.8F;

    public AssemblyTableScreen(AssemblyTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 184;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        g.blit(BACKGROUND, leftPos + DRAWER_X, topPos, DRAWER_X, 0, 78, 184);
        int active = menu.activeMode();
        for (int i = 0; i < TAB_NAMES.length; i++) {
            int x = leftPos + TAB_X + i * TAB_STEP;
            if (i == active) {
                g.fill(x, topPos, x + TAB_W, topPos + TAB_H, 0x55FFFFFF);
            }
            g.renderItem(tabIcon(i), x + 4, topPos - 1);
            if (mouseX >= x && mouseX < x + TAB_W && mouseY >= topPos && mouseY < topPos + TAB_H) {
                g.renderTooltip(font, Component.literal(TAB_NAMES[i]), mouseX, mouseY);
            }
        }
        drawDrawer(g);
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
        // Names and values only: no title or inventory caption.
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
        y = drawLine(g, material + TinkerStacks.prettyId(gear.gearType().itemId().replace("modular_", "")), x, y, 0xFFFFFFFF);
        y = drawLine(g, "Durability " + (s.maxDurability() - gear.damage()) + "/" + s.maxDurability(), x, y, 0xFFC8CEDA);
        if (gear.gearType().isArmor()) {
            y = stat(g, "Armor", s.armor(), x, y);
            y = stat(g, "Toughness", s.toughness(), x, y);
        } else if (!gear.gearType().isAmmo()) {
            y = stat(g, "Damage", s.attackDamage(), x, y);
            y = stat(g, "Speed", s.attackSpeed(), x, y);
            if (gear.gearType().isHarvestTool()) {
                y = stat(g, "Mining", s.miningSpeed(), x, y);
                y = drawLine(g, "Tier " + s.miningLevel(), x, y, 0xFFC8CEDA);
            }
        }
        TinkerDataRegistry reg = TinkerDataRegistry.instance();
        y = drawLine(g, "Slots " + gear.usedUpgradeSlots(reg) + "/" + gear.totalUpgradeSlots(), x, y, 0xFFC8CEDA);
        for (var aug : gear.augments().entrySet()) {
            y = drawLine(g, TinkerStacks.prettyId(aug.getKey()) + " " + aug.getValue(), x, y, 0xFF9FD6A8);
        }
        for (var trait : s.traits().entrySet()) {
            y = drawLine(g, TinkerStacks.prettyId(trait.getKey()) + " " + trait.getValue(), x, y, 0xFFE0C58A);
        }
    }

    private int stat(GuiGraphics g, String label, double value, int x, int y) {
        return drawLine(g, label + " " + String.format(Locale.ROOT, "%.1f", value), x, y, 0xFFC8CEDA);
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
        if (relY >= 0 && relY < TAB_H) {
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
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
