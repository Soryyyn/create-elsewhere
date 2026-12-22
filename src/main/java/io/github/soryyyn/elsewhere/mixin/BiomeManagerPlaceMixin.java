package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.lost.Place;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeResolver;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Whoever asks where a block is gets the place of the bubble round it ({@link Place}). */
@Mixin(BiomeManager.class)
public abstract class BiomeManagerPlaceMixin {
    @Shadow
    @Final
    private BiomeResolver noiseBiomeSource;

    @Inject(method = "getBiome(III)Lnet/minecraft/core/Holder;", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$inBubble(int x, int y, int z, CallbackInfoReturnable<Holder<Biome>> cir) {
        create_elsewhere$answer(x + 0.5, y + 0.5, z + 0.5, cir);
    }

    @Inject(method = "getNoiseBiomeAtPosition(DDD)Lnet/minecraft/core/Holder;", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$inBubble(double x, double y, double z, CallbackInfoReturnable<Holder<Biome>> cir) {
        create_elsewhere$answer(x, y, z, cir);
    }

    @Unique
    private void create_elsewhere$answer(double x, double y, double z, CallbackInfoReturnable<Holder<Biome>> cir) {
        Place place = noiseBiomeSource instanceof Level level ? Place.at(level, x, y, z) : null;
        if (place != null)
            cir.setReturnValue(place.biome());
    }
}
