package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class StickyBlockEntityTypes {
    public static final BlockEntityType<ApiaryBlockEntity> APIARY = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateSticky.asResource("apiary"),
        FabricBlockEntityTypeBuilder.create(ApiaryBlockEntity::new, StickyBlocks.APIARY).build());

    private StickyBlockEntityTypes() {
    }

    public static void register() {
    }
}
