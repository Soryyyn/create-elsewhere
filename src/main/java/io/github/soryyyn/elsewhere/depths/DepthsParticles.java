package io.github.soryyyn.elsewhere.depths;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class DepthsParticles {
    /** A speck of light that drifts through the void. */
    public static final ParticleType<ColorParticleOption> VOID_MOTE = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("void_mote"), FabricParticleTypes.complex(ColorParticleOption::codec, ColorParticleOption::streamCodec));

    /** A speck of frost that hangs in the air of a Black Frost. */
    public static final SimpleParticleType FROST_GLINT = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("frost_glint"), FabricParticleTypes.simple());

    /** A small flake of snow that sinks off a frosted machine. */
    public static final SimpleParticleType SNOW = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("snow"), FabricParticleTypes.simple());

    /** A chip of what a Pressure Wind tears along, in its colour. */
    public static final ParticleType<ColorParticleOption> WIND_CHIP = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("wind_chip"), FabricParticleTypes.complex(ColorParticleOption::codec, ColorParticleOption::streamCodec));

    /** The dust of the comets, that drifts down from where they come from, in the colour of a crystal. */
    public static final ParticleType<ColorParticleOption> COMET_DUST = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("comet_dust"), FabricParticleTypes.complex(ColorParticleOption::codec, ColorParticleOption::streamCodec));

    /** A speck that a Foot Valve draws in from where its speed says, seen from the valve's middle, in its colour. */
    public static final ParticleType<ColorParticleOption> DRAWN_IN = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("drawn_in"), FabricParticleTypes.complex(ColorParticleOption::codec, ColorParticleOption::streamCodec));

    /** A speck that a Voidport sucks in past its doors, and one that it flings out, between there and where its speed says, in its colour. */
    public static final ParticleType<ColorParticleOption> RUSHED_IN = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("rushed_in"), FabricParticleTypes.complex(ColorParticleOption::codec, ColorParticleOption::streamCodec));
    public static final ParticleType<ColorParticleOption> FLUNG_OUT = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("flung_out"), FabricParticleTypes.complex(ColorParticleOption::codec, ColorParticleOption::streamCodec));

    /** What a comet leaves behind on its way, the flash it ends in, both in the colour of its crystal, and the chunks that fly off. */
    public static final ParticleType<ColorParticleOption> COMET_TRAIL = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("comet_trail"), FabricParticleTypes.complex(true, ColorParticleOption::codec, ColorParticleOption::streamCodec));
    public static final ParticleType<ColorParticleOption> COMET_BURST = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("comet_burst"), FabricParticleTypes.complex(true, ColorParticleOption::codec, ColorParticleOption::streamCodec));
    public static final ParticleType<BlockParticleOption> COMET_SHARD = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("comet_shard"), FabricParticleTypes.complex(true, BlockParticleOption::codec, BlockParticleOption::streamCodec));

    private DepthsParticles() {
    }

    public static void register() {
    }
}
