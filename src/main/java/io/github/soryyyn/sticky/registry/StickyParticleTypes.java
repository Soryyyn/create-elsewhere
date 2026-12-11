package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class StickyParticleTypes {
    /** A blob of honey a Mechanical Bee throws about as it squelches through a block. */
    public static final SimpleParticleType HONEY_SPLAT = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateSticky.asResource("honey_splat"), FabricParticleTypes.simple(false));
    /** A stain of honey flat on a block's face, where a Mechanical Bee melted through it. */
    public static final SimpleParticleType HONEY_STAIN = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateSticky.asResource("honey_stain"), FabricParticleTypes.simple(true));
    /** A speck of honey, a single pixel big, round a Mechanical Bee that has turned to honey. */
    public static final SimpleParticleType HONEY_BIT = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateSticky.asResource("honey_bit"), FabricParticleTypes.simple(false));
    /** A glint of wax on a greased machine: vanilla's waxing glow, in the wax palette. */
    public static final SimpleParticleType GREASE_GLINT = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateSticky.asResource("grease_glint"), FabricParticleTypes.simple(false));
    /** A puff of Quick Ox mist on copper it aged: vanilla's cloud puff in the Swiftness colours. */
    public static final SimpleParticleType QUICK_OX_MIST = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
        CreateSticky.asResource("quick_ox_mist"), FabricParticleTypes.simple(false));

    private StickyParticleTypes() {
    }

    public static void register() {
    }
}
