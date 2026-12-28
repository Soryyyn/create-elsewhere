package io.github.soryyyn.elsewhere.client.compat.jei;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.client.compat.jei.JeiClientPlugin;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.helpers.IPlatformFluidHelper;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

/**
 * JEI pages for what Create's own don't cover: cloning and destabilizing. JEI finds this through the {@code jei_mod_plugin}
 * entrypoint, so nothing here loads without JEI.
 */
@JeiPlugin
public class ElsewhereJeiPlugin implements IModPlugin {
    private static @Nullable IJeiRuntime runtime;

    @Override
    public Identifier getPluginUid() {
        return CreateElsewhere.asResource("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new CloningCategory(), new DestabilizingCategory());
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(CloningCategory.TYPE, CloningCategory.recipes());
        registration.addRecipes(DestabilizingCategory.TYPE, DestabilizingCategory.recipes());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(CloningCategory.TYPE, ElsewhereItems.CLONING_CHAMBER);
        registration.addCraftingStation(DestabilizingCategory.TYPE, PressureMachines.DESTABILIZER, AllItems.BASIN);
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

    /** For the game tests: opens the recipes {@code item} goes into. How many of them are mixed, -1 before JEI is ready. */
    public static long showMixing(Item item) {
        if (runtime == null)
            return -1;
        IFocus<ItemStack> focus = runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.INPUT,
            VanillaTypes.ITEM_STACK, new ItemStack(item));
        runtime.getGuiRuntime().getRecipesGui().show(focus);
        return runtime.getRecipeManager().createRecipeLookup(JeiClientPlugin.MIXING).limitFocus(List.of(focus)).get()
            .count();
    }

    /** For the game tests: opens the recipes of a kind that give {@code item}. How many there are, -1 before JEI is ready. */
    public static int showMaking(Item item, String kind) {
        if (runtime == null)
            return -1;
        return showMaking(runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, new ItemStack(item)), kind);
    }

    /** For the game tests: the same for a fluid. */
    public static int showMaking(Fluid fluid, String kind) {
        return runtime == null ? -1 : showMaking(making(runtime.getJeiHelpers().getPlatformFluidHelper(), fluid), kind);
    }

    private static <T> IFocus<T> making(IPlatformFluidHelper<T> fluids, Fluid fluid) {
        return runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, fluids.getFluidIngredientType(),
            fluids.create(fluid.builtInRegistryHolder(), fluids.bucketVolume()));
    }

    private static int showMaking(IFocus<?> focus, String kind) {
        return runtime.getRecipeManager().createRecipeCategoryLookup().limitFocus(List.of(focus)).get()
            .filter(category -> category.getRecipeType().getUid().toString().equals(kind)).findFirst()
            .map(category -> show(category, focus)).orElse(0);
    }

    private static <T> int show(IRecipeCategory<T> category, IFocus<?> focus) {
        List<T> recipes = runtime.getRecipeManager().createRecipeLookup(category.getRecipeType()).limitFocus(List.of(focus)).get().toList();
        runtime.getGuiRuntime().getRecipesGui().showRecipes(category, recipes, List.of(focus));
        return recipes.size();
    }

    private static IRecipeType<?> type(String category) {
        return category.equals("destabilizing") ? DestabilizingCategory.TYPE : CloningCategory.TYPE;
    }
}
