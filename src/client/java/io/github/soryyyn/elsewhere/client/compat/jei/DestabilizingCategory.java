package io.github.soryyyn.elsewhere.client.compat.jei;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.client.compat.jei.CreateCategory;
import com.zurrtum.create.client.compat.jei.renderer.TwoIconRenderer;
import com.zurrtum.create.client.foundation.gui.AllGuiTextures;
import com.zurrtum.create.client.foundation.gui.render.FanRenderState;
import com.zurrtum.create.content.processing.recipe.ProcessingOutput;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.registry.ElsewhereRecipes;
import io.github.soryyyn.elsewhere.unstablematter.DestabilizingRecipe;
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

/** What a fan that blows through Unstable Matter turns items into, laid out like Create's haunting. */
class DestabilizingCategory extends CreateCategory<RecipeHolder<DestabilizingRecipe>> {
    static final IRecipeType<RecipeHolder<DestabilizingRecipe>> TYPE = type();
    private static final int ROW = 48, IN = 21, OUT = 141, APART = 19, MOST_IN_A_ROW = 3;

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
        return new TwoIconRenderer(AllItems.PROPELLER, ElsewhereFluids.BUCKET_OF_UNSTABLE_MATTER);
    }

    @Override
    public int getHeight() {
        return 72;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<DestabilizingRecipe> entry, IFocusGroup focuses) {
        List<ProcessingOutput> results = entry.value().results();
        int left = left(results);
        builder.addInputSlot(IN - left * 5, ROW).setBackground(SLOT, -1, -1).add(entry.value().ingredient());
        for (int i = 0; i < results.size(); i++)
            addChanceSlot(builder, OUT - left * 9 + i % MOST_IN_A_ROW * APART, ROW - i / MOST_IN_A_ROW * APART, results.get(i));
    }

    @Override
    public void draw(RecipeHolder<DestabilizingRecipe> entry, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        AllGuiTextures.JEI_SHADOW.render(graphics, 46, 27);
        AllGuiTextures.JEI_SHADOW.render(graphics, 65, 39);
        AllGuiTextures.JEI_LONG_ARROW.render(graphics, 54 - 7 * left(entry.value().results()), 51);
        graphics.guiRenderState.addPicturesInPictureState(new FanRenderState(new Matrix3x2f(graphics.pose()), 56, 4,
            ElsewhereFluids.UNSTABLE_MATTER_BLOCK.defaultBlockState()));
    }

    /** How far everything moves to the left for more than one result. */
    private static int left(List<ProcessingOutput> results) {
        return Math.min(MOST_IN_A_ROW, results.size()) - 1;
    }
}
