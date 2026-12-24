package io.github.soryyyn.elsewhere.depths.pressure;

import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.depths.CableItem;
import io.github.soryyyn.elsewhere.depths.Depth;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * The cable ({@link CableItem}) round a piece of vacuum line. Tied to one piece, a cable runs along the line and down it, never up, round
 * {@link ElsewhereConfig#CABLE_SPANS} pieces and also round those that are added later, as deep as it lets a Rope Pulley down. It holds them in the
 * void ({@link Stretch}), and pressure goes any distance along it ({@link LineRun}). Where one ends, the next can be tied.
 */
public enum LineCable implements StringRepresentable {
    NONE(Integer.MAX_VALUE), LITTORITE(Depth.LIGHTLESS.top), PELAGITE(Depth.EVENT_HORIZON.top), UMBRITE(Depth.BOTTOM);

    /** Ticks between two times that a cable is followed along its line. */
    static final int LOOKS = 20;

    public final int floor;

    LineCable(int floor) {
        this.floor = floor;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static LineCable of(ItemStack stack) {
        if (stack.getItem() instanceof CableItem item)
            for (LineCable cable : values())
                if (cable.floor == item.floor)
                    return cable;
        return NONE;
    }

    /** Whether it reaches that deep. Out of the End it always does. */
    boolean holds(Level level, int y) {
        return this != NONE && (level.dimension() != Level.END || y >= floor);
    }

    /** The nearest piece without a cable from that one on, along the line and down it, that this one reaches. */
    @Nullable BlockPos next(Level level, BlockPos from) {
        for (BlockPos piece : walk(level, from, VacuumLineBlock.MOST, there -> holds(level, there.getY()))) {
            // a gondola lays several pieces between two looks of the cable above them
            if (bare(level, piece) && level instanceof ServerLevel server)
                for (Direction side : Direction.values())
                    if (side != Direction.DOWN && VacuumLineBlock.joins(level, piece, side) && knot(level, piece.relative(side)) instanceof VacuumLineBlockEntity knot)
                        follow(server, knot);
            if (bare(level, piece))
                return piece;
        }
        return null;
    }

    private static boolean bare(Level level, BlockPos piece) {
        return VacuumLineBlock.cable(level.getBlockState(piece)) == NONE && level.getBlockEntity(piece) instanceof VacuumLineBlockEntity line && line.tied().isEmpty();
    }

    /** The piece at which the cable round that one is tied. */
    private static @Nullable VacuumLineBlockEntity knot(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof VacuumLineBlockEntity line))
            return null;
        if (!line.tied().isEmpty())
            return line;
        return line.knot() != null && level.isLoaded(line.knot()) && level.getBlockEntity(line.knot()) instanceof VacuumLineBlockEntity knot && !knot.tied().isEmpty() ? knot : null;
    }

    /** Takes off the cable that is round that piece. */
    static ItemStack untie(ServerLevel level, BlockPos pos) {
        VacuumLineBlockEntity knot = knot(level, pos);
        if (knot == null)
            return ItemStack.EMPTY;
        ItemStack cable = knot.tied();
        knot.tie(ItemStack.EMPTY);
        return cable;
    }

    /** Winds the cable that is tied to that piece round as many as it spans. */
    static void follow(ServerLevel level, VacuumLineBlockEntity knot) {
        LineCable cable = of(knot.tied());
        BlockPos tied = knot.getBlockPos();
        List<BlockPos> pieces = walk(level, tied, ElsewhereConfig.CABLE_SPANS, there -> cable.holds(level, there.getY())
            && (VacuumLineBlock.cable(level.getBlockState(there)) == NONE || level.getBlockEntity(there) instanceof VacuumLineBlockEntity line && tied.equals(line.knot())));
        for (BlockPos piece : pieces)
            if (level.getBlockEntity(piece) instanceof VacuumLineBlockEntity line)
                line.wind(cable, tied);
        if (pieces.isEmpty())
            knot.wind(NONE, null);
    }

    /** Unwinds the cable that was tied there. */
    static void leave(ServerLevel level, BlockPos tied) {
        for (BlockPos piece : BlockPos.withinManhattan(tied, ElsewhereConfig.CABLE_SPANS))
            if (level.isLoaded(piece) && level.getBlockEntity(piece) instanceof VacuumLineBlockEntity line && tied.equals(line.knot()))
                line.wind(NONE, null);
    }

    /** The nearest pieces of the line from that one on, itself first, none further up than the one before it. */
    private static List<BlockPos> walk(Level level, BlockPos from, int most, Predicate<BlockPos> goes) {
        List<BlockPos> pieces = new ArrayList<>();
        if (goes.test(from))
            pieces.add(from);
        Set<BlockPos> seen = new HashSet<>(pieces);
        for (int i = 0; i < pieces.size(); i++)
            for (Direction side : Direction.values()) {
                BlockPos there = pieces.get(i).relative(side);
                if (pieces.size() < most && side != Direction.UP && !seen.contains(there) && VacuumLineBlock.joins(level, pieces.get(i), side) && goes.test(there)) {
                    seen.add(there);
                    pieces.add(there);
                }
            }
        return pieces;
    }
}
