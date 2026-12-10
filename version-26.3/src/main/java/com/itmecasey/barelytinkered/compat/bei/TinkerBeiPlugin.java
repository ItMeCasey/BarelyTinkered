package com.itmecasey.barelytinkered.compat.bei;

import com.itmecasey.barelytinkered.compat.ViewerData;
import com.itmecasey.barelytinkered.compat.ViewerLayout;
import com.itmecasey.bei.api.BeiPlugin;
import com.itmecasey.bei.api.CardPainter;
import com.itmecasey.bei.api.CustomRecipe;
import com.itmecasey.bei.api.IBeiPlugin;
import com.itmecasey.bei.api.ICategoryRegistration;
import com.itmecasey.bei.api.IRecipeRegistration;
import com.itmecasey.bei.api.RecipeCategory;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * Barely Enough Items support: one card category each for the Forging Anvil, Sewing Machine, Part Bench, Assembly Table, alloys and
 * augments, built from {@link ViewerData}, the same rules the game runs. BEI finds this class by its annotation, so it is only loaded
 * when BEI is installed.
 */
@BeiPlugin
public class TinkerBeiPlugin implements IBeiPlugin {
    private final Map<ViewerData.Kind, RecipeCategory> categories = new EnumMap<>(ViewerData.Kind.class);

    @Override
    public void registerCategories(ICategoryRegistration registration) {
        ViewerData.reset();
        for (ViewerData.Kind kind : ViewerData.Kind.values()) {
            if (!ViewerData.hasPages(kind)) {
                continue;
            }
            ViewerLayout layout = ViewerLayout.of(kind);
            RecipeCategory.Builder builder = RecipeCategory.builder(ViewerData.id(kind.path()))
                    .title(Component.empty())
                    .station(kind.stationStack())
                    .size(layout.width, layout.height);
            for (int i = 0; i < layout.inputs; i++) {
                builder.input(layout.inputX(i) + 1, layout.inputY(i) + 1);
            }
            builder.output(layout.outputX() + 1, layout.outputY() + 1);
            RecipeCategory category = builder.painter(new Painter(layout)).build();
            categories.put(kind, category);
            registration.register(category);
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (ViewerData.Page page : ViewerData.all()) {
            RecipeCategory category = categories.get(page.kind());
            if (category == null) {
                continue;
            }
            CustomRecipe.Builder builder = CustomRecipe.builder().id("barelytinkered:" + page.kind().path() + "/" + page.id());
            page.inputs().forEach(builder::input);
            page.outputs().forEach(builder::output);
            registration.add(category, builder.data(page).build());
        }
    }

    private record Painter(ViewerLayout layout) implements CardPainter {
        @Override
        public void paint(GuiGraphicsExtractor g, CustomRecipe recipe, int mouseX, int mouseY) {
            int x = layout.arrowX();
            int y = layout.outputY() + 8;
            g.fill(x, y, x + ViewerLayout.ARROW - 6, y + 2, 0xFF8B8B8B);
            g.fill(x + ViewerLayout.ARROW - 6, y - 3, x + ViewerLayout.ARROW - 4, y + 5, 0xFF8B8B8B);
            if (recipe.data() instanceof ViewerData.Page page && !page.note().getString().isEmpty()) {
                g.text(Minecraft.getInstance().font, page.note(), (layout.width - Minecraft.getInstance().font.width(page.note())) / 2, layout.noteY(), 0xFFA0A0A0, false);
            }
        }

        @Override
        public List<Component> tooltip(CustomRecipe recipe, int mouseX, int mouseY) {
            return List.of();
        }
    }
}
