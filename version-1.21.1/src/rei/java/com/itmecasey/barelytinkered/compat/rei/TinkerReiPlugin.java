package com.itmecasey.barelytinkered.compat.rei;

import com.itmecasey.barelytinkered.compat.ViewerData;
import com.itmecasey.barelytinkered.compat.ViewerLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.forge.REIPluginClient;
import net.minecraft.network.chat.Component;

/** REI support: one page type each for the stations, alloys and augments. The displays are made on the client and never travel. */
@REIPluginClient
public class TinkerReiPlugin implements REIClientPlugin {
    /** Dev tour hook: opens REI's recipe screen on one of this mod's categories, by page path. */
    public static boolean show(String path) {
        for (ViewerData.Kind kind : ViewerData.Kind.values()) {
            if (kind.path().equals(path)) {
                return me.shedaniel.rei.api.client.view.ViewSearchBuilder.builder().addCategory(id(kind)).open();
            }
        }
        return false;
    }

    private static CategoryIdentifier<PageDisplay> id(ViewerData.Kind kind) {
        return CategoryIdentifier.of(ViewerData.id(kind.path()));
    }

    /** A part item is one item for every part and material; telling them apart makes a click on one part show only that part's recipe. */
    @Override
    public void registerItemComparators(me.shedaniel.rei.api.common.entry.comparison.ItemComparatorRegistry registry) {
        me.shedaniel.rei.api.common.entry.comparison.EntryComparator<net.minecraft.world.item.ItemStack> comparator =
                (context, stack) -> com.itmecasey.barelytinkered.data.TinkerStacks.readPart(stack)
                        .map(p -> (long) (p.partId() + "|" + p.materialId()).hashCode()).orElse(0L);
        registry.register(comparator, com.itmecasey.barelytinkered.ModContent.item("modular_part"));
        for (var shape : com.itmecasey.barelytinkered.ModContent.partShapeItems()) {
            registry.register(comparator, shape);
        }
    }

    @Override
    public void registerCategories(CategoryRegistry registry) {
        ViewerData.reset();
        for (ViewerData.Kind kind : ViewerData.Kind.values()) {
            if (!ViewerData.hasPages(kind)) {
                continue;
            }
            registry.add(new Category(kind));
            registry.configure(id(kind), config -> config.addWorkstations(EntryStacks.of(kind.stationStack())));
        }
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        for (ViewerData.Page page : ViewerData.all()) {
            registry.add(new PageDisplay(page));
        }
    }

    /** One page as REI sees it. */
    static final class PageDisplay extends BasicDisplay {

        private final ViewerData.Page page;

        PageDisplay(ViewerData.Page page) {
            super(inputs(page), outputs(page), Optional.of(ViewerData.id(page.kind().path() + "/" + page.id())));
            this.page = page;
        }

        ViewerData.Page page() {
            return page;
        }

        private static List<EntryIngredient> inputs(ViewerData.Page page) {
            List<EntryIngredient> inputs = new ArrayList<>();
            for (var slot : page.inputs()) {
                inputs.add(EntryIngredients.ofItemStacks(slot));
            }
            return inputs;
        }

        private static List<EntryIngredient> outputs(ViewerData.Page page) {
            List<EntryIngredient> outputs = new ArrayList<>();
            for (var out : page.outputs()) {
                outputs.add(EntryIngredients.of(out));
            }
            return outputs;
        }

        @Override
        public CategoryIdentifier<?> getCategoryIdentifier() {
            return id(page.kind());
        }

    }

    private static final class Category implements DisplayCategory<PageDisplay> {
        private final ViewerData.Kind kind;
        private final ViewerLayout layout;

        Category(ViewerData.Kind kind) {
            this.kind = kind;
            this.layout = ViewerLayout.of(kind);
        }

        @Override
        public CategoryIdentifier<? extends PageDisplay> getCategoryIdentifier() {
            return id(kind);
        }

        @Override
        public Component getTitle() {
            return kind.title();
        }

        @Override
        public Renderer getIcon() {
            return EntryStacks.of(kind.stationStack());
        }

        @Override
        public int getDisplayHeight() {
            return layout.height + 8;
        }

        @Override
        public int getDisplayWidth(PageDisplay display) {
            return layout.width + 8;
        }

        @Override
        public List<Widget> setupDisplay(PageDisplay display, Rectangle bounds) {
            List<Widget> widgets = new ArrayList<>();
            widgets.add(Widgets.createRecipeBase(bounds));
            int ox = bounds.x + 4;
            int oy = bounds.y + 4;
            List<EntryIngredient> inputs = display.getInputEntries();
            for (int i = 0; i < layout.inputs; i++) {
                if (i < inputs.size()) {
                    widgets.add(Widgets.createSlot(new Point(ox + layout.inputX(i), oy + layout.inputY(i))).entries(inputs.get(i)).markInput());
                } else if (layout.ring) {
                    widgets.add(Widgets.createSlot(new Point(ox + layout.inputX(i), oy + layout.inputY(i))));
                }
            }
            widgets.add(Widgets.createArrow(new Point(ox + layout.arrowX(), oy + layout.outputY())));
            widgets.add(Widgets.createSlot(new Point(ox + layout.outputX(), oy + layout.outputY())).entries(display.getOutputEntries().get(0)).markOutput());
            Component note = display.page().note();
            if (!note.getString().isEmpty()) {
                widgets.add(Widgets.createLabel(new Point(ox + layout.width / 2, oy + layout.noteY()), note).centered().noShadow().color(0xFF606060));
            }
            return widgets;
        }
    }
}
