package io.github.soryyyn.elsewhere.registry;

import com.zurrtum.create.api.behaviour.movement.MovementBehaviour;
import com.zurrtum.create.api.connectivity.ConnectivityHandler;
import com.zurrtum.create.api.contraption.BlockMovementChecks;
import com.zurrtum.create.api.contraption.BlockMovementChecks.CheckResult;
import com.zurrtum.create.api.stress.BlockStressValues;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.CreativeVacuumTankBlock;
import io.github.soryyyn.elsewhere.depths.pressure.CreativeVacuumTankBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.FootValveBlock;
import io.github.soryyyn.elsewhere.depths.pressure.FootValveBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.LungMovement;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumTankBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumTankBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumLineBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumLineBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlock;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.bottle.VacuumBottleBlock;
import io.github.soryyyn.elsewhere.depths.pressure.bottle.VacuumBottleBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.bottle.VacuumBottleItem;
import io.github.soryyyn.elsewhere.depths.pressure.bottle.VacuumCouplerBlock;
import io.github.soryyyn.elsewhere.depths.pressure.bottle.VacuumCouplerBlockEntity;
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
import net.minecraft.world.item.Rarity;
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
    public static final AtmosphericEngineBlock ATMOSPHERIC_ENGINE = block("atmospheric_engine", AtmosphericEngineBlock::new,
        metal().noOcclusion());
    public static final VacuumLineBlock VACUUM_LINE = block("vacuum_line", VacuumLineBlock::new,
        metal().strength(1.5F, 6).noOcclusion().forceSolidOn());
    public static final FootValveBlock FOOT_VALVE = block("foot_valve", FootValveBlock::new, metal().noOcclusion().lightLevel(state -> 6));
    public static final VacuumPumpBlock VACUUM_PUMP = block("vacuum_pump", VacuumPumpBlock::new, metal().noOcclusion());
    public static final VacuumTankBlock VACUUM_TANK = block("vacuum_tank", VacuumTankBlock::new,
        metal().noOcclusion());
    public static final CreativeVacuumTankBlock CREATIVE_VACUUM_TANK = block("creative_vacuum_tank", CreativeVacuumTankBlock::new,
        metal().noOcclusion(), item -> item.rarity(Rarity.EPIC));
    /** An empty hand picks it up, so no tool is needed to get it back. */
    public static final VacuumBottleBlock VACUUM_BOTTLE = block("vacuum_bottle", VacuumBottleBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).sound(SoundType.NETHERITE_BLOCK).strength(1.5F, 6).noOcclusion(),
        item -> item.stacksTo(16), VacuumBottleItem::new);
    public static final VacuumCouplerBlock VACUUM_COUPLER = block("vacuum_coupler", VacuumCouplerBlock::new, metal().noOcclusion());
    public static final VacuumRegulatorBlock VACUUM_REGULATOR = block("vacuum_regulator", VacuumRegulatorBlock::new,
        metal().noOcclusion());

    public static final BlockEntityType<VoidLungBlockEntity> VOID_LUNG_ENTITY =
        entity("void_lung", VoidLungBlockEntity::new, VOID_LUNG);
    public static final BlockEntityType<AtmosphericEngineBlockEntity> ATMOSPHERIC_ENGINE_ENTITY =
        entity("atmospheric_engine", AtmosphericEngineBlockEntity::new, ATMOSPHERIC_ENGINE);
    public static final BlockEntityType<VacuumPumpBlockEntity> VACUUM_PUMP_ENTITY =
        entity("vacuum_pump", VacuumPumpBlockEntity::new, VACUUM_PUMP);
    public static final BlockEntityType<VacuumLineBlockEntity> VACUUM_LINE_ENTITY =
        entity("vacuum_line", VacuumLineBlockEntity::new, VACUUM_LINE);
    public static final BlockEntityType<FootValveBlockEntity> FOOT_VALVE_ENTITY =
        entity("foot_valve", FootValveBlockEntity::new, FOOT_VALVE);
    public static final BlockEntityType<VacuumTankBlockEntity> VACUUM_TANK_ENTITY =
        entity("vacuum_tank", VacuumTankBlockEntity::new, VACUUM_TANK);
    public static final BlockEntityType<CreativeVacuumTankBlockEntity> CREATIVE_VACUUM_TANK_ENTITY =
        entity("creative_vacuum_tank", CreativeVacuumTankBlockEntity::new, CREATIVE_VACUUM_TANK);
    public static final BlockEntityType<VacuumBottleBlockEntity> VACUUM_BOTTLE_ENTITY =
        entity("vacuum_bottle", VacuumBottleBlockEntity::new, VACUUM_BOTTLE);
    public static final BlockEntityType<VacuumCouplerBlockEntity> VACUUM_COUPLER_ENTITY =
        entity("vacuum_coupler", VacuumCouplerBlockEntity::new, VACUUM_COUPLER);
    public static final BlockEntityType<VacuumRegulatorBlockEntity> VACUUM_REGULATOR_ENTITY =
        entity("vacuum_regulator", VacuumRegulatorBlockEntity::new, VACUUM_REGULATOR);

    private PressureBlocks() {
    }

    public static void register() {
        MovementBehaviour.REGISTRY.register(VOID_LUNG, new LungMovement());
        BlockMovementChecks.registerAttachedCheck((state, level, pos, side) -> state.getBlock() instanceof VacuumTankBlock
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
        return block(name, factory, properties, UnaryOperator.identity());
    }

    private static <T extends Block> T block(String name, Function<BlockBehaviour.Properties, T> factory, BlockBehaviour.Properties properties,
        UnaryOperator<Item.Properties> item) {
        return block(name, factory, properties, item, BlockItem::new);
    }

    private static <T extends Block> T block(String name, Function<BlockBehaviour.Properties, T> factory, BlockBehaviour.Properties properties,
        UnaryOperator<Item.Properties> with, BiFunction<Block, Item.Properties, BlockItem> item) {
        T block = ElsewhereBlocks.register(name, factory, properties);
        ITEMS.add(ElsewhereItems.registerBlock(name, block, with, item));
        return block;
    }

    private static <T extends BlockEntity> BlockEntityType<T> entity(String name, FabricBlockEntityTypeBuilder.Factory<T> factory, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateElsewhere.asResource(name),
            FabricBlockEntityTypeBuilder.<T>create(factory, block).build());
    }
}
