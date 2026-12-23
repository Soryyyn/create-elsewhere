package io.github.soryyyn.elsewhere.registry;

import com.zurrtum.create.api.behaviour.movement.MovementBehaviour;
import com.zurrtum.create.api.connectivity.ConnectivityHandler;
import com.zurrtum.create.api.contraption.BlockMovementChecks;
import com.zurrtum.create.api.contraption.BlockMovementChecks.CheckResult;
import com.zurrtum.create.api.stress.BlockStressValues;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.ChargeBlock;
import io.github.soryyyn.elsewhere.depths.pressure.ChargeBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.Collar;
import io.github.soryyyn.elsewhere.depths.pressure.CollarItem;
import io.github.soryyyn.elsewhere.depths.pressure.FootValveBlock;
import io.github.soryyyn.elsewhere.depths.pressure.FootValveBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.LungMovement;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumReceiverBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumReceiverBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumLineBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumLineBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlock;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** What gathers the void's negative pressure, moves and stores it, and turns it into rotation. */
public final class PressureBlocks {
    /** In the order of the creative tab. */
    public static final List<ItemLike> ITEMS = new ArrayList<>();

    public static final VoidLungBlock VOID_LUNG = block("void_lung", VoidLungBlock::new,
        metal().noOcclusion());
    public static final ChargeBlock CHARGE = block("charge", ChargeBlock::new, metal().noOcclusion().lightLevel(state -> 5));
    public static final AtmosphericEngineBlock ATMOSPHERIC_ENGINE = block("atmospheric_engine", AtmosphericEngineBlock::new,
        metal().noOcclusion());
    public static final VacuumLineBlock VACUUM_LINE = block("vacuum_line", VacuumLineBlock::new,
        metal().strength(1.5F, 6).noOcclusion().forceSolidOn()
            .lightLevel(state -> state.getValue(VacuumLineBlock.COLLAR) == Collar.NONE ? 0 : 9));
    /** Each holds a vacuum line down to the bottom of the next layer of the void. */
    public static final CollarItem LITTORITE_COLLAR = collar(Collar.LITTORITE), PELAGITE_COLLAR = collar(Collar.PELAGITE),
        UMBRITE_COLLAR = collar(Collar.UMBRITE);
    public static final FootValveBlock FOOT_VALVE = block("foot_valve", FootValveBlock::new, metal().noOcclusion().lightLevel(state -> 6));
    public static final VacuumPumpBlock VACUUM_PUMP = block("vacuum_pump", VacuumPumpBlock::new, metal().noOcclusion());
    public static final VacuumReceiverBlock VACUUM_RECEIVER = block("vacuum_receiver", VacuumReceiverBlock::new,
        metal().noOcclusion());

    public static final BlockEntityType<VoidLungBlockEntity> VOID_LUNG_ENTITY =
        entity("void_lung", VoidLungBlockEntity::new, VOID_LUNG);
    public static final BlockEntityType<ChargeBlockEntity> CHARGE_ENTITY =
        entity("charge", ChargeBlockEntity::new, CHARGE);
    public static final BlockEntityType<AtmosphericEngineBlockEntity> ATMOSPHERIC_ENGINE_ENTITY =
        entity("atmospheric_engine", AtmosphericEngineBlockEntity::new, ATMOSPHERIC_ENGINE);
    public static final BlockEntityType<VacuumPumpBlockEntity> VACUUM_PUMP_ENTITY =
        entity("vacuum_pump", VacuumPumpBlockEntity::new, VACUUM_PUMP);
    public static final BlockEntityType<VacuumLineBlockEntity> VACUUM_LINE_ENTITY =
        entity("vacuum_line", VacuumLineBlockEntity::new, VACUUM_LINE);
    public static final BlockEntityType<FootValveBlockEntity> FOOT_VALVE_ENTITY =
        entity("foot_valve", FootValveBlockEntity::new, FOOT_VALVE);
    public static final BlockEntityType<VacuumReceiverBlockEntity> VACUUM_RECEIVER_ENTITY =
        entity("vacuum_receiver", VacuumReceiverBlockEntity::new, VACUUM_RECEIVER);

    private PressureBlocks() {
    }

    public static void register() {
        MovementBehaviour.REGISTRY.register(VOID_LUNG, new LungMovement());
        BlockMovementChecks.registerAttachedCheck((state, level, pos, side) -> state.getBlock() instanceof VacuumReceiverBlock
            ? CheckResult.of(ConnectivityHandler.isConnected(level, pos, pos.relative(side))) : CheckResult.PASS);
        BlockStressValues.CAPACITIES.register(ATMOSPHERIC_ENGINE, () -> AtmosphericEngineBlockEntity.STRESS * Pressure.DEEPEST);
        BlockStressValues.setGeneratorSpeed(ATMOSPHERIC_ENGINE, AtmosphericEngineBlockEntity.SPEED, true);
        BlockStressValues.IMPACTS.register(VACUUM_PUMP, () -> 4);
    }

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops()
            .strength(3, 6);
    }

    private static <T extends Block> T block(String name, Function<BlockBehaviour.Properties, T> factory, BlockBehaviour.Properties properties) {
        T block = ElsewhereBlocks.register(name, factory, properties);
        ITEMS.add(ElsewhereItems.registerBlock(name, block));
        return block;
    }

    private static CollarItem collar(Collar collar) {
        CollarItem item = ElsewhereItems.register(collar.getSerializedName() + "_collar", properties -> new CollarItem(properties, collar));
        ITEMS.add(item);
        return item;
    }

    private static <T extends BlockEntity> BlockEntityType<T> entity(String name, FabricBlockEntityTypeBuilder.Factory<T> factory, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateElsewhere.asResource(name),
            FabricBlockEntityTypeBuilder.<T>create(factory, block).build());
    }
}
