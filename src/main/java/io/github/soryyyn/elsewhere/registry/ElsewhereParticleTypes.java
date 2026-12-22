package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ElsewhereParticleTypes {
    /** A speck of Unstable Matter, a single pixel big, off a sampled mob, an unstable copy or a bursting Cloning Chamber. */
    public static final SimpleParticleType UNSTABLE_MATTER_BIT = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("unstable_matter_bit"), FabricParticleTypes.simple(false));
    /** A speck of Unstable Matter rising slowly: into a pool, where a block of Unstable Matter vanishes. */
    public static final SimpleParticleType UNSTABLE_MATTER_RISE = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("unstable_matter_rise"), FabricParticleTypes.simple(false));
    /** A drop of Unstable Matter that comes out of a pool and floats back up into it. */
    public static final SimpleParticleType UNSTABLE_MATTER_DRIP = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("unstable_matter_drip"), FabricParticleTypes.simple(false));
    /** A strand of Unstable Matter from one spot of a pool to another, through the air below. */
    public static final SimpleParticleType UNSTABLE_MATTER_ARC = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("unstable_matter_arc"), FabricParticleTypes.simple(false));

    /** A speck that hangs still inside a Block of Unstable Matter. */
    public static final SimpleParticleType UNSTABLE_MATTER_MOTE = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("unstable_matter_mote"), FabricParticleTypes.simple(false));

    private ElsewhereParticleTypes() {
    }

    public static void register() {
    }
}
