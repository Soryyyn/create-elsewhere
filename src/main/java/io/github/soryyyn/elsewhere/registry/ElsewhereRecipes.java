package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.machine.DecompressingRecipe;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeType;

/** The kinds of recipes our own machines take. */
public final class ElsewhereRecipes {
    private static final Identifier DECOMPRESSING_ID = CreateElsewhere.asResource("decompressing");
    public static final RecipeType<DecompressingRecipe> DECOMPRESSING = Registry.register(BuiltInRegistries.RECIPE_TYPE, DECOMPRESSING_ID,
        new RecipeType<DecompressingRecipe>() {
            @Override
            public String toString() {
                return DECOMPRESSING_ID.toString();
            }
        });

    private ElsewhereRecipes() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, DECOMPRESSING_ID, DecompressingRecipe.SERIALIZER);
        RecipeSynchronization.synchronizeRecipeSerializer(DecompressingRecipe.SERIALIZER);
    }
}
