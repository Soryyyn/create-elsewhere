package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.droneport.DroneportBlockEntity;
import io.github.soryyyn.elsewhere.rift.GloamRiftBlockEntity;
import io.github.soryyyn.elsewhere.rift.GloamRiftEdgeBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ElsewhereBlockEntityTypes {
    public static final BlockEntityType<DroneportBlockEntity> DRONEPORT = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateElsewhere.asResource("droneport"),
        FabricBlockEntityTypeBuilder.create(DroneportBlockEntity::new, ElsewhereBlocks.DRONEPORT).build());

    public static final BlockEntityType<io.github.soryyyn.elsewhere.gloam.CloningChamberBlockEntity> CLONING_CHAMBER =
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateElsewhere.asResource("cloning_chamber"),
            FabricBlockEntityTypeBuilder.create(io.github.soryyyn.elsewhere.gloam.CloningChamberBlockEntity::new,
                ElsewhereBlocks.CLONING_CHAMBER).build());

    public static final BlockEntityType<io.github.soryyyn.elsewhere.abyssal.AbyssalPulleyBlockEntity> ABYSSAL_PULLEY =
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateElsewhere.asResource("abyssal_pulley"),
            FabricBlockEntityTypeBuilder.create(io.github.soryyyn.elsewhere.abyssal.AbyssalPulleyBlockEntity::new,
                ElsewhereBlocks.ABYSSAL_PULLEY).build());

    public static final BlockEntityType<GloamRiftBlockEntity> GLOAM_RIFT = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateElsewhere.asResource("gloam_rift"),
        FabricBlockEntityTypeBuilder.create(GloamRiftBlockEntity::new, ElsewhereBlocks.GLOAM_RIFT).build());

    public static final BlockEntityType<GloamRiftEdgeBlockEntity> GLOAM_RIFT_EDGE = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateElsewhere.asResource("gloam_rift_edge"),
        FabricBlockEntityTypeBuilder.create(GloamRiftEdgeBlockEntity::new, ElsewhereBlocks.GLOAM_RIFT_EDGE).build());

    private ElsewhereBlockEntityTypes() {
    }

    public static void register() {
    }
}
