package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ElsewhereParticleTypes {
    /** A blob of wax a Wax Drone throws about as it melts through a block. */
    public static final SimpleParticleType WAX_SPLAT = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("wax_splat"), FabricParticleTypes.simple(false));
    /** A stain of wax flat on a block's face, where a Wax Drone melted through it. */
    public static final SimpleParticleType WAX_STAIN = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("wax_stain"), FabricParticleTypes.simple(true));
    /** A speck of wax, a single pixel big, round a Wax Drone that has melted. */
    public static final SimpleParticleType WAX_BIT = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateElsewhere.asResource("wax_bit"), FabricParticleTypes.simple(false));

    private ElsewhereParticleTypes() {
    }

    public static void register() {
    }
}
