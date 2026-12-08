package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class StickyParticles {
    /** A puff of pollen from a Pollen Duster: drifts, slows and fades. */
    public static final SimpleParticleType POLLEN = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateSticky.asResource("pollen"), FabricParticleTypes.simple());

    private StickyParticles() {
    }

    public static void register() {
    }
}
