package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Holds negative pressure that pumps bring it, like a tank holds fluid. It never fills by itself. Receivers side by side
 * join into one tank, as Create's Fluid Tanks do ({@link VacuumReceiverBlockEntity}).
 */
public class VacuumReceiverBlock extends Block implements IBE<VacuumReceiverBlockEntity> {
    /** Where its gauge's needle stands: how hard its tank pulls, in whole atm. */
    public static final IntegerProperty ATM = IntegerProperty.create("atm", 0, (int) Pressure.DEEPEST);
    /** Whether it is the top or the bottom layer of its tank, which have the flanges. A receiver on its own is both. */
    public static final BooleanProperty TOP = BooleanProperty.create("top"), BOTTOM = BooleanProperty.create("bottom");
    public static final EnumProperty<Shape> SHAPE = EnumProperty.create("shape", Shape.class);

    public VacuumReceiverBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ATM, 0).setValue(TOP, true).setValue(BOTTOM, true).setValue(SHAPE, Shape.SINGLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ATM, TOP, BOTTOM, SHAPE);
    }

    /** It joins the tanks beside it on its first tick, after a placed item has given it what it held. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (oldState.getBlock() == state.getBlock() || movedByPiston)
            return;
        withBlockEntityDo(level, pos, VacuumReceiverBlockEntity::queueConnectivity);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(SHAPE, state.getValue(SHAPE).moved(rotation::rotate));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(SHAPE, state.getValue(SHAPE).moved(mirror::mirror));
    }

    @Override
    public Class<VacuumReceiverBlockEntity> getBlockEntityClass() {
        return VacuumReceiverBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends VacuumReceiverBlockEntity> getBlockEntityType() {
        return PressureBlocks.VACUUM_RECEIVER_ENTITY;
    }

    /** Which outer sides of its tank a block is on, seen from above: all four in a tank one block wide, none in the middle of one three wide. */
    public enum Shape implements StringRepresentable {
        SINGLE(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST),
        NORTH_WEST(Direction.NORTH, Direction.WEST),
        NORTH(Direction.NORTH),
        NORTH_EAST(Direction.NORTH, Direction.EAST),
        EAST(Direction.EAST),
        SOUTH_EAST(Direction.SOUTH, Direction.EAST),
        SOUTH(Direction.SOUTH),
        SOUTH_WEST(Direction.SOUTH, Direction.WEST),
        WEST(Direction.WEST),
        MIDDLE;

        private final Set<Direction> sides = EnumSet.noneOf(Direction.class);

        Shape(Direction... sides) {
            this.sides.addAll(Set.of(sides));
        }

        /** The shape of the block so far east and south of its tank's north-west corner, in a tank so wide. */
        public static Shape at(int east, int south, int width) {
            Set<Direction> sides = EnumSet.noneOf(Direction.class);
            if (south == 0)
                sides.add(Direction.NORTH);
            if (south == width - 1)
                sides.add(Direction.SOUTH);
            if (east == 0)
                sides.add(Direction.WEST);
            if (east == width - 1)
                sides.add(Direction.EAST);
            return of(sides);
        }

        private static Shape of(Set<Direction> sides) {
            for (Shape shape : values())
                if (shape.sides.equals(sides))
                    return shape;
            return MIDDLE;
        }

        Shape moved(UnaryOperator<Direction> move) {
            Set<Direction> moved = EnumSet.noneOf(Direction.class);
            for (Direction side : sides)
                moved.add(move.apply(side));
            return of(moved);
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
