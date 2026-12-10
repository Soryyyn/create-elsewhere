package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.detonation.DetonatingRecipe;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

/** The mod's recipe types: what a Detonation Chamber's blast makes of its batch. */
public final class StickyRecipes {
    public static final RecipeType<DetonatingRecipe> DETONATING = type("detonating");
    public static final RecipeSerializer<DetonatingRecipe> DETONATING_SERIALIZER = Registry.register(
        BuiltInRegistries.RECIPE_SERIALIZER, CreateSticky.asResource("detonating"), DetonatingRecipe.SERIALIZER);

    private StickyRecipes() {
    }

    public static void register() {
    }

    private static <T extends net.minecraft.world.item.crafting.Recipe<?>> RecipeType<T> type(String name) {
        Identifier id = CreateSticky.asResource(name);
        return Registry.register(BuiltInRegistries.RECIPE_TYPE, id, new RecipeType<T>() {
            @Override
            public String toString() {
                return id.toString();
            }
        });
    }
}
