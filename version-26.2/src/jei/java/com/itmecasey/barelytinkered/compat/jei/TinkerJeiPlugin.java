package com.itmecasey.barelytinkered.compat.jei;

import com.itmecasey.barelytinkered.compat.ViewerData;
import com.itmecasey.barelytinkered.compat.ViewerLayout;
import java.util.EnumMap;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** JEI support: one page type each for the stations, alloys and augments, built from the same data as the BEI and REI pages. */
@JeiPlugin
public class TinkerJeiPlugin implements IModPlugin {
    private static final Identifier UID = ViewerData.id("jei");
    private static final Map<ViewerData.Kind, IRecipeType<ViewerData.Page>> TYPES = new EnumMap<>(ViewerData.Kind.class);

    static {
        for (ViewerData.Kind kind : ViewerData.Kind.values()) {
            TYPES.put(kind, IRecipeType.create(ViewerData.id(kind.path()), ViewerData.Page.class));
        }
    }

    private static mezz.jei.api.runtime.IJeiRuntime runtime;

    @Override
    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
        var legacy = com.itmecasey.barelytinkered.ModContent.legacyItems().stream()
                .map(net.minecraft.world.item.ItemStack::new).toList();
        if (!legacy.isEmpty()) {
            jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(mezz.jei.api.constants.VanillaTypes.ITEM_STACK, legacy);
        }
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }

    /** A part item is one item for every part and material; telling them apart makes a click on one part show only that part's recipe. */
    @Override
    public void registerItemSubtypes(mezz.jei.api.registration.ISubtypeRegistration registration) {
        var interpreter = new mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter<net.minecraft.world.item.ItemStack>() {
            @Override
            public Object getSubtypeData(net.minecraft.world.item.ItemStack stack, mezz.jei.api.ingredients.subtypes.UidContext context) {
                return com.itmecasey.barelytinkered.data.TinkerStacks.readPart(stack).map(p -> p.partId() + "|" + p.materialId()).orElse(null);
            }
        };
        registration.registerSubtypeInterpreter(com.itmecasey.barelytinkered.ModContent.item("modular_part"), interpreter);
        for (var shape : com.itmecasey.barelytinkered.ModContent.partShapeItems()) {
            registration.registerSubtypeInterpreter(shape, interpreter);
        }
    }

    /** Dev tour hook: how many of this mod's recipe pages JEI finds for a clicked stack (what the player sees after a click). -1 when JEI is not ready. */
    public static int recipePagesFor(net.minecraft.world.item.ItemStack stack) {
        if (runtime == null) {
            return -1;
        }
        var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                mezz.jei.api.constants.VanillaTypes.ITEM_STACK, stack);
        int total = 0;
        for (IRecipeType<ViewerData.Page> type : TYPES.values()) {
            total += runtime.getRecipeManager().createRecipeLookup(type).limitFocus(java.util.List.of(focus)).get().toList().size();
        }
        return total;
    }

    /** Dev tour hook: opens JEI's recipe screen on one of this mod's page types, by page path. Returns false when JEI is not ready. */
    public static boolean show(String path) {
        if (runtime == null) {
            return false;
        }
        for (ViewerData.Kind kind : ViewerData.Kind.values()) {
            if (kind.path().equals(path)) {
                runtime.getRecipesGui().showTypes(java.util.List.of(TYPES.get(kind)));
                return true;
            }
        }
        return false;
    }

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        ViewerData.reset();
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        for (ViewerData.Kind kind : ViewerData.Kind.values()) {
            if (ViewerData.hasPages(kind)) {
                registration.addRecipeCategories(new Category(kind, gui));
            }
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (ViewerData.Kind kind : ViewerData.Kind.values()) {
            if (ViewerData.hasPages(kind)) {
                registration.addRecipes(TYPES.get(kind), ViewerData.pages(kind));
            }
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (ViewerData.Kind kind : ViewerData.Kind.values()) {
            if (ViewerData.hasPages(kind)) {
                registration.addCraftingStation(TYPES.get(kind), kind.stationStack().getItem());
            }
        }
    }

    private static final class Category implements IRecipeCategory<ViewerData.Page> {
        private final ViewerData.Kind kind;
        private final ViewerLayout layout;
        private final IDrawable icon;

        Category(ViewerData.Kind kind, IGuiHelper gui) {
            this.kind = kind;
            this.layout = ViewerLayout.of(kind);
            this.icon = gui.createDrawableItemLike(kind.stationStack().getItem());
        }

        @Override
        public IRecipeType<ViewerData.Page> getRecipeType() {
            return TYPES.get(kind);
        }

        @Override
        public Component getTitle() {
            return kind.title();
        }

        @Override
        public int getWidth() {
            return layout.width;
        }

        @Override
        public int getHeight() {
            return layout.height;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, ViewerData.Page page, IFocusGroup focuses) {
            for (int i = 0; i < layout.inputs; i++) {
                if (i < page.inputs().size()) {
                    builder.addInputSlot(layout.inputX(i) + 1, layout.inputY(i) + 1).setStandardSlotBackground().addItemStacks(page.inputs().get(i));
                } else if (layout.ring) {
                    builder.addInputSlot(layout.inputX(i) + 1, layout.inputY(i) + 1).setStandardSlotBackground();
                }
            }
            builder.addOutputSlot(layout.outputX() + 1, layout.outputY() + 1).setStandardSlotBackground().add(page.outputs().get(0));
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, ViewerData.Page page, IFocusGroup focuses) {
            builder.addRecipeArrowWidget().setPosition(layout.arrowX(), layout.outputY());
            if (!page.note().getString().isEmpty()) {
                builder.addText(page.note(), layout.width - 2 * ViewerLayout.PAD, ViewerLayout.NOTE_HEIGHT)
                        .setPosition(ViewerLayout.PAD, layout.noteY()).setTextAlignment(mezz.jei.api.gui.placement.HorizontalAlignment.CENTER).setColor(0xFF808080);
            }
        }

        @Override
        public Identifier getIdentifier(ViewerData.Page page) {
            return ViewerData.id(kind.path() + "/" + page.id());
        }
    }
}
