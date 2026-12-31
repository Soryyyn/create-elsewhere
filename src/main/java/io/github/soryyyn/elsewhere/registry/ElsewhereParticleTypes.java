package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.BlockParticleOption;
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

    /** Dust that sinks from a ceiling when a comet hits close by. */
    public static final ParticleType<ColorParticleOption> CEILING_DUST = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("ceiling_dust"), FabricParticleTypes.complex(ColorParticleOption::codec, ColorParticleOption::streamCodec));

    /** A speck of frost that hangs in the air of a Black Frost. */
    public static final SimpleParticleType FROST_GLINT = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("frost_glint"), FabricParticleTypes.simple());

    /** A small flake of snow that sinks off a frosted machine. */
    public static final SimpleParticleType SNOW = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("snow"), FabricParticleTypes.simple());

    /** A chip of what a Pressure Wind tears along, in its colour. */
    public static final ParticleType<ColorParticleOption> WIND_CHIP = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("wind_chip"), FabricParticleTypes.complex(ColorParticleOption::codec, ColorParticleOption::streamCodec));

    /** The dust of the comets, that drifts down from where they come from, in their colours. */
    public static final ParticleType<ColorParticleOption> COMET_DUST = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("comet_dust"), FabricParticleTypes.complex(ColorParticleOption::codec, ColorParticleOption::streamCodec));

    /** A speck that a Void Tap draws in from where its speed says, seen from the Tap's middle, in its colour. */
    public static final ParticleType<ColorParticleOption> DRAWN_IN = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("drawn_in"), FabricParticleTypes.complex(ColorParticleOption::codec, ColorParticleOption::streamCodec));

    /** A speck that a Voidport sucks in past its doors, and one that it flings out, between there and where its speed says, in its colour. */
    public static final ParticleType<ColorParticleOption> RUSHED_IN = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("rushed_in"), FabricParticleTypes.complex(ColorParticleOption::codec, ColorParticleOption::streamCodec));
    public static final ParticleType<ColorParticleOption> FLUNG_OUT = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("flung_out"), FabricParticleTypes.complex(ColorParticleOption::codec, ColorParticleOption::streamCodec));

    /** What a comet leaves behind on its way, the flash it ends in, both in its colour, and the chunks that fly off. */
    public static final ParticleType<ColorParticleOption> COMET_TRAIL = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("comet_trail"), FabricParticleTypes.complex(true, ColorParticleOption::codec, ColorParticleOption::streamCodec));
    public static final ParticleType<ColorParticleOption> COMET_BURST = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("comet_burst"), FabricParticleTypes.complex(true, ColorParticleOption::codec, ColorParticleOption::streamCodec));
    public static final ParticleType<BlockParticleOption> COMET_SHARD = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("comet_shard"), FabricParticleTypes.complex(true, BlockParticleOption::codec, BlockParticleOption::streamCodec));

    private ElsewhereParticleTypes() {
    }

    public static void register() {
    }
}
