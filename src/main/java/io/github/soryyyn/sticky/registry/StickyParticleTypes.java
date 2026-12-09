package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class StickyParticleTypes {
    /** A blob of honey a Mechanical Bee throws about as it squelches through a block. */
    public static final SimpleParticleType HONEY_SPLAT = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateSticky.asResource("honey_splat"), FabricParticleTypes.simple(false));

    private StickyParticleTypes() {
    }

    public static void register() {
    }
}
