package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.elsewhere.end.EndBiomes;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.TheEndBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The End biomes lie in regions of their own ({@link EndBiomes#inRegions}). */
@Mixin(TheEndBiomeSource.class)
public abstract class TheEndBiomeSourceMixin {
    @ModifyReturnValue(method = "createResolver", at = @At("RETURN"))
    private BiomeResolver create_elsewhere$inRegions(BiomeResolver resolver, Climate.Sampler sampler) {
        return EndBiomes.inRegions(resolver, sampler, ((BiomeSource) (Object) this).possibleBiomes());
    }
}
