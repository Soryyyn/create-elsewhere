package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.flight.GloamDrone;
import io.github.soryyyn.elsewhere.fluid.FloatingGloam;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.bee.Bee;

public final class ElsewhereEntityTypes {
    private static final ResourceKey<EntityType<?>> GLOAM_DRONE_KEY =
        ResourceKey.create(Registries.ENTITY_TYPE, CreateElsewhere.asResource("gloam_drone"));

    /** The drone seen taking off and landing with a package. Never saved: the flight lives in DroneFlights. */
    public static final EntityType<GloamDrone> GLOAM_DRONE = Registry.register(BuiltInRegistries.ENTITY_TYPE,
        GLOAM_DRONE_KEY, EntityType.Builder.<GloamDrone>of(GloamDrone::new, MobCategory.MISC)
            .sized(0.7F, 0.6F)
            .clientTrackingRange(10)
            .updateInterval(1)
            .noSummon()
            .noSave()
            .build(GLOAM_DRONE_KEY));

    private static final ResourceKey<EntityType<?>> FLOATING_GLOAM_KEY =
        ResourceKey.create(Registries.ENTITY_TYPE, CreateElsewhere.asResource("floating_gloam"));

    /** A source block of Gloam floating away under open sky. It stays put and is only drawn rising. */
    public static final EntityType<FloatingGloam> FLOATING_GLOAM = Registry.register(BuiltInRegistries.ENTITY_TYPE,
        FLOATING_GLOAM_KEY, EntityType.Builder.<FloatingGloam>of(FloatingGloam::new, MobCategory.MISC)
            .sized(1, 1)
            .clientTrackingRange(8)
            .updateInterval(Integer.MAX_VALUE)
            .fireImmune()
            .noSummon()
            .noSave()
            .build(FLOATING_GLOAM_KEY));

    private ElsewhereEntityTypes() {
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(GLOAM_DRONE, Bee.createAttributes());
    }
}
