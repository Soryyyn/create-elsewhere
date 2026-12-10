package io.github.soryyyn.sticky.detonation;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zurrtum.create.content.processing.recipe.ProcessingOutput;
import com.zurrtum.create.foundation.recipe.CreateSingleStackRollableRecipe;
import io.github.soryyyn.sticky.registry.StickyRecipes;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * What a Detonation Chamber's blast makes of one item of its batch, written like Create's own processing recipes:
 * {@code {"type": "create_sticky:detonating", "ingredient": ..., "results": [{"id": ..., "count": ..., "chance": ...}]}}.
 * A blast does the whole stack at once.
 */
public record DetonatingRecipe(List<ProcessingOutput> results, Ingredient ingredient)
    implements CreateSingleStackRollableRecipe {
    public static final MapCodec<DetonatingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        ProcessingOutput.CODEC.listOf(1, 12).fieldOf("results").forGetter(DetonatingRecipe::results),
        Ingredient.CODEC.fieldOf("ingredient").forGetter(DetonatingRecipe::ingredient)
    ).apply(instance, DetonatingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, DetonatingRecipe> STREAM_CODEC = StreamCodec.composite(
        ProcessingOutput.STREAM_CODEC.apply(ByteBufCodecs.list()), DetonatingRecipe::results,
        Ingredient.CONTENTS_STREAM_CODEC, DetonatingRecipe::ingredient,
        DetonatingRecipe::new);
    public static final RecipeSerializer<DetonatingRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    @Override
    public RecipeSerializer<DetonatingRecipe> getSerializer() {
        return StickyRecipes.DETONATING_SERIALIZER;
    }

    @Override
    public RecipeType<DetonatingRecipe> getType() {
        return StickyRecipes.DETONATING;
    }
}
