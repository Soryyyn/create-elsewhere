package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.foundation.block.WrenchableDirectionalBlock;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jspecify.annotations.Nullable;

/**
 * Fills with the void's negative pressure where it is. The end it faces is its output, the only side that lines, pumps and
 * engines join; its gauge is on the other end.
 */
public class VoidLungBlock extends WrenchableDirectionalBlock implements IBE<VoidLungBlockEntity> {
    /** Where its gauge's needle stands: how full it is, in tenths. */
    public static final IntegerProperty DIAL = IntegerProperty.create("dial", 0, PressureHolder.DIAL);
    /** Whether it creaks, and its gauge shows the strain. */
    public static final BooleanProperty STRAINED = BooleanProperty.create("strained");

    public VoidLungBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP).setValue(DIAL, 0).setValue(STRAINED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(DIAL, STRAINED));
    }

    /** Its output on the line, pump or engine it was put on, else to the player; the other way round when sneaking. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction on = context.getClickedFace().getOpposite();
        Direction output = joins(context.getLevel().getBlockState(context.getClickedPos().relative(on)), on) ? on
            : context.getNearestLookingDirection().getOpposite();
        boolean sneaking = context.getPlayer() != null && context.getPlayer().isShiftKeyDown();
        return defaultBlockState().setValue(FACING, sneaking ? output.getOpposite() : output);
    }

    /** Whether what is on that side of a lung would take its output there. */
    private static boolean joins(BlockState beside, Direction side) {
        return beside.getBlock() instanceof VacuumLineBlock || beside.getBlock() instanceof VacuumGaugeBlock && VacuumGaugeBlock.line(beside) == side.getAxis()
            || beside.getBlock() instanceof VacuumPumpBlock && beside.getValue(VacuumPumpBlock.FACING).getAxis() == side.getAxis()
            || beside.getBlock() instanceof AtmosphericEngineBlock && beside.getValue(AtmosphericEngineBlock.FACING) == side;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (level.getBlockEntity(pos) instanceof VoidLungBlockEntity lung)
            lung.broughtUp();
    }

    @Override
    public Class<VoidLungBlockEntity> getBlockEntityClass() {
        return VoidLungBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends VoidLungBlockEntity> getBlockEntityType() {
        return PressureBlocks.VOID_LUNG_ENTITY;
    }
}
