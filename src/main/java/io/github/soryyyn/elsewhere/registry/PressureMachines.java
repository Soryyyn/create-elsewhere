package io.github.soryyyn.elsewhere.registry;

import com.zurrtum.create.api.behaviour.movement.MovementBehaviour;
import com.zurrtum.create.api.registry.CreateRegistries;
import com.zurrtum.create.content.processing.AssemblyOperatorBlockItem;
import com.zurrtum.create.content.trains.track.TrackTargetingBlockItem;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.pressure.voidport.VoidportBlock;
import io.github.soryyyn.elsewhere.pressure.voidport.VoidportBlockEntity;
import io.github.soryyyn.elsewhere.pressure.intake.IntakeBlock;
import io.github.soryyyn.elsewhere.pressure.intake.IntakeBlockEntity;
import io.github.soryyyn.elsewhere.pressure.intake.IntakeMovement;
import io.github.soryyyn.elsewhere.pressure.intake.MovingIntakePayload;
import io.github.soryyyn.elsewhere.pressure.intake.TornBlocks;
import io.github.soryyyn.elsewhere.pressure.machine.CondenserBlock;
import io.github.soryyyn.elsewhere.pressure.machine.CondenserBlockEntity;
import io.github.soryyyn.elsewhere.pressure.machine.DestabilizerBlock;
import io.github.soryyyn.elsewhere.pressure.machine.DestabilizerBlockEntity;
import io.github.soryyyn.elsewhere.pressure.station.UnstableStationArmPoint;
import io.github.soryyyn.elsewhere.pressure.station.UnstableStationBlock;
import io.github.soryyyn.elsewhere.pressure.station.UnstableStationBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * The machines that make vacuum and spend it: the Condenser, the Destabilizer, the Intake, the Voidport and the Unstable Station.
 */
public final class PressureMachines {
    /** In the order of the creative tab. */
    public static final List<ItemLike> ITEMS = new ArrayList<>();

    public static final CondenserBlock CONDENSER = block("condenser", CondenserBlock::new, iron().noOcclusion());
    public static final DestabilizerBlock DESTABILIZER = block("destabilizer", DestabilizerBlock::new, iron().noOcclusion(), AssemblyOperatorBlockItem::new);
    public static final IntakeBlock INTAKE = block("intake", IntakeBlock::new, iron().noOcclusion().isViewBlocking((state, level, pos, box) -> false)
        .isSuffocating((state, level, pos) -> false).isRedstoneConductor((state, level, pos) -> false));
    public static final VoidportBlock VOIDPORT = block("voidport", VoidportBlock::new, iron().noOcclusion().isViewBlocking((state, level, pos, box) -> false)
        .isSuffocating((state, level, pos) -> false).isRedstoneConductor((state, level, pos) -> false));
    public static final UnstableStationBlock UNSTABLE_STATION = block("unstable_station", UnstableStationBlock::new, iron().noOcclusion(),
        TrackTargetingBlockItem::station);

    public static final BlockEntityType<CondenserBlockEntity> CONDENSER_ENTITY =
        entity("condenser", CondenserBlockEntity::new, CONDENSER);
    public static final BlockEntityType<DestabilizerBlockEntity> DESTABILIZER_ENTITY =
        entity("destabilizer", DestabilizerBlockEntity::new, DESTABILIZER);
    public static final BlockEntityType<IntakeBlockEntity> INTAKE_ENTITY = entity("intake", IntakeBlockEntity::new, INTAKE);
    public static final BlockEntityType<VoidportBlockEntity> VOIDPORT_ENTITY = entity("voidport", VoidportBlockEntity::new, VOIDPORT);
    public static final BlockEntityType<UnstableStationBlockEntity> UNSTABLE_STATION_ENTITY =
        entity("unstable_station", UnstableStationBlockEntity::new, UNSTABLE_STATION);

    private PressureMachines() {
    }

    public static void register() {
        MovementBehaviour.REGISTRY.register(INTAKE, new IntakeMovement());
        MovingIntakePayload.register();
        TornBlocks.register();
        Registry.register(CreateRegistries.ARM_INTERACTION_POINT_TYPE, CreateElsewhere.asResource("unstable_station"), new UnstableStationArmPoint());
        // worlds from 0.25.0 and before have the Destabilizer under this name
        for (Registry<?> registry : List.of(BuiltInRegistries.BLOCK, BuiltInRegistries.ITEM, BuiltInRegistries.BLOCK_ENTITY_TYPE))
            registry.addAlias(CreateElsewhere.asResource("decompressor"), CreateElsewhere.asResource("destabilizer"));
    }

    private static BlockBehaviour.Properties iron() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops()
            .strength(3, 6);
    }

    private static <T extends Block> T block(String name, Function<BlockBehaviour.Properties, T> factory, BlockBehaviour.Properties properties) {
        return block(name, factory, properties, BlockItem::new);
    }

    private static <T extends Block> T block(String name, Function<BlockBehaviour.Properties, T> factory, BlockBehaviour.Properties properties,
        BiFunction<Block, Item.Properties, BlockItem> item) {
        T block = ElsewhereBlocks.register(name, factory, properties);
        ITEMS.add(ElsewhereItems.registerBlock(name, block, UnaryOperator.identity(), item));
        return block;
    }

    private static <T extends BlockEntity> BlockEntityType<T> entity(String name, FabricBlockEntityTypeBuilder.Factory<T> factory, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateElsewhere.asResource(name),
            FabricBlockEntityTypeBuilder.<T>create(factory, block).build());
    }
}
