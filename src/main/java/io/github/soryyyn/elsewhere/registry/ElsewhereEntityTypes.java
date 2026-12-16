package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.tether.TetherDelivery;
import io.github.soryyyn.elsewhere.flight.GloamDrone;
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

    private static final ResourceKey<EntityType<?>> TETHER_DELIVERY_KEY =
        ResourceKey.create(Registries.ENTITY_TYPE, CreateElsewhere.asResource("tether_delivery"));

    /** A package floating in front of a player. Never saved: the package lives in TetherDeliveries. */
    public static final EntityType<TetherDelivery> TETHER_DELIVERY = Registry.register(BuiltInRegistries.ENTITY_TYPE,
        TETHER_DELIVERY_KEY, EntityType.Builder.<TetherDelivery>of(TetherDelivery::new, MobCategory.MISC)
            .sized(0.8F, 1.35F)
            .clientTrackingRange(4)
            .noSummon()
            .noSave()
            .fireImmune()
            .build(TETHER_DELIVERY_KEY));

    private ElsewhereEntityTypes() {
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(GLOAM_DRONE, Bee.createAttributes());
    }
}
