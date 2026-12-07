package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.hive.MechanicalHiveBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class StickyBlockEntityTypes {
    public static final BlockEntityType<MechanicalHiveBlockEntity> MECHANICAL_HIVE = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateSticky.asResource("mechanical_hive"),
        FabricBlockEntityTypeBuilder.create(MechanicalHiveBlockEntity::new, StickyBlocks.MECHANICAL_HIVE).build());

    private StickyBlockEntityTypes() {
    }

    public static void register() {
    }
}
