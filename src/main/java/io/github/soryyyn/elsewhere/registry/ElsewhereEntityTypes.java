package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.Rubble;
import io.github.soryyyn.elsewhere.depths.weather.Comet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ElsewhereEntityTypes {
    private static final ResourceKey<EntityType<?>> COMET_KEY = ResourceKey.create(Registries.ENTITY_TYPE, CreateElsewhere.asResource("comet"));

    /** Falls through the End in a Comet Shower. Never saved: it is gone within seconds. */
    public static final EntityType<Comet> COMET = Registry.register(BuiltInRegistries.ENTITY_TYPE, COMET_KEY,
        EntityType.Builder.<Comet>of(Comet::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(20).updateInterval(5)
            .noSummon().noSave().fireImmune().build(COMET_KEY));

    private static final ResourceKey<EntityType<?>> RUBBLE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, CreateElsewhere.asResource("rubble"));

    /** A block on its way into a Charge. Each side moves it by itself, and it is gone within half a second. */
    public static final EntityType<Rubble> RUBBLE = Registry.register(BuiltInRegistries.ENTITY_TYPE, RUBBLE_KEY,
        EntityType.Builder.<Rubble>of(Rubble::new, MobCategory.MISC).sized(0.98f, 0.98f).clientTrackingRange(6).updateInterval(Integer.MAX_VALUE)
            .noSummon().noSave().fireImmune().build(RUBBLE_KEY));

    private ElsewhereEntityTypes() {
    }

    public static void register() {
    }
}
