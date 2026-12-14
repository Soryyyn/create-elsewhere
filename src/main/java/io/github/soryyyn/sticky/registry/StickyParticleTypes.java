package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class StickyParticleTypes {
    /** A blob of wax a Wax Drone throws about as it melts through a block. */
    public static final SimpleParticleType WAX_SPLAT = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateSticky.asResource("wax_splat"), FabricParticleTypes.simple(false));
    /** A stain of wax flat on a block's face, where a Wax Drone melted through it. */
    public static final SimpleParticleType WAX_STAIN = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateSticky.asResource("wax_stain"), FabricParticleTypes.simple(true));
    /** A speck of wax, a single pixel big, round a Wax Drone that has melted. */
    public static final SimpleParticleType WAX_BIT = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateSticky.asResource("wax_bit"), FabricParticleTypes.simple(false));
    /** A glint of wax on a greased machine: vanilla's waxing glow, in the wax palette. */
    public static final SimpleParticleType GREASE_GLINT = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateSticky.asResource("grease_glint"), FabricParticleTypes.simple(false));

    /** A drop of ooze, a single pixel big, falling from a Slimeline while charge goes along it. */
    public static final SimpleParticleType OOZE_DRIP = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateSticky.asResource("ooze_drip"), FabricParticleTypes.simple(false));

    private StickyParticleTypes() {
    }

    public static void register() {
    }
}
