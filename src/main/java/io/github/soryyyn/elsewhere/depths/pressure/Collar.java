package io.github.soryyyn.elsewhere.depths.pressure;

import io.github.soryyyn.elsewhere.depths.Depth;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** The ring of crystal on a vacuum line that holds it against the pressure of the void, down to the depth its crystal is for. */
public enum Collar implements StringRepresentable {
    NONE(0), LITTORITE(Depth.LIGHTLESS.top), PELAGITE(Depth.EVENT_HORIZON.top), UMBRITE(Depth.BOTTOM);

    public final int floor;

    Collar(int floor) {
        this.floor = floor;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Whether it can hold a line there. Out of the End it always can. */
    public boolean holds(Level level, int y) {
        return this != NONE && (level.dimension() != Level.END || y >= floor);
    }

    public ItemStack item() {
        return switch (this) {
            case NONE -> ItemStack.EMPTY;
            case LITTORITE -> new ItemStack(PressureBlocks.LITTORITE_COLLAR);
            case PELAGITE -> new ItemStack(PressureBlocks.PELAGITE_COLLAR);
            case UMBRITE -> new ItemStack(PressureBlocks.UMBRITE_COLLAR);
        };
    }

    /** The nearest piece with a collar on the line that this one is part of, itself included, at most so many pieces away. */
    static @Nullable BlockPos nearest(Level level, BlockPos piece, int most) {
        Deque<BlockPos> ring = new ArrayDeque<>(Set.of(piece));
        Set<BlockPos> seen = new HashSet<>(ring);
        for (int away = 0; away <= most; away++)
            for (int left = ring.size(); left > 0; left--) {
                BlockPos pos = ring.poll();
                if (VacuumLineBlock.collar(level.getBlockState(pos)) != NONE)
                    return pos;
                for (Direction side : Direction.values())
                    if (VacuumLineBlock.joins(level, pos, side) && seen.add(pos.relative(side)))
                        ring.add(pos.relative(side));
            }
        return null;
    }
}
