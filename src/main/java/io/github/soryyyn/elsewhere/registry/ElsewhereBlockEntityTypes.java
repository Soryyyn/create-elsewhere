package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.droneport.DroneportBlockEntity;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity;
import io.github.soryyyn.elsewhere.gullet.GloamGulletEdgeBlockEntity;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlockEntity;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonEntryBlockEntity;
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

    public static final BlockEntityType<GloamGulletBlockEntity> GLOAM_GULLET = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateElsewhere.asResource("gloam_gullet"),
        FabricBlockEntityTypeBuilder.create(GloamGulletBlockEntity::new, ElsewhereBlocks.GLOAM_GULLET).build());

    public static final BlockEntityType<GloamGulletEdgeBlockEntity> GLOAM_GULLET_EDGE = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateElsewhere.asResource("gloam_gullet_edge"),
        FabricBlockEntityTypeBuilder.create(GloamGulletEdgeBlockEntity::new, ElsewhereBlocks.GLOAM_GULLET_EDGE).build());

    public static final BlockEntityType<GloamSiphonBlockEntity> GLOAM_SIPHON = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateElsewhere.asResource("gloam_siphon"),
        FabricBlockEntityTypeBuilder.create(GloamSiphonBlockEntity::new, ElsewhereBlocks.GLOAM_SIPHON).build());

    public static final BlockEntityType<GloamSiphonEntryBlockEntity> GLOAM_SIPHON_ENTRY = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateElsewhere.asResource("gloam_siphon_entry"),
        FabricBlockEntityTypeBuilder.create(GloamSiphonEntryBlockEntity::new, ElsewhereBlocks.GLOAM_SIPHON_ENTRY).build());

    private ElsewhereBlockEntityTypes() {
    }

    public static void register() {
    }
}
