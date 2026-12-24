package io.github.soryyyn.elsewhere.depths.pressure;

import io.github.soryyyn.elsewhere.depths.CrystalRopeItem;
import io.github.soryyyn.elsewhere.depths.Depth;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * The crystal rope ({@link CrystalRopeItem}) round a piece of vacuum line, the longest last. Tied to one piece, a rope runs along all of the line
 * and on along what is added to it, as deep as it lets a Rope Pulley down. It holds the line in the void ({@link Stretch}), and pressure
 * goes any distance along it ({@link LineRun}).
 */
public enum LineRope implements StringRepresentable {
    NONE(Integer.MAX_VALUE), LITTORITE(Depth.LIGHTLESS.top), PELAGITE(Depth.EVENT_HORIZON.top), UMBRITE(Depth.BOTTOM);

    /** Ticks between two times that a rope is followed along its line. */
    static final int LOOKS = 20;

    public final int floor;

    LineRope(int floor) {
        this.floor = floor;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static LineRope of(ItemStack stack) {
        if (stack.getItem() instanceof CrystalRopeItem item)
            for (LineRope rope : values())
                if (rope.floor == item.floor)
                    return rope;
        return NONE;
    }

    /** Whether it reaches that deep. Out of the End it always does. */
    boolean holds(Level level, int y) {
        return this != NONE && (level.dimension() != Level.END || y >= floor);
    }

    /** Ties a rope to the line there, in place of the one that is nearest, which is given back. */
    static ItemStack tie(ServerLevel level, BlockPos pos, ItemStack rope) {
        VacuumLineBlockEntity knot = knot(level, pos);
        if (knot == null && level.getBlockEntity(pos) instanceof VacuumLineBlockEntity line)
            knot = line;
        if (knot == null)
            return rope;
        ItemStack old = knot.tie(rope);
        follow(level, pos);
        return old;
    }

    /** Takes the nearest rope off the line there. */
    static ItemStack untie(ServerLevel level, BlockPos pos) {
        VacuumLineBlockEntity knot = knot(level, pos);
        return knot == null ? ItemStack.EMPTY : tie(level, knot.getBlockPos(), ItemStack.EMPTY);
    }

    private static @Nullable VacuumLineBlockEntity knot(ServerLevel level, BlockPos pos) {
        for (BlockPos piece : VacuumLineBlock.line(level, pos))
            if (level.getBlockEntity(piece) instanceof VacuumLineBlockEntity line && !line.tied().isEmpty())
                return line;
        return null;
    }

    /** Runs the longest rope tied to that line along all of it, and off what is no longer joined to one. */
    static void follow(ServerLevel level, BlockPos from) {
        List<BlockPos> pieces = VacuumLineBlock.line(level, from);
        LineRope rope = NONE;
        boolean whole = pieces.size() < VacuumLineBlock.MOST;
        for (BlockPos piece : pieces) {
            if (level.getBlockEntity(piece) instanceof VacuumLineBlockEntity line && of(line.tied()).compareTo(rope) > 0)
                rope = of(line.tied());
            for (Direction side : Direction.values())
                whole &= !VacuumLineBlock.isOpenAt(level.getBlockState(piece), side) || level.isLoaded(piece.relative(side));
        }
        for (BlockPos piece : pieces) {
            BlockState state = level.getBlockState(piece);
            LineRope here = rope.holds(level, piece.getY()) ? rope : NONE, before = VacuumLineBlock.rope(state);
            // what it is tied to may be where no chunk is loaded
            if (here != before && (whole || here.compareTo(before) > 0))
                level.setBlock(piece, state.setValue(VacuumLineBlock.ROPE, here), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            if (level.getBlockEntity(piece) instanceof VacuumLineBlockEntity line)
                line.followed();
        }
    }
}
