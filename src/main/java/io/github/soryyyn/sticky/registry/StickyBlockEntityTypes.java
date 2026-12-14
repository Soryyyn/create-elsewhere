package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.droneport.DroneportBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class StickyBlockEntityTypes {
    public static final BlockEntityType<DroneportBlockEntity> DRONEPORT = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateSticky.asResource("droneport"),
        FabricBlockEntityTypeBuilder.create(DroneportBlockEntity::new, StickyBlocks.DRONEPORT).build());

    public static final BlockEntityType<io.github.soryyyn.sticky.wax.WaxRecorderBlockEntity> WAX_RECORDER =
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateSticky.asResource("wax_recorder"),
            FabricBlockEntityTypeBuilder.create(io.github.soryyyn.sticky.wax.WaxRecorderBlockEntity::new,
                StickyBlocks.WAX_RECORDER).build());

    public static final BlockEntityType<io.github.soryyyn.sticky.wax.CylinderPlayerBlockEntity> CYLINDER_PLAYER =
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateSticky.asResource("cylinder_player"),
            FabricBlockEntityTypeBuilder.create(io.github.soryyyn.sticky.wax.CylinderPlayerBlockEntity::new,
                StickyBlocks.CYLINDER_PLAYER).build());

    public static final BlockEntityType<io.github.soryyyn.sticky.ooze.CloningChamberBlockEntity> CLONING_CHAMBER =
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateSticky.asResource("cloning_chamber"),
            FabricBlockEntityTypeBuilder.create(io.github.soryyyn.sticky.ooze.CloningChamberBlockEntity::new,
                StickyBlocks.CLONING_CHAMBER).build());

    private StickyBlockEntityTypes() {
    }

    public static void register() {
    }
}
