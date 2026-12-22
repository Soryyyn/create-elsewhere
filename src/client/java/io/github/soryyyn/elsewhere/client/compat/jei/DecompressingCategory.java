package io.github.soryyyn.elsewhere.client.compat.jei;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.client.compat.jei.category.BasinCategory;
import com.zurrtum.create.client.compat.jei.renderer.TwoIconRenderer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.machine.DecompressingRecipe;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ItemLike;

/** What a Decompressor pulls apart in a Basin, laid out like Create's mixing. */
class DecompressingCategory extends BasinCategory<DecompressingRecipe> {
    static final IRecipeType<RecipeHolder<DecompressingRecipe>> TYPE = type();
    private static final int TOP = 51;

    @SuppressWarnings("unchecked")
    private static IRecipeType<RecipeHolder<DecompressingRecipe>> type() {
        return (IRecipeType<RecipeHolder<DecompressingRecipe>>) (IRecipeType<?>) IRecipeType.create(CreateElsewhere.asResource("decompressing"),
            RecipeHolder.class);
    }

    static List<RecipeHolder<DecompressingRecipe>> recipes() {
        return List.copyOf(Minecraft.getInstance().level.recipeAccess().getSynchronizedRecipes().getAllOfType(ElsewhereRecipes.DECOMPRESSING));
    }

    @Override
    public IRecipeType<RecipeHolder<DecompressingRecipe>> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("create_elsewhere.recipe.decompressing");
    }

    @Override
    public IDrawable getIcon() {
        return new TwoIconRenderer(PressureMachines.DECOMPRESSOR.asItem(), AllItems.BASIN);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<DecompressingRecipe> entry, IFocusGroup focuses) {
        addIngredientSlots(builder, entry.value());
        int results = entry.value().fluidResults().size();
        addFluidResultSlots(builder, entry.value().fluidResults(), 0, results - 1, TOP, results % 2 != 0);
    }

    @Override
    public void draw(RecipeHolder<DecompressingRecipe> entry, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        drawBackground(entry.value(), graphics, entry.value().fluidResults().size());
        block(graphics, AllItems.BASIN, 46);
        block(graphics, PressureMachines.DECOMPRESSOR, 2);
    }

    /** A block of the machine, twice as big as in a slot. */
    private static void block(GuiGraphicsExtractor graphics, ItemLike block, int y) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(75, y);
        graphics.pose().scale(2, 2);
        graphics.fakeItem(new ItemStack(block), 0, 0);
        graphics.pose().popMatrix();
    }
}
