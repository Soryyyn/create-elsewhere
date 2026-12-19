package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.end.Cairn;
import io.github.soryyyn.elsewhere.tether.TetherDelivery;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;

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

    private static final ResourceKey<EntityType<?>> CAIRN_KEY = ResourceKey.create(Registries.ENTITY_TYPE, CreateElsewhere.asResource("cairn"));

    /** A walking pile of stones that lives in the Steps. */
    public static final EntityType<Cairn> CAIRN = Registry.register(BuiltInRegistries.ENTITY_TYPE, CAIRN_KEY,
        FabricEntityType.Builder.createMob(Cairn::new, MobCategory.AMBIENT, mob -> mob.defaultAttributes(Cairn::attributes)
                .spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Cairn::canSpawn))
            .sized(0.8F, 1.35F)
            .eyeHeight(1)
            .clientTrackingRange(8)
            .build(CAIRN_KEY));

    private ElsewhereEntityTypes() {
    }

    public static void register() {
    }
}
