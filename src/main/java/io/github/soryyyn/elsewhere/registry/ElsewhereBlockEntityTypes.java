package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ElsewhereBlockEntityTypes {
    public static final BlockEntityType<io.github.soryyyn.elsewhere.unstablematter.CloningChamberBlockEntity> CLONING_CHAMBER =
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateElsewhere.asResource("cloning_chamber"),
            FabricBlockEntityTypeBuilder.create(io.github.soryyyn.elsewhere.unstablematter.CloningChamberBlockEntity::new,
                ElsewhereBlocks.CLONING_CHAMBER).build());

    private ElsewhereBlockEntityTypes() {
    }

    public static void register() {
    }
}
