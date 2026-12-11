package io.github.soryyyn.sticky.client.compat.jei;

import com.zurrtum.create.AllItems;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.honey.StickyFluids;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * JEI pages for what Create's own don't cover: bulk waxing (a fan through Molten Wax) and cloning. JEI finds
 * this through the {@code jei_mod_plugin} entrypoint, so nothing here loads without JEI.
 */
@JeiPlugin
public class StickyJeiPlugin implements IModPlugin {
    private static @Nullable IJeiRuntime runtime;

    @Override
    public Identifier getPluginUid() {
        return CreateSticky.asResource("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new BulkWaxingCategory(), new CloningCategory());
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(BulkWaxingCategory.TYPE, BulkWaxingCategory.recipes());
        registration.addRecipes(CloningCategory.TYPE, CloningCategory.recipes());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(BulkWaxingCategory.TYPE, AllItems.ENCASED_FAN,
            StickyFluids.MOLTEN_WAX_BUCKET);
        registration.addCraftingStation(CloningCategory.TYPE, StickyItems.CLONING_CHAMBER);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime available) {
        runtime = available;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }

    /** For the game tests: how many pages a category of ours has, -1 before JEI is ready. */
    public static long pages(String category) {
        return runtime == null ? -1 : runtime.getRecipeManager().createRecipeLookup(type(category)).get().count();
    }

    /** For the game tests: opens a category of ours. Whether JEI was ready. */
    public static boolean show(String category) {
        if (runtime == null)
            return false;
        runtime.getGuiRuntime().getRecipesGui().showTypes(List.of(type(category)));
        return true;
    }

    /** For the game tests: opens the recipes that make an item. Whether JEI was ready. */
    public static boolean showRecipesOf(Item item) {
        if (runtime == null)
            return false;
        runtime.getGuiRuntime().getRecipesGui().show(runtime.getJeiHelpers().getFocusFactory()
            .createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, new ItemStack(item)));
        return true;
    }

    private static IRecipeType<?> type(String category) {
        return category.equals("cloning") ? CloningCategory.TYPE : BulkWaxingCategory.TYPE;
    }
}
