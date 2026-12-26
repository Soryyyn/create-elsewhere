package io.github.soryyyn.elsewhere.depths.pressure.machine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zurrtum.create.content.processing.basin.BasinInput;
import com.zurrtum.create.content.processing.basin.BasinRecipe;
import com.zurrtum.create.content.processing.recipe.ProcessingOutput;
import com.zurrtum.create.content.processing.recipe.SizedIngredient;
import com.zurrtum.create.foundation.blockEntity.behaviour.filtering.ServerFilteringBehaviour;
import com.zurrtum.create.foundation.fluid.FluidIngredient;
import com.zurrtum.create.foundation.recipe.TimedRecipe;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.registry.ElsewhereRecipes;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/** What a Destabilizer pulls apart in the Basin under it, at 10 VU: items into fluids, other items or both. {@code time} is one whole stroke of it. */
public record DestabilizingRecipe(int time, List<ProcessingOutput> results, List<FluidStack> fluidResults, List<SizedIngredient> ingredients)
    implements BasinRecipe, TimedRecipe {
    private static final int MOST_INGREDIENTS = 9, MOST_RESULTS = 4, MOST_FLUID_RESULTS = 2;
    private static final MapCodec<DestabilizingRecipe> CODEC = RecordCodecBuilder.<DestabilizingRecipe>mapCodec(instance -> instance.group(
        Codec.INT.optionalFieldOf("processing_time", 100).forGetter(DestabilizingRecipe::time),
        ProcessingOutput.CODEC.listOf(1, MOST_RESULTS).optionalFieldOf("results", List.of()).forGetter(DestabilizingRecipe::results),
        FluidStack.CODEC.listOf(1, MOST_FLUID_RESULTS).optionalFieldOf("fluid_results", List.of()).forGetter(DestabilizingRecipe::fluidResults),
        SizedIngredient.LIST_CODEC.fieldOf("ingredients").forGetter(DestabilizingRecipe::ingredients)
    ).apply(instance, DestabilizingRecipe::new)).validate(recipe -> {
        if (recipe.ingredients.isEmpty() || recipe.ingredients.size() > MOST_INGREDIENTS)
            return DataResult.error(() -> "A destabilizing recipe takes 1 to " + MOST_INGREDIENTS + " ingredients, not " + recipe.ingredients.size());
        return recipe.results.isEmpty() && recipe.fluidResults.isEmpty() ? DataResult.error(() -> "A destabilizing recipe has no result") : DataResult.success(recipe);
    });
    private static final StreamCodec<RegistryFriendlyByteBuf, DestabilizingRecipe> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.INT, DestabilizingRecipe::time,
        ProcessingOutput.STREAM_CODEC.apply(ByteBufCodecs.list()), DestabilizingRecipe::results,
        FluidStack.PACKET_CODEC.apply(ByteBufCodecs.list()), DestabilizingRecipe::fluidResults,
        SizedIngredient.PACKET_CODEC.apply(ByteBufCodecs.list()), DestabilizingRecipe::ingredients,
        DestabilizingRecipe::new);
    public static final RecipeSerializer<DestabilizingRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

    @Override
    public List<FluidIngredient> fluidIngredients() {
        return List.of();
    }

    @Override
    public int getIngredientSize() {
        return ingredients.size();
    }

    @Override
    public boolean matches(BasinInput input, Level level) {
        if (input.filter() == null || !wanted(input.filter()))
            return false;
        List<ItemStack> items = BasinRecipe.tryCraft(input, ingredients);
        if (items == null)
            return false;
        ProcessingOutput.rollOutput(input.random(), results, items::add);
        return input.acceptOutputs(items, fluidResults, true);
    }

    @Override
    public boolean apply(BasinInput input) {
        Deque<Runnable> changes = new ArrayDeque<>();
        List<ItemStack> items = BasinRecipe.prepareCraft(input, ingredients, changes);
        if (items == null)
            return false;
        ProcessingOutput.rollOutput(input.random(), results, items::add);
        if (!input.acceptOutputs(items, fluidResults, true))
            return false;
        changes.forEach(Runnable::run);
        return input.acceptOutputs(items, fluidResults, false);
    }

    public boolean makes(Fluid fluid) {
        return fluidResults.stream().anyMatch(result -> result.getFluid() == fluid);
    }

    /** As Create's Basin recipes, by the first result only. */
    private boolean wanted(ServerFilteringBehaviour filter) {
        return results.isEmpty() ? filter.test(fluidResults.getFirst()) : filter.test(results.getFirst().create());
    }

    @Override
    public RecipeSerializer<DestabilizingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<DestabilizingRecipe> getType() {
        return ElsewhereRecipes.DESTABILIZING;
    }
}
