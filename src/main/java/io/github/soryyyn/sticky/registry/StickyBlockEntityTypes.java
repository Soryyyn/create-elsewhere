package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import io.github.soryyyn.sticky.rebound.SlimeRebounderBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class StickyBlockEntityTypes {
    public static final BlockEntityType<ApiaryBlockEntity> APIARY = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateSticky.asResource("apiary"),
        FabricBlockEntityTypeBuilder.create(ApiaryBlockEntity::new, StickyBlocks.APIARY).build());

    public static final BlockEntityType<io.github.soryyyn.sticky.magma.MagmaBurnerBlockEntity> MAGMA_BURNER =
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateSticky.asResource("magma_burner"),
            FabricBlockEntityTypeBuilder.create(io.github.soryyyn.sticky.magma.MagmaBurnerBlockEntity::new,
                StickyBlocks.MAGMA_BURNER).build());

    public static final BlockEntityType<io.github.soryyyn.sticky.heat.HeatPipeBlockEntity> HEAT_PIPE =
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateSticky.asResource("heat_pipe"),
            FabricBlockEntityTypeBuilder.create(io.github.soryyyn.sticky.heat.HeatPipeBlockEntity::new,
                StickyBlocks.HEAT_PIPE).build());

    public static final BlockEntityType<SlimeRebounderBlockEntity> SLIME_REBOUNDER = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateSticky.asResource("slime_rebounder"),
        FabricBlockEntityTypeBuilder.create(SlimeRebounderBlockEntity::new, StickyBlocks.SLIME_REBOUNDER).build());

    public static final BlockEntityType<io.github.soryyyn.sticky.wax.WaxRecorderBlockEntity> WAX_RECORDER =
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateSticky.asResource("wax_recorder"),
            FabricBlockEntityTypeBuilder.create(io.github.soryyyn.sticky.wax.WaxRecorderBlockEntity::new,
                StickyBlocks.WAX_RECORDER).build());

    public static final BlockEntityType<io.github.soryyyn.sticky.wax.CylinderPlayerBlockEntity> CYLINDER_PLAYER =
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateSticky.asResource("cylinder_player"),
            FabricBlockEntityTypeBuilder.create(io.github.soryyyn.sticky.wax.CylinderPlayerBlockEntity::new,
                StickyBlocks.CYLINDER_PLAYER).build());

    public static final BlockEntityType<io.github.soryyyn.sticky.ooze.OozeWellBlockEntity> OOZE_WELL =
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateSticky.asResource("ooze_well"),
            FabricBlockEntityTypeBuilder.create(io.github.soryyyn.sticky.ooze.OozeWellBlockEntity::new,
                StickyBlocks.OOZE_WELL).build());

    public static final BlockEntityType<io.github.soryyyn.sticky.bendy.BendyCouplingBlockEntity> BENDY_COUPLING =
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateSticky.asResource("bendy_coupling"),
            FabricBlockEntityTypeBuilder.create(io.github.soryyyn.sticky.bendy.BendyCouplingBlockEntity::new,
                StickyBlocks.BENDY_COUPLING).build());

    public static final BlockEntityType<io.github.soryyyn.sticky.detonation.DetonationChamberBlockEntity>
        DETONATION_CHAMBER = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            CreateSticky.asResource("detonation_chamber"), FabricBlockEntityTypeBuilder.create(
                io.github.soryyyn.sticky.detonation.DetonationChamberBlockEntity::new, StickyBlocks.DETONATION_CHAMBER)
                .build());

    private StickyBlockEntityTypes() {
    }

    public static void register() {
    }
}
