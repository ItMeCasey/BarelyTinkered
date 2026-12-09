package com.itmecasey.barelytinkered.client.screen;

import com.itmecasey.barelytinkered.core.BookContent;
import com.itmecasey.barelytinkered.core.GuiTheme;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The guide book: four chapters (Materials, Parts, Augments, Stations) listed from the loaded data, scrolled with the mouse wheel. */
public class GuideBookScreen extends Screen {
    private static final int W = 320;
    private static final int H = 200;
    private static final int TAB_W = 74;
    private static final int TAB_H = 24;
    private static final int PAD = 8;
    private static final int HEADER = 22;
    private static final int LINE = 10;

    private static final int ICON = 22;

    private record Row(int y, String text, int kind, net.minecraft.world.item.ItemStack stack) {}

    private final List<BookContent.Chapter> chapters;
    private int chapter;
    private int scroll;
    private int left;
    private int top;
    private int contentHeight;
    private final List<Row> rows = new ArrayList<>();

    private GuideBookScreen() {
        super(Component.literal("Tinker's Guide"));
        TinkerDataRegistry registry = TinkerDataRegistry.instance();
        registry.ensureLoadedFromClasspath();
        this.chapters = BookContent.chapters(registry);
    }

    public static void open() {
        Minecraft.getInstance().gui.setScreen(new GuideBookScreen());
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        layout();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int textWidth() {
        return W - TAB_W - PAD * 3 - 8;
    }

    private int viewHeight() {
        return H - HEADER - PAD;
    }

    /** Wraps every entry of the current chapter into rows with their vertical position inside the scrolling area. */
    private void layout() {
        rows.clear();
        int y = 0;
        for (BookContent.Entry entry : chapters.get(chapter).entries()) {
            rows.add(new Row(y, entry.title(), 0, null));
            rows.add(new Row(y, entry.label(), 1, null));
            rows.add(new Row(y - 1, "", 4, stackOf(entry.icon())));
            y += LINE + 2;
            int firstBodyY = y;
            for (String line : entry.lines()) {
                for (String part : wrap(line, textWidth() - ICON)) {
                    rows.add(new Row(y, part, 2, null));
                    y += LINE;
                }
            }
            y = Math.max(y, firstBodyY + 12);   // room for the 16 pixel icon under the title
            y += 3;
            rows.add(new Row(y, "", 3, null));
            y += 6;
        }
        contentHeight = y;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, contentHeight - viewHeight())));
    }

    private final java.util.Map<BookContent.Icon, net.minecraft.world.item.ItemStack> icons = new java.util.HashMap<>();

    /** The item stack an entry's icon stands for: a part in a material, or one of the mod's own items (stations draw as blocks). */
    private net.minecraft.world.item.ItemStack stackOf(BookContent.Icon icon) {
        if (icon == null) {
            return null;
        }
        return icons.computeIfAbsent(icon, i -> {
            if (i.kind().equals("part")) {
                return com.itmecasey.barelytinkered.data.TinkerStacks.createPartStack(i.id(), i.material());
            }
            net.minecraft.world.item.Item item = com.itmecasey.barelytinkered.ModContent.item(i.id());
            return item == null ? net.minecraft.world.item.ItemStack.EMPTY : new net.minecraft.world.item.ItemStack(item);
        });
    }

    private List<String> wrap(String text, int maxWidth) {
        List<String> out = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = current.length() == 0 ? word : current + " " + word;
            if (font.width(candidate) > maxWidth && current.length() > 0) {
                out.add(current.toString());
                current = new StringBuilder(word);
            } else {
                current = new StringBuilder(candidate);
            }
        }
        if (current.length() > 0) {
            out.add(current.toString());
        }
        return out;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        drawBook(g, mouseX, mouseY);
    }

    private void drawBook(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        GuiTheme theme = ThemeButton.theme();
        g.fill(left, top, left + W, top + H, theme.edge);
        g.fill(left + 1, top + 1, left + W - 1, top + H - 1, theme.window);
        text(g, "Tinker's Guide", left + PAD, top + 7, theme.title);
        // chapter tabs
        for (int i = 0; i < chapters.size(); i++) {
            int x = left + PAD;
            int y = top + HEADER + i * (TAB_H + 2);
            boolean hover = mouseX >= x && mouseX < x + TAB_W && mouseY >= y && mouseY < y + TAB_H;
            g.fill(x, y, x + TAB_W, y + TAB_H, i == chapter ? theme.selected : hover ? theme.hover : theme.button);
            text(g, chapters.get(i).name(), x + 6, y + 8, i == chapter ? theme.selectedText : theme.text);
        }
        // content
        int cx = left + PAD * 2 + TAB_W;
        int cTop = top + HEADER;
        int cBottom = top + H - PAD;
        g.fill(cx - 4, cTop, left + W - PAD, cBottom, theme.panel);
        for (Row row : rows) {
            int y = cTop + 3 + row.y() - scroll;
            if (y < cTop + 1 || y + 9 > cBottom - 1) {
                continue;
            }
            switch (row.kind()) {
                case 0 -> text(g, row.text(), cx + ICON, y, theme.heading);
                case 1 -> text(g, row.text(), left + W - PAD - 12 - font.width(row.text()), y, theme.muted);
                case 2 -> text(g, row.text(), cx + ICON, y, theme.text);
                case 4 -> {
                    if (row.stack() != null && y + 15 <= cBottom - 1) {
                        g.item(row.stack(), cx, y);
                    }
                }
                default -> g.fill(cx, y - 1, left + W - PAD - 12, y, theme.edge);
            }
        }
        if (contentHeight > viewHeight()) {
            int track = cBottom - cTop - 4;
            int thumb = Math.max(8, track * viewHeight() / contentHeight);
            int thumbY = cTop + 2 + (track - thumb) * scroll / Math.max(1, contentHeight - viewHeight());
            g.fill(left + W - PAD - 6, thumbY, left + W - PAD - 2, thumbY + thumb, theme.thumb);
        }
    }

    private void text(GuiGraphicsExtractor g, String s, int x, int y, int color) {
        g.text(font, s, x, y, color, false);
    }

    private boolean clickTab(double mx, double my) {
        for (int i = 0; i < chapters.size(); i++) {
            int x = left + PAD;
            int y = top + HEADER + i * (TAB_H + 2);
            if (mx >= x && mx < x + TAB_W && my >= y && my < y + TAB_H) {
                chapter = i;
                scroll = 0;
                layout();
                return true;
            }
        }
        return false;
    }

    private boolean doScroll(double amount) {
        scroll = (int) Math.max(0, Math.min(Math.max(0, contentHeight - viewHeight()), scroll - amount * 20));
        return true;
    }

    private boolean doKey(int key) {
        return switch (key) {
            case 265 -> doScroll(1);          // up
            case 264 -> doScroll(-1);         // down
            case 266 -> doScroll(viewHeight() / 20.0);    // page up
            case 267 -> doScroll(-viewHeight() / 20.0);   // page down
            default -> false;
        };
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        return clickTab(event.x(), event.y()) || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        return doScroll(scrollY);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        return doKey(event.key()) || super.keyPressed(event);
    }
}
