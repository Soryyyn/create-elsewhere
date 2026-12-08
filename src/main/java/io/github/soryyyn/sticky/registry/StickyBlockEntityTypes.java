package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.duster.PollenDusterBlockEntity;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class StickyBlockEntityTypes {
    public static final BlockEntityType<ApiaryBlockEntity> APIARY = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateSticky.asResource("apiary"),
        FabricBlockEntityTypeBuilder.create(ApiaryBlockEntity::new, StickyBlocks.APIARY).build());

    public static final BlockEntityType<PollenDusterBlockEntity> POLLEN_DUSTER = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateSticky.asResource("pollen_duster"),
        FabricBlockEntityTypeBuilder.create(PollenDusterBlockEntity::new, StickyBlocks.POLLEN_DUSTER).build());

    private StickyBlockEntityTypes() {
    }

    public static void register() {
    }
}
