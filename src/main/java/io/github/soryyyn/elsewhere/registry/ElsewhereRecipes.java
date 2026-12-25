package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.machine.DecompressingRecipe;
import io.github.soryyyn.elsewhere.unstablematter.DestabilizingRecipe;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

/** The kinds of recipes our own machines take. */
public final class ElsewhereRecipes {
    public static final RecipeType<DecompressingRecipe> DECOMPRESSING = type("decompressing");
    public static final RecipeType<DestabilizingRecipe> DESTABILIZING = type("destabilizing");

    private ElsewhereRecipes() {
    }

    public static void register() {
        serializer("decompressing", DecompressingRecipe.SERIALIZER);
        serializer("destabilizing", DestabilizingRecipe.SERIALIZER);
    }

    private static <T extends Recipe<?>> RecipeType<T> type(String name) {
        Identifier id = CreateElsewhere.asResource(name);
        return Registry.register(BuiltInRegistries.RECIPE_TYPE, id, new RecipeType<T>() {
            @Override
            public String toString() {
                return id.toString();
            }
        });
    }

    /** Clients get these recipes too, for JEI. */
    private static void serializer(String name, RecipeSerializer<?> serializer) {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, CreateElsewhere.asResource(name), serializer);
        RecipeSynchronization.synchronizeRecipeSerializer(serializer);
    }
}
