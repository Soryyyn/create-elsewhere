package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.elsewhere.depths.Depth;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * What picks no height of its own, like the pillars of the End, asks for the biome at the bottom of the world. That is the void's now,
 * so the biome a little above where the End used to end counts as well: biomes blend into each other over some blocks.
 */
@Mixin(BiomeFilter.class)
public abstract class BiomeFilterDepthsMixin {
    @ModifyReturnValue(method = "shouldPlace", at = @At("RETURN"))
    private boolean create_elsewhere$atTheOldBottom(boolean places, PlacementContext context, RandomSource random, BlockPos origin) {
        if (places || origin.getY() != context.getLevel().getMinY() || context.getLevel().getLevel().dimension() != Level.END || context.topFeature().isEmpty())
            return places;
        Holder<Biome> biome = context.getLevel().getBiome(origin.atY(Depth.SHALLOWS.top + 16));
        return context.generator().getBiomeGenerationSettings(biome).hasFeature(context.topFeature().get());
    }
}
