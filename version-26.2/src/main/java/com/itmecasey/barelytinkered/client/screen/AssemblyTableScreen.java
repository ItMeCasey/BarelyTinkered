package com.itmecasey.barelytinkered.client.screen;

import com.itmecasey.barelytinkered.BarelyTinkered;
import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.core.GearInstanceData;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import com.itmecasey.barelytinkered.menu.AssemblyTableMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Assembly Table: five mode tabs along the top and a stat drawer on the right showing the previewed gear. */
public class AssemblyTableScreen extends AbstractContainerScreen<AssemblyTableMenu> {
    private static final Identifier BACKGROUND = Identifier.fromNamespaceAndPath(BarelyTinkered.MODID, "textures/gui/assembly_table.png");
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
        super(menu, inventory, title, 176, 184);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        g.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        g.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos + DRAWER_X, topPos, (float) DRAWER_X, 0.0F, 78, 184, 256, 256);
        int active = menu.activeMode();
        for (int i = 0; i < TAB_NAMES.length; i++) {
            int x = leftPos + TAB_X + i * TAB_STEP;
            if (i == active) {
                g.fill(x, topPos, x + TAB_W, topPos + TAB_H, 0x55FFFFFF);
            }
            g.item(tabIcon(i), x + 4, topPos - 1);
            if (mouseX >= x && mouseX < x + TAB_W && mouseY >= topPos && mouseY < topPos + TAB_H) {
                g.setTooltipForNextFrame(Component.literal(TAB_NAMES[i]), mouseX, mouseY);
            }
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
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        // Names and values only: no title or inventory caption.
    }

    @Override
    protected void extractSlots(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.extractSlots(g, mouseX, mouseY);
        GearInstanceData gear = menu.previewGear();
        int x = DRAWER_X + 5;
        int y = DRAWER_Y + 5;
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

    private int stat(GuiGraphicsExtractor g, String label, double value, int x, int y) {
        return drawLine(g, label + " " + String.format(Locale.ROOT, "%.1f", value), x, y, 0xFFC8CEDA);
    }

    /** Draws one stat line small and wraps it inside the drawer; returns the y for the next line. */
    private int drawLine(GuiGraphicsExtractor g, String text, int x, int y, int color) {
        for (var line : font.split(Component.literal(text), (int) ((DRAWER_W - 8) / DRAWER_TEXT_SCALE))) {
            if (y + 8 > DRAWER_Y + DRAWER_H) {
                return y;
            }
            g.pose().pushMatrix();
            g.pose().scale(DRAWER_TEXT_SCALE, DRAWER_TEXT_SCALE);
            g.text(font, line, (int) (x / DRAWER_TEXT_SCALE), (int) (y / DRAWER_TEXT_SCALE), color, false);
            g.pose().popMatrix();
            y += 8;
        }
        return y + 2;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double relX = event.x() - leftPos;
        double relY = event.y() - topPos;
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
        return super.mouseClicked(event, doubleClick);
    }
}
