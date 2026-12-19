package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ElsewhereParticleTypes {
    /** A speck of Gloam, a single pixel big, off a sampled mob, a Gloam copy or a bursting Cloning Chamber. */
    public static final SimpleParticleType GLOAM_BIT = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("gloam_bit"), FabricParticleTypes.simple(false));
    /** A speck of Gloam rising slowly: round an Abyssal Pulley's hose, into a pool, where a block of Gloam vanishes. */
    public static final SimpleParticleType GLOAM_RISE = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("gloam_rise"), FabricParticleTypes.simple(false));
    /** A drop of Gloam that comes out of a pool and floats back up into it. */
    public static final SimpleParticleType GLOAM_DRIP = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("gloam_drip"), FabricParticleTypes.simple(false));
    /** A drop that swells on a Gloamthorn and rises. Its speed is the way to where it ends. */
    public static final SimpleParticleType GLOAM_DROP = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("gloam_drop"), FabricParticleTypes.simple(false));
    /** A strand of Gloam from one spot of a pool to another, through the air below. */
    public static final SimpleParticleType GLOAM_ARC = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("gloam_arc"), FabricParticleTypes.simple(false));

    /** A speck circling down into an open Gloam Gullet. Its speed is the way to the middle of the Gullet. */
    public static final SimpleParticleType GLOAM_PULL = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("gloam_pull"), FabricParticleTypes.simple(false));
    /** A streak circling into an open Gloam Gullet. Its speed is the way to the middle. */
    public static final SimpleParticleType GLOAM_COMET = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("gloam_comet"), FabricParticleTypes.simple(false));
    /** A speck that comes out of a Gloam Gullet's underside with a package and is pulled back up. */
    public static final SimpleParticleType GLOAM_SHED = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("gloam_shed"), FabricParticleTypes.simple(false));

    /** A speck that hangs still inside a Block of Gloam. */
    public static final SimpleParticleType GLOAM_MOTE = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("gloam_mote"), FabricParticleTypes.simple(false));

    /** A mote of light in a colour of its own, rising off the blossoms of the End biomes. */
    public static final ParticleType<ColorParticleOption> BLOOM_MOTE = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("bloom_mote"), FabricParticleTypes.complex(ColorParticleOption::codec, ColorParticleOption::streamCodec));

    private ElsewhereParticleTypes() {
    }

    public static void register() {
    }
}
