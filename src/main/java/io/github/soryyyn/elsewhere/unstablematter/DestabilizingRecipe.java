package io.github.soryyyn.elsewhere.unstablematter;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zurrtum.create.content.processing.recipe.ProcessingOutput;
import com.zurrtum.create.foundation.recipe.CreateSingleStackRollableRecipe;
import io.github.soryyyn.elsewhere.registry.ElsewhereRecipes;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

/** What an item turns into in a fan's stream that went through Unstable Matter, each result with its chance. */
public record DestabilizingRecipe(List<ProcessingOutput> results, Ingredient ingredient) implements CreateSingleStackRollableRecipe {
    private static final int MOST_RESULTS = 12;
    private static final MapCodec<DestabilizingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        ProcessingOutput.CODEC.listOf(1, MOST_RESULTS).fieldOf("results").forGetter(DestabilizingRecipe::results),
        Ingredient.CODEC.fieldOf("ingredient").forGetter(DestabilizingRecipe::ingredient)
    ).apply(instance, DestabilizingRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, DestabilizingRecipe> STREAM_CODEC = StreamCodec.composite(
        ProcessingOutput.STREAM_CODEC.apply(ByteBufCodecs.list()), DestabilizingRecipe::results,
        Ingredient.CONTENTS_STREAM_CODEC, DestabilizingRecipe::ingredient,
        DestabilizingRecipe::new);
    public static final RecipeSerializer<DestabilizingRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

    @Override
    public RecipeSerializer<DestabilizingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<DestabilizingRecipe> getType() {
        return ElsewhereRecipes.DESTABILIZING;
    }
}
