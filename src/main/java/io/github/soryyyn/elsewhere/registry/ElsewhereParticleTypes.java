package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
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

    /** A crumb that rises off broken Fallstone. */
    public static final SimpleParticleType FALLSTONE_BIT = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("fallstone_bit"), FabricParticleTypes.simple(false));
    /** A glowing pixel in the colour of the growth round it, drifting up through the Ruins. */
    public static final SimpleParticleType FLICKER_MOTE = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("flicker_mote"), FabricParticleTypes.simple(false));

    private ElsewhereParticleTypes() {
    }

    public static void register() {
    }
}
