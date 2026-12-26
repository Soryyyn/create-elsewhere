package io.github.soryyyn.elsewhere.client.compat.jei;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.client.compat.jei.category.BasinCategory;
import com.zurrtum.create.client.compat.jei.renderer.TwoIconRenderer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.gui.MachinePicture;
import io.github.soryyyn.elsewhere.client.gui.MachinePicture.Machine;
import io.github.soryyyn.elsewhere.depths.pressure.machine.DestabilizingRecipe;
import io.github.soryyyn.elsewhere.registry.ElsewhereRecipes;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.List;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.joml.Matrix3x2f;

/** What a Destabilizer pulls apart in a Basin, laid out like Create's mixing. */
class DestabilizingCategory extends BasinCategory<DestabilizingRecipe> {
    static final IRecipeType<RecipeHolder<DestabilizingRecipe>> TYPE = type();
    private static final int TOP = 51;

    @SuppressWarnings("unchecked")
    private static IRecipeType<RecipeHolder<DestabilizingRecipe>> type() {
        return (IRecipeType<RecipeHolder<DestabilizingRecipe>>) (IRecipeType<?>) IRecipeType.create(CreateElsewhere.asResource("destabilizing"),
            RecipeHolder.class);
    }

    static List<RecipeHolder<DestabilizingRecipe>> recipes() {
        return List.copyOf(Minecraft.getInstance().level.recipeAccess().getSynchronizedRecipes().getAllOfType(ElsewhereRecipes.DESTABILIZING));
    }

    @Override
    public IRecipeType<RecipeHolder<DestabilizingRecipe>> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("create_elsewhere.recipe.destabilizing");
    }

    @Override
    public IDrawable getIcon() {
        return new TwoIconRenderer(PressureMachines.DESTABILIZER.asItem(), AllItems.BASIN);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<DestabilizingRecipe> entry, IFocusGroup focuses) {
        addIngredientSlots(builder, entry.value());
        int items = entry.value().results().size(), results = results(entry.value());
        addResultSlots(builder, entry.value().results(), 0, results - 1, TOP, results % 2 != 0);
        addFluidResultSlots(builder, entry.value().fluidResults(), items, results - 1, TOP, results % 2 != 0);
    }

    @Override
    public void draw(RecipeHolder<DestabilizingRecipe> entry, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        drawBackground(entry.value(), graphics, results(entry.value()));
        graphics.guiRenderState.addPicturesInPictureState(new MachinePicture(new Matrix3x2f(graphics.pose()), Machine.DESTABILIZER, 91, -5));
    }

    private static int results(DestabilizingRecipe recipe) {
        return recipe.results().size() + recipe.fluidResults().size();
    }
}
