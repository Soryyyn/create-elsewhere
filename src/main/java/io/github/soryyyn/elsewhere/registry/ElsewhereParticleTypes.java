package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ElsewhereParticleTypes {
    /** A blob of Gloam a Gloam Drone throws about as it melts through a block. */
    public static final SimpleParticleType GLOAM_SPLAT = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("gloam_splat"), FabricParticleTypes.simple(false));
    /** A stain of Gloam flat on a block's face, where a Gloam Drone melted through it. */
    public static final SimpleParticleType GLOAM_STAIN = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("gloam_stain"), FabricParticleTypes.simple(true));
    /** A speck of Gloam, a single pixel big, round a Gloam Drone that has melted. */
    public static final SimpleParticleType GLOAM_BIT = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("gloam_bit"), FabricParticleTypes.simple(false));

    /** A speck of Gloam rising slowly: round an Abyssal Pulley's hose, into a pool, where a block of Gloam vanishes. */
    public static final SimpleParticleType GLOAM_RISE = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("gloam_rise"), FabricParticleTypes.simple(false));
    /** A drop of Gloam that comes out of a pool and floats back up into it. */
    public static final SimpleParticleType GLOAM_DRIP = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("gloam_drip"), FabricParticleTypes.simple(false));
    /** A strand of Gloam from one spot of a pool to another, through the air below. */
    public static final SimpleParticleType GLOAM_ARC = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("gloam_arc"), FabricParticleTypes.simple(false));

    /** A speck circling down into an open Gloam Rift. Its speed is the way to the middle of the Rift. */
    public static final SimpleParticleType GLOAM_PULL = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("gloam_pull"), FabricParticleTypes.simple(false));
    /** A streak racing round and into a Gloam Rift with a package. Its speed is the way to the middle. */
    public static final SimpleParticleType GLOAM_COMET = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("gloam_comet"), FabricParticleTypes.simple(false));
    /** A streak out of a Gloam Rift's middle when a package arrives. Its speed is the way it goes. */
    public static final SimpleParticleType GLOAM_JET = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("gloam_jet"), FabricParticleTypes.simple(false));

    private ElsewhereParticleTypes() {
    }

    public static void register() {
    }
}
