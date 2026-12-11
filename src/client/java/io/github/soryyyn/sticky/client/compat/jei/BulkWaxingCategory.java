package io.github.soryyyn.sticky.client.compat.jei;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.client.compat.jei.CreateCategory;
import com.zurrtum.create.client.compat.jei.renderer.TwoIconRenderer;
import com.zurrtum.create.client.foundation.gui.AllGuiTextures;
import com.zurrtum.create.client.foundation.gui.render.FanRenderState;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.honey.BulkWaxing;
import java.util.List;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.joml.Matrix3x2f;

/** Bulk waxing as Create shows its fan processing: the fan blowing through a honeycomb block onto the item. */
public class BulkWaxingCategory extends CreateCategory<BulkWaxingCategory.Waxing> {
    public static final IRecipeType<Waxing> TYPE = IRecipeType.create(CreateSticky.asResource("bulk_waxing"),
        Waxing.class);

    /** One item and what waxing makes of it. */
    public record Waxing(Item input, Item output) {
    }

    public static List<Waxing> recipes() {
        return BulkWaxing.recipes().entrySet().stream().map(entry -> new Waxing(entry.getKey(), entry.getValue()))
            .toList();
    }

    @Override
    public IRecipeType<Waxing> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("create_sticky.recipe.bulk_waxing");
    }

    @Override
    public IDrawable getIcon() {
        return new TwoIconRenderer(AllItems.PROPELLER, Items.HONEYCOMB_BLOCK);
    }

    @Override
    public int getHeight() {
        return 72;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Waxing waxing, IFocusGroup focuses) {
        builder.addInputSlot(21, 48).setBackground(SLOT, -1, -1).add(waxing.input());
        builder.addOutputSlot(141, 48).setBackground(SLOT, -1, -1).add(waxing.output());
    }

    @Override
    public void draw(Waxing waxing, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX,
        double mouseY) {
        AllGuiTextures.JEI_SHADOW.render(graphics, 46, 27);
        AllGuiTextures.JEI_LIGHT.render(graphics, 65, 39);
        AllGuiTextures.JEI_LONG_ARROW.render(graphics, 54, 51);
        graphics.guiRenderState.addPicturesInPictureState(new FanRenderState(new Matrix3x2f(graphics.pose()), 56, 4,
            Blocks.HONEYCOMB_BLOCK.defaultBlockState()));
    }
}
