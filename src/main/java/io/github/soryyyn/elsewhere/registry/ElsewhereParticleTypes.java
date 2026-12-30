package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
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

    /** A puff of steam off a Condenser, in the colour of its liquid. */
    public static final ParticleType<ColorParticleOption> STEAM = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("steam"), FabricParticleTypes.complex(false, ColorParticleOption::codec, ColorParticleOption::streamCodec));

    private ElsewhereParticleTypes() {
    }

    public static void register() {
    }
}
