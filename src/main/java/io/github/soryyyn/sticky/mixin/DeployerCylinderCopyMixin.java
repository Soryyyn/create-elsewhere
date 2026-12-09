package io.github.soryyyn.sticky.mixin;

import com.zurrtum.create.content.kinetics.deployer.BeltDeployerCallbacks;
import com.zurrtum.create.content.kinetics.deployer.ItemApplicationInput;
import com.zurrtum.create.foundation.recipe.CreateRollableRecipe;
import com.zurrtum.create.foundation.recipe.RecipeApplier;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.registry.StickyItems;
import io.github.soryyyn.sticky.wax.WaxRecording;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Copying Wax Cylinders: a Deployer holding a recorded cylinder presses it onto a blank one (recipe
 * deploying/copy_wax_cylinder); the copy takes the recording of the cylinder in the Deployer's hand.
 */
@Mixin(BeltDeployerCallbacks.class)
public abstract class DeployerCylinderCopyMixin {
    @Redirect(method = "activate", at = @At(value = "INVOKE", target = "Lcom/zurrtum/create/foundation/recipe/"
        + "RecipeApplier;applyRecipeOn(Lnet/minecraft/util/RandomSource;ILnet/minecraft/world/item/crafting/RecipeInput;"
        + "Lcom/zurrtum/create/foundation/recipe/CreateRollableRecipe;)Ljava/util/List;"))
    private static <T extends RecipeInput> List<ItemStack> createSticky$copyRecording(RandomSource random, int count,
        T input, CreateRollableRecipe<T> recipe) {
        List<ItemStack> results = RecipeApplier.applyRecipeOn(random, count, input, recipe);
        if (input instanceof ItemApplicationInput application) {
            WaxRecording recording = application.ingredient().get(StickyDataComponents.WAX_RECORDING);
            if (recording != null && application.target().is(StickyItems.BLANK_WAX_CYLINDER))
                for (ItemStack result : results)
                    if (result.is(StickyItems.WAX_CYLINDER))
                        result.set(StickyDataComponents.WAX_RECORDING, recording);
        }
        return results;
    }
}
