package io.github.soryyyn.elsewhere.depths.life;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.levelgen.Heightmap;

public final class DepthsLife {
    public static final EntityType<Driftray> DRIFTRAY = register("driftray", Driftray::new, MobCategory.AMBIENT, Driftray::attributes, 2.6F, 0.7F, 10,
        Drifter::hasRoom);
    public static final EntityType<Driftbell> DRIFTBELL = register("driftbell", Driftbell::new, MobCategory.AMBIENT, Driftbell::attributes, 0.9F, 2, 8,
        Drifter::hasRoom);
    public static final EntityType<Knell> KNELL = register("knell", Knell::new, MobCategory.AMBIENT, Knell::attributes, 5, 3.1F, 12, Drifter::hasRoom);
    public static final EntityType<FalseLight> FALSE_LIGHT =
        register("false_light", FalseLight::new, MobCategory.MONSTER, FalseLight::attributes, 2, 1.9F, 10, FalseLight::hasHuntingGround);

    private DepthsLife() {
    }

    public static void register() {
    }

    private static <T extends Drifter> EntityType<T> register(String name, EntityType.EntityFactory<T> factory, MobCategory category,
        Supplier<AttributeSupplier.Builder> attributes, float wide, float high, int chunks, SpawnPlacements.SpawnPredicate<T> hasRoom) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, CreateElsewhere.asResource(name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, FabricEntityType.Builder.createMob(factory, category, mob -> mob
            .spawnPlacement(SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING, hasRoom)
            .defaultAttributes(attributes)).sized(wide, high).clientTrackingRange(chunks).build(key));
    }
}
