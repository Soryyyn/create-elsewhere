package io.github.soryyyn.sticky.detonation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zurrtum.create.content.processing.basin.BasinInput;
import com.zurrtum.create.content.processing.basin.BasinRecipe;
import com.zurrtum.create.content.processing.recipe.HeatCondition;
import com.zurrtum.create.content.processing.recipe.ProcessingOutput;
import com.zurrtum.create.content.processing.recipe.SizedIngredient;
import com.zurrtum.create.foundation.blockEntity.behaviour.filtering.ServerFilteringBehaviour;
import com.zurrtum.create.foundation.fluid.FluidIngredient;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.sticky.registry.StickyRecipes;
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

/**
 * What a blast under a Detonation Hood makes, from what is in the basin: written like Create's mixing, for one go
 * ({@code ingredients}, {@code fluid_ingredients}, {@code results}, {@code fluid_results}, {@code heat_requirement}).
 * One TNT does as many goes as the basin holds, up to {@link DetonationHoodBlockEntity#GOES_PER_BLAST}.
 */
public record DetonatingRecipe(List<ProcessingOutput> results, List<FluidStack> fluidResults, HeatCondition heat,
                               List<FluidIngredient> fluidIngredients, List<SizedIngredient> ingredients)
    implements BasinRecipe {
    public static final MapCodec<DetonatingRecipe> MAP_CODEC = RecordCodecBuilder.<DetonatingRecipe>mapCodec(i -> i.group(
        ProcessingOutput.CODEC.listOf(1, 4).optionalFieldOf("results", List.of()).forGetter(DetonatingRecipe::results),
        FluidStack.CODEC.listOf(1, 2).optionalFieldOf("fluid_results", List.of())
            .forGetter(DetonatingRecipe::fluidResults),
        HeatCondition.CODEC.optionalFieldOf("heat_requirement", HeatCondition.NONE).forGetter(DetonatingRecipe::heat),
        FluidIngredient.CODEC.listOf(1, 2).optionalFieldOf("fluid_ingredients", List.of())
            .forGetter(DetonatingRecipe::fluidIngredients),
        SizedIngredient.LIST_CODEC.optionalFieldOf("ingredients", List.of()).forGetter(DetonatingRecipe::ingredients)
    ).apply(i, DetonatingRecipe::new)).validate(recipe -> {
        if (recipe.results.isEmpty() && recipe.fluidResults.isEmpty())
            return DataResult.error(() -> "A detonating recipe needs a result or a fluid result");
        if (recipe.ingredients.isEmpty() && recipe.fluidIngredients.isEmpty())
            return DataResult.error(() -> "A detonating recipe needs an ingredient or a fluid ingredient");
        if (recipe.ingredients.size() > 9)
            return DataResult.error(() -> "A detonating recipe takes at most 9 ingredients");
        return DataResult.success(recipe);
    });
    public static final StreamCodec<RegistryFriendlyByteBuf, DetonatingRecipe> STREAM_CODEC = StreamCodec.composite(
        ProcessingOutput.STREAM_CODEC.apply(ByteBufCodecs.list()), DetonatingRecipe::results,
        FluidStack.PACKET_CODEC.apply(ByteBufCodecs.list()), DetonatingRecipe::fluidResults,
        HeatCondition.PACKET_CODEC, DetonatingRecipe::heat,
        FluidIngredient.PACKET_CODEC.apply(ByteBufCodecs.list()), DetonatingRecipe::fluidIngredients,
        SizedIngredient.PACKET_CODEC.apply(ByteBufCodecs.list()), DetonatingRecipe::ingredients,
        DetonatingRecipe::new);
    public static final RecipeSerializer<DetonatingRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    @Override
    public int getIngredientSize() {
        return ingredients.size() + fluidIngredients.size();
    }

    @Override
    public boolean matches(BasinInput input, Level level) {
        if (!heat.testBlazeBurner(input.heat()))
            return false;
        ServerFilteringBehaviour filter = input.filter();
        if (filter == null)
            return false;
        if (!(results.isEmpty() ? filter.test(fluidResults.getFirst()) : filter.test(results.getFirst().create())))
            return false;
        List<ItemStack> outputs = BasinRecipe.tryCraft(input, ingredients);
        if (outputs == null || !BasinRecipe.matchFluidIngredient(input, fluidIngredients))
            return false;
        ProcessingOutput.rollOutput(input.random(), results, outputs::add);
        return input.acceptOutputs(outputs, fluidResults, true);
    }

    @Override
    public boolean apply(BasinInput input) {
        if (!heat.testBlazeBurner(input.heat()))
            return false;
        Deque<Runnable> changes = new ArrayDeque<>();
        List<ItemStack> outputs = BasinRecipe.prepareCraft(input, ingredients, changes);
        if (outputs == null || !BasinRecipe.prepareFluidCraft(input, fluidIngredients, changes))
            return false;
        ProcessingOutput.rollOutput(input.random(), results, outputs::add);
        if (!input.acceptOutputs(outputs, fluidResults, true))
            return false;
        changes.forEach(Runnable::run);
        return input.acceptOutputs(outputs, fluidResults, false);
    }

    @Override
    public RecipeSerializer<DetonatingRecipe> getSerializer() {
        return StickyRecipes.DETONATING_SERIALIZER;
    }

    @Override
    public RecipeType<DetonatingRecipe> getType() {
        return StickyRecipes.DETONATING;
    }
}
