package io.github.soryyyn.elsewhere.client.compat.jei;

import com.zurrtum.create.client.compat.jei.CreateCategory;
import com.zurrtum.create.client.compat.jei.renderer.TwoIconRenderer;
import com.zurrtum.create.client.foundation.gui.AllGuiTextures;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.gloam.GloamTank;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.unmaker.Unmaking;
import java.util.Comparator;
import java.util.List;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.common.Internal;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The Unmaker, one page an item it takes apart: the item and Gloam go in, its parts come out. */
public class UnmakingCategory extends CreateCategory<UnmakingCategory.Unmade> {
    public static final IRecipeType<Unmade> TYPE = IRecipeType.create(CreateElsewhere.asResource("unmaking"), Unmade.class);
    private static final long COST = (long) GloamTank.MB * ElsewhereConfig.UNMAKER_MB;
    private static final int IN_A_ROW = 3;

    public record Unmade(Item item, List<ItemStack> parts) {
    }

    static List<Unmade> recipes() {
        return Unmaking.of(Internal.getClientSyncedRecipes().values(), Minecraft.getInstance().level.registryAccess()).all()
            .entrySet().stream().map(entry -> new Unmade(entry.getKey(), entry.getValue()))
            .sorted(Comparator.comparingInt(unmade -> BuiltInRegistries.ITEM.getId(unmade.item()))).toList();
    }

    @Override
    public IRecipeType<Unmade> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("create_elsewhere.recipe.unmaking");
    }

    @Override
    public IDrawable getIcon() {
        return new TwoIconRenderer(ElsewhereItems.UNMAKER, Items.IRON_INGOT);
    }

    @Override
    public int getHeight() {
        return 62;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Unmade unmade, IFocusGroup focuses) {
        builder.addInputSlot(9, 12).setBackground(SLOT, -1, -1).add(new ItemStack(unmade.item()));
        builder.addInputSlot(9, 34).setBackground(SLOT, -1, -1).setFluidRenderer(COST, false, 16, 16)
            .add(ElsewhereFluids.GLOAM, COST);
        builder.addSlot(RecipeIngredientRole.CRAFTING_STATION, 80, 23).setBackground(SLOT, -1, -1).add(ElsewhereItems.UNMAKER);
        int rows = (unmade.parts().size() + IN_A_ROW - 1) / IN_A_ROW;
        for (int i = 0; i < unmade.parts().size(); i++)
            builder.addOutputSlot(116 + i % IN_A_ROW * 19, 32 - rows * 19 / 2 + i / IN_A_ROW * 19).setBackground(SLOT, -1, -1)
                .add(unmade.parts().get(i));
    }

    @Override
    public void draw(Unmade unmade, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        AllGuiTextures.JEI_ARROW.render(graphics, 32, 27);
    }
}
