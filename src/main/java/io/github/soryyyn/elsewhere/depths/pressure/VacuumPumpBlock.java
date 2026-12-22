package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.AllShapes.Builder;
import com.zurrtum.create.catnip.math.VoxelShaper;
import com.zurrtum.create.content.kinetics.base.DirectionalKineticBlock;
import com.zurrtum.create.content.kinetics.simpleRelays.ICogWheel;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Moves negative pressure from its back to its front through vacuum lines, turned like a cogwheel. A wrench turns it
 * round. While it moves pressure its body is frosted ({@link VacuumLineBlock#FROSTED}), its cog not.
 */
public class VacuumPumpBlock extends DirectionalKineticBlock implements ICogWheel, IBE<VacuumPumpBlockEntity> {
    /** As wide as its flanges, which are slimmer than Create's pump's. */
    private static final VoxelShaper SHAPE = new Builder(Block.box(3, 0, 3, 13, 16, 13)).forDirectional(Direction.UP);
    public VacuumPumpBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(VacuumLineBlock.FROSTED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(VacuumLineBlock.FROSTED));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(VacuumLineBlock.FROSTED) && random.nextInt(3) == 0)
            level.addParticle(ParticleTypes.SNOWFLAKE, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.2,
                pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0, -0.01, 0);
        if (state.getValue(VacuumLineBlock.FROSTED) && random.nextInt(4) == 0)
            level.addParticle(ParticleTypes.CLOUD, pos.getX() + 0.35 + random.nextDouble() * 0.3, pos.getY() + 0.2,
                pos.getZ() + 0.35 + random.nextDouble() * 0.3, 0, -0.04, 0);
    }

    /** As Create's pump: along the pipe or holder beside it nearest to where the player looks, unless sneaking. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState placed = super.getStateForPlacement(context);
        boolean sneaking = context.getPlayer() != null && context.getPlayer().isShiftKeyDown();
        Direction target = sneaking ? context.getNearestLookingDirection() : context.getNearestLookingDirection().getOpposite();
        Direction best = null;
        double nearest = Double.MAX_VALUE;
        for (Direction side : Direction.values()) {
            BlockPos next = context.getClickedPos().relative(side);
            if (!VacuumLineBlock.canConnectTo(context.getLevel(), next, context.getLevel().getBlockState(next), side))
                continue;
            double distance = Vec3.atLowerCornerOf(side.getUnitVec3i()).distanceTo(Vec3.atLowerCornerOf(target.getUnitVec3i()));
            if (distance <= nearest) {
                nearest = distance;
                best = side;
            }
        }
        return best != null && best.getAxis() != target.getAxis() && !sneaking ? placed.setValue(FACING, best) : placed;
    }

    @Override
    public BlockState getRotatedBlockState(BlockState state, Direction face) {
        return state.setValue(FACING, state.getValue(FACING).getOpposite());
    }

    @Override
    public Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE.get(state.getValue(FACING));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
        BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof VacuumPumpBlockEntity pump)
            pump.lookAgain();
        return state;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public Class<VacuumPumpBlockEntity> getBlockEntityClass() {
        return VacuumPumpBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends VacuumPumpBlockEntity> getBlockEntityType() {
        return PressureBlocks.VACUUM_PUMP_ENTITY;
    }
}
