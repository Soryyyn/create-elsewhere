package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.elsewhere.depths.Depths;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.TheEndBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The void under the End has biomes of its own ({@link Depths#under}). */
@Mixin(TheEndBiomeSource.class)
public abstract class TheEndBiomeSourceDepthsMixin {
    @ModifyReturnValue(method = "createResolver", at = @At("RETURN"))
    private BiomeResolver create_elsewhere$under(BiomeResolver resolver, Climate.Sampler sampler) {
        return Depths.under(resolver, ((BiomeSource) (Object) this).possibleBiomes());
    }
}
