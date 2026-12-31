package io.github.soryyyn.elsewhere.client.pressure.station;

import com.zurrtum.create.content.contraptions.Contraption;
import com.zurrtum.create.content.trains.bogey.AbstractBogeyBlock;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What one sees of a wagon's blocks from its sides and from above, as the wagon sees them. */
final class Skin {
    /** Specks stand off it by that much, or half of each would be in the wall. */
    private static final double OFF = 0.04;
    /** The wheels of a bogey reach that far to its sides, below its block and up into it, in blocks. */
    private static final double WHEELS_WIDE = 1.05, WHEELS_DOWN = 0.88, WHEELS_UP = 0.15;
    private final List<Face> faces = new ArrayList<>();

    private Skin() {
    }

    static Skin of(Contraption contraption) {
        return of(contraption.getBlocks().keySet(), pos -> contraption.getBlocks().get(pos).state(), contraption.getContraptionWorld());
    }

    static Skin of(Iterable<BlockPos> wagon, Function<BlockPos, BlockState> states, BlockGetter level) {
        Map<Direction, Map<BlockPos, BlockPos>> outermost = new EnumMap<>(Direction.class);
        for (BlockPos pos : wagon)
            for (Direction side : Direction.values())
                if (side != Direction.DOWN)
                    outermost.computeIfAbsent(side, any -> new HashMap<>()).merge(pos.relative(side, -pos.get(side.getAxis()) * side.getAxisDirection().getStep()), pos,
                        (one, other) -> along(one, side) > along(other, side) ? one : other);
        Skin skin = new Skin();
        outermost.forEach((side, blocks) -> blocks.values().forEach(pos -> {
            BlockState state = states.apply(pos);
            VoxelShape shape = state.getShape(level, pos);
            if (state.getBlock() instanceof AbstractBogeyBlock<?> bogey)
                skin.add(wheels(bogey, state, pos), side);
            else if (!shape.isEmpty())
                skin.add(shape.bounds().move(pos), side);
        }));
        return skin;
    }

    /** As many of them as it is blocks big, so that every part of it gets as much. */
    private void add(AABB block, Direction side) {
        double big = switch (side.getAxis()) {
            case X -> block.getYsize() * block.getZsize();
            case Y -> block.getXsize() * block.getZsize();
            case Z -> block.getXsize() * block.getYsize();
        };
        for (int i = 0; i < Math.max(1, Math.round(big)); i++)
            faces.add(new Face(block, side));
    }

    private static AABB wheels(AbstractBogeyBlock<?> bogey, BlockState state, BlockPos pos) {
        double along = bogey.getWheelPointSpacing() / 2 + bogey.getWheelRadius();
        boolean x = state.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.X;
        Vec3 middle = Vec3.atBottomCenterOf(pos);
        return new AABB(middle.x - (x ? along : WHEELS_WIDE), middle.y - WHEELS_DOWN, middle.z - (x ? WHEELS_WIDE : along),
            middle.x + (x ? along : WHEELS_WIDE), middle.y + WHEELS_UP, middle.z + (x ? WHEELS_WIDE : along));
    }

    private static int along(BlockPos pos, Direction side) {
        return pos.get(side.getAxis()) * side.getAxisDirection().getStep();
    }

    /** Somewhere on it, or null if there is nothing to be on. */
    Spot any(RandomSource random) {
        return faces.isEmpty() ? null : faces.get(random.nextInt(faces.size())).any(random);
    }

    record Spot(Vec3 at, Vec3 out) {
    }

    private record Face(AABB block, Direction side) {
        Spot any(RandomSource random) {
            Vec3 out = side.getUnitVec3(), in = block.getMinPosition().add(random.nextDouble() * block.getXsize(), random.nextDouble() * block.getYsize(), random.nextDouble() * block.getZsize());
            Direction.Axis axis = side.getAxis();
            double edge = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? block.max(axis) + OFF : block.min(axis) - OFF;
            return new Spot(in.with(axis, edge), out);
        }
    }
}
