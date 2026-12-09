package io.github.soryyyn.sticky.heat;

import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.content.fluids.tank.FluidTankBlock;
import com.zurrtum.create.content.processing.basin.BasinBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Heat Pipe: carries Magma Burners' heat to the basins and boilers sitting on it ({@link HeatNetworks}). It joins
 * the pipes and burners beside it; with a basin or boiler on top it grows a plate under it. Its heat is in
 * {@link BlazeBurnerBlock#HEAT_LEVEL}, the property basins and boilers read.
 */
public class HeatPipeBlock extends Block implements IBE<HeatPipeBlockEntity>, IWrenchable {
    /** A basin or boiler sits on it. */
    public static final BooleanProperty PLATE = BooleanProperty.create("plate");
    private static final VoxelShape CORE = Block.box(5, 5, 5, 11, 11, 11);
    private static final VoxelShape PLATE_SHAPE = Shapes.or(Block.box(5, 11, 5, 11, 14, 11),
        Block.box(1, 14, 1, 15, 16, 15));
    private final Function<BlockState, VoxelShape> shapes;

    public HeatPipeBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any().setValue(PLATE, false)
            .setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.NONE);
        for (Direction direction : Direction.values())
            state = state.setValue(connection(direction), false);
        registerDefaultState(state);
        shapes = getShapeForEachState(HeatPipeBlock::makeShape);
    }

    public static BooleanProperty connection(Direction direction) {
        return PipeBlock.PROPERTY_BY_DIRECTION.get(direction);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(PipeBlock.NORTH, PipeBlock.EAST, PipeBlock.SOUTH, PipeBlock.WEST, PipeBlock.UP, PipeBlock.DOWN,
            PLATE, BlazeBurnerBlock.HEAT_LEVEL);
    }

    /** It glows as hot as its network. */
    public static int light(BlockState state) {
        return switch (state.getValue(BlazeBurnerBlock.HEAT_LEVEL)) {
            case SEETHING -> 10;
            case KINDLED, FADING -> 7;
            default -> 0;
        };
    }

    /** What a pipe joins: other pipes and Magma Burners. */
    public static boolean joins(BlockState state) {
        return HeatNetworks.isPipe(state) || HeatNetworks.isBurner(state);
    }

    /** What a pipe heats: a basin or a boiler (any fluid tank) on top of it. */
    public static boolean heats(BlockState state) {
        return state.getBlock() instanceof BasinBlock || state.getBlock() instanceof FluidTankBlock;
    }

    private static BlockState connect(BlockState state, BlockGetter level, BlockPos pos) {
        for (Direction direction : Direction.values())
            state = state.setValue(connection(direction), joins(level.getBlockState(pos.relative(direction))));
        return state.setValue(PLATE, heats(level.getBlockState(pos.above())));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return connect(defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
        Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        state = state.setValue(connection(direction), joins(neighbor));
        if (direction == Direction.UP)
            state = state.setValue(PLATE, heats(neighbor));
        return state;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        // its network changes when it is placed or its connections change, not when only its heat does
        if (!old.is(this) || !sameShape(old, state))
            HeatNetworks.markDirty(level, pos);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
        HeatNetworks.markDirty(level, pos);
    }

    private static boolean sameShape(BlockState a, BlockState b) {
        for (Direction direction : Direction.values())
            if (a.getValue(connection(direction)) != b.getValue(connection(direction)))
                return false;
        return a.getValue(PLATE) == b.getValue(PLATE);
    }

    private static VoxelShape makeShape(BlockState state) {
        VoxelShape shape = CORE;
        for (Direction direction : Direction.values())
            if (state.getValue(connection(direction)))
                shape = Shapes.or(shape, arm(direction));
        if (state.getValue(PLATE))
            shape = Shapes.or(shape, PLATE_SHAPE);
        return shape;
    }

    private static VoxelShape arm(Direction direction) {
        return switch (direction) {
            case NORTH -> Block.box(5, 5, 0, 11, 11, 5);
            case SOUTH -> Block.box(5, 5, 11, 11, 11, 16);
            case WEST -> Block.box(0, 5, 5, 5, 11, 11);
            case EAST -> Block.box(11, 5, 5, 16, 11, 11);
            case DOWN -> Block.box(5, 0, 5, 11, 5, 11);
            case UP -> Block.box(5, 11, 5, 11, 16, 11);
        };
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.apply(state);
    }

    @Override
    public Class<HeatPipeBlockEntity> getBlockEntityClass() {
        return HeatPipeBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends HeatPipeBlockEntity> getBlockEntityType() {
        return StickyBlockEntityTypes.HEAT_PIPE;
    }
}
