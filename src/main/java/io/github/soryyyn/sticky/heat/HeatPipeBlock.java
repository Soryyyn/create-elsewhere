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
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Heat Pipe: carries Magma Burners' heat to the basins and boilers sitting on it ({@link HeatNetworks}). Shaped and
 * drawn as Create's fluid pipe (its models, recoloured to iron): it joins the pipes beside it, opens with a rim up into a
 * Magma Burner standing on it or under a basin or boiler on top, a lone pipe stays open along its axis, and a junction
 * gets a casing. Its heat is in {@link BlazeBurnerBlock#HEAT_LEVEL}, the property basins and boilers read.
 */
public class HeatPipeBlock extends Block implements IBE<HeatPipeBlockEntity>, IWrenchable {
    private static final HeatPipeSide[] SIDE = {HeatPipeSide.NONE, HeatPipeSide.PIPE, HeatPipeSide.RIM};
    public static final EnumProperty<HeatPipeSide> DOWN = EnumProperty.create("down", HeatPipeSide.class, SIDE);
    public static final EnumProperty<HeatPipeSide> UP = EnumProperty.create("up", HeatPipeSide.class);
    public static final EnumProperty<HeatPipeSide> NORTH = EnumProperty.create("north", HeatPipeSide.class, SIDE);
    public static final EnumProperty<HeatPipeSide> SOUTH = EnumProperty.create("south", HeatPipeSide.class, SIDE);
    public static final EnumProperty<HeatPipeSide> WEST = EnumProperty.create("west", HeatPipeSide.class, SIDE);
    public static final EnumProperty<HeatPipeSide> EAST = EnumProperty.create("east", HeatPipeSide.class, SIDE);
    private static final VoxelShape CORE = Block.box(4, 4, 4, 12, 12, 12);
    private static final VoxelShape CASING = Block.box(3, 3, 3, 13, 13, 13);
    private final Function<BlockState, VoxelShape> shapes;

    public HeatPipeBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any().setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.NONE);
        for (Direction direction : Direction.values())
            state = state.setValue(side(direction), HeatPipeSide.NONE);
        registerDefaultState(state.setValue(NORTH, HeatPipeSide.RIM).setValue(SOUTH, HeatPipeSide.RIM));
        shapes = getShapeForEachState(HeatPipeBlock::makeShape);
    }

    public static EnumProperty<HeatPipeSide> side(Direction direction) {
        return switch (direction) {
            case DOWN -> DOWN;
            case UP -> UP;
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
        };
    }

    public static boolean open(BlockState state, Direction direction) {
        return state.getValue(side(direction)) != HeatPipeSide.NONE;
    }

    /** Whether a basin or boiler sits on it. */
    public static boolean heatsAbove(BlockState state) {
        return state.getValue(UP) == HeatPipeSide.TARGET;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, BlazeBurnerBlock.HEAT_LEVEL);
    }

    /** It glows as hot as its network. */
    public static int light(BlockState state) {
        return switch (state.getValue(BlazeBurnerBlock.HEAT_LEVEL)) {
            case SEETHING -> 10;
            case KINDLED, FADING -> 7;
            default -> 0;
        };
    }

    /** What a pipe heats: a basin or a boiler (any fluid tank) on top of it. */
    public static boolean heats(BlockState state) {
        return state.getBlock() instanceof BasinBlock || state.getBlock() instanceof FluidTankBlock;
    }

    /**
     * Its sides from what is around it: joined to pipes, open up into a burner standing on it or under a basin or
     * boiler. A pipe joined
     * on one side only runs straight on to an open end; a lone one stays open along {@code axis}, as Create's pipes.
     */
    private static BlockState shape(BlockState state, BlockGetter level, BlockPos pos, Direction.Axis axis) {
        int joins = 0;
        Direction joined = null;
        for (Direction direction : Direction.values()) {
            BlockState neighbor = level.getBlockState(pos.relative(direction));
            // a burner stands on the pipe: its sides are for feeding it, its top for what it heats itself
            HeatPipeSide side = HeatNetworks.isPipe(neighbor) ? HeatPipeSide.PIPE
                : direction != Direction.UP ? HeatPipeSide.NONE
                : HeatNetworks.isBurner(neighbor) ? HeatPipeSide.RIM
                : heats(neighbor) ? HeatPipeSide.TARGET : HeatPipeSide.NONE;
            state = state.setValue(side(direction), side);
            if (side != HeatPipeSide.NONE) {
                joins++;
                joined = direction;
            }
        }
        if (joins == 0) {
            Direction positive = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
            return state.setValue(side(positive), HeatPipeSide.RIM)
                .setValue(side(positive.getOpposite()), HeatPipeSide.RIM);
        }
        if (joins == 1)
            state = state.setValue(side(joined.getOpposite()), HeatPipeSide.RIM);
        return state;
    }

    /** The axis it is open along, to keep when it is left alone. */
    private static Direction.Axis axis(BlockState state) {
        for (Direction.Axis axis : Direction.Axis.values()) {
            Direction positive = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
            if (open(state, positive) && open(state, positive.getOpposite()))
                return axis;
        }
        for (Direction direction : Direction.values())
            if (open(state, direction))
                return direction.getAxis();
        return Direction.Axis.Y;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return shape(defaultBlockState(), context.getLevel(), context.getClickedPos(),
            context.getClickedFace().getAxis());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
        Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        return shape(state, level, pos, axis(state));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        // its network changes when it is placed or its sides change, not when only its heat does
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
            if (a.getValue(side(direction)) != b.getValue(side(direction)))
                return false;
        return true;
    }

    /** Create draws a casing round a pipe with more than two openings around one axis. */
    public static boolean casing(BlockState state) {
        for (Direction.Axis axis : Direction.Axis.values()) {
            int open = 0;
            for (Direction direction : Direction.values())
                if (direction.getAxis() != axis && open(state, direction))
                    open++;
            if (open > 2)
                return true;
        }
        return false;
    }

    private static VoxelShape makeShape(BlockState state) {
        VoxelShape shape = casing(state) ? CASING : CORE;
        for (Direction direction : Direction.values()) {
            HeatPipeSide side = state.getValue(side(direction));
            if (side == HeatPipeSide.NONE)
                continue;
            shape = Shapes.or(shape, box(direction, 4, 4, 0, 12, 12, 4));
            if (side != HeatPipeSide.PIPE)
                shape = Shapes.or(shape, box(direction, 3, 3, 0, 13, 13, 2));
        }
        return shape;
    }

    /** A box given as on the north side, turned to {@code direction}. */
    private static VoxelShape box(Direction direction, double x1, double y1, double z1, double x2, double y2,
        double z2) {
        return switch (direction) {
            case NORTH -> Block.box(x1, y1, z1, x2, y2, z2);
            case SOUTH -> Block.box(x1, y1, 16 - z2, x2, y2, 16 - z1);
            case WEST -> Block.box(z1, y1, x1, z2, y2, x2);
            case EAST -> Block.box(16 - z2, y1, x1, 16 - z1, y2, x2);
            case DOWN -> Block.box(x1, z1, y1, x2, z2, y2);
            case UP -> Block.box(x1, 16 - z2, y1, x2, 16 - z1, y2);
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
