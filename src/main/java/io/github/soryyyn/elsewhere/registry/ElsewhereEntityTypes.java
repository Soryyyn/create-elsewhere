package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.tether.TetherDelivery;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ElsewhereEntityTypes {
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
    }
}
