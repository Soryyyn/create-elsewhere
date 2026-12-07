package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.flight.CourierBee;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.bee.Bee;

public final class StickyEntityTypes {
    private static final ResourceKey<EntityType<?>> COURIER_BEE_KEY =
        ResourceKey.create(Registries.ENTITY_TYPE, CreateSticky.asResource("courier_bee"));

    /** The bee seen taking off and landing with a package. Never saved: the flight lives in BeeFlights. */
    public static final EntityType<CourierBee> COURIER_BEE = Registry.register(BuiltInRegistries.ENTITY_TYPE,
        COURIER_BEE_KEY, EntityType.Builder.<CourierBee>of(CourierBee::new, MobCategory.MISC)
            .sized(0.7F, 0.6F)
            .clientTrackingRange(10)
            .updateInterval(1)
            .noSummon()
            .noSave()
            .build(COURIER_BEE_KEY));

    private StickyEntityTypes() {
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(COURIER_BEE, Bee.createAttributes());
    }
}
