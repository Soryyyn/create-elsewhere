package io.github.soryyyn.elsewhere.depths.pressure.machine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zurrtum.create.content.processing.basin.BasinInput;
import com.zurrtum.create.content.processing.basin.BasinRecipe;
import com.zurrtum.create.content.processing.recipe.SizedIngredient;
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

/** What a Decompressor pulls apart in the Basin under it, at -10 atm: items into fluids. {@code time} is one whole stroke of it. */
public record DecompressingRecipe(int time, List<FluidStack> fluidResults, List<SizedIngredient> ingredients) implements BasinRecipe, TimedRecipe {
    private static final int MOST_INGREDIENTS = 9, MOST_RESULTS = 2;
    private static final MapCodec<DecompressingRecipe> CODEC = RecordCodecBuilder.<DecompressingRecipe>mapCodec(instance -> instance.group(
        Codec.INT.optionalFieldOf("processing_time", 100).forGetter(DecompressingRecipe::time),
        FluidStack.CODEC.listOf(1, MOST_RESULTS).fieldOf("fluid_results").forGetter(DecompressingRecipe::fluidResults),
        SizedIngredient.LIST_CODEC.fieldOf("ingredients").forGetter(DecompressingRecipe::ingredients)
    ).apply(instance, DecompressingRecipe::new)).validate(recipe -> recipe.ingredients.isEmpty() || recipe.ingredients.size() > MOST_INGREDIENTS
        ? DataResult.error(() -> "A decompressing recipe takes 1 to " + MOST_INGREDIENTS + " ingredients, not " + recipe.ingredients.size())
        : DataResult.success(recipe));
    private static final StreamCodec<RegistryFriendlyByteBuf, DecompressingRecipe> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.INT, DecompressingRecipe::time,
        FluidStack.PACKET_CODEC.apply(ByteBufCodecs.list()), DecompressingRecipe::fluidResults,
        SizedIngredient.PACKET_CODEC.apply(ByteBufCodecs.list()), DecompressingRecipe::ingredients,
        DecompressingRecipe::new);
    public static final RecipeSerializer<DecompressingRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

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
        if (input.filter() == null || !input.filter().test(fluidResults.getFirst()))
            return false;
        List<ItemStack> left = BasinRecipe.tryCraft(input, ingredients);
        return left != null && input.acceptOutputs(left, fluidResults, true);
    }

    @Override
    public boolean apply(BasinInput input) {
        Deque<Runnable> changes = new ArrayDeque<>();
        List<ItemStack> left = BasinRecipe.prepareCraft(input, ingredients, changes);
        if (left == null || !input.acceptOutputs(left, fluidResults, true))
            return false;
        changes.forEach(Runnable::run);
        return input.acceptOutputs(left, fluidResults, false);
    }

    @Override
    public RecipeSerializer<DecompressingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<DecompressingRecipe> getType() {
        return ElsewhereRecipes.DECOMPRESSING;
    }
}
