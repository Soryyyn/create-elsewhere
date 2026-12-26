package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.machine.DestabilizingRecipe;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeType;

/** The kinds of recipes our own machines take. */
public final class ElsewhereRecipes {
    private static final Identifier DESTABILIZING_ID = CreateElsewhere.asResource("destabilizing");
    public static final RecipeType<DestabilizingRecipe> DESTABILIZING = Registry.register(BuiltInRegistries.RECIPE_TYPE, DESTABILIZING_ID,
        new RecipeType<DestabilizingRecipe>() {
            @Override
            public String toString() {
                return DESTABILIZING_ID.toString();
            }
        });

    private ElsewhereRecipes() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, DESTABILIZING_ID, DestabilizingRecipe.SERIALIZER);
        RecipeSynchronization.synchronizeRecipeSerializer(DestabilizingRecipe.SERIALIZER);
    }
}
