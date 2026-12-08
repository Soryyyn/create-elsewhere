package io.github.soryyyn.sticky.belt;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.content.kinetics.belt.BeltBlock;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.BeltSlope;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * A Sticky Belt is Create's own belt with a honey coat: every segment's block entity carries the flag (kept with the
 * block, sent to the client). Items stick to it, so they ride it straight up and down too; it can't be dyed.
 */
public interface StickyBelt {
    boolean create_sticky$sticky();

    void create_sticky$setSticky(boolean sticky);

    /** The client rebuilds a belt's look when it turns sticky or plain: Create picks the belt's model only once. */
    static void setClientHook(Consumer<BeltBlockEntity> hook) {
        Holder.clientHook = hook;
    }

    static void clientChanged(BeltBlockEntity belt) {
        if (Holder.clientHook != null)
            Holder.clientHook.accept(belt);
    }

    static boolean isSticky(@Nullable BlockEntity be) {
        return be instanceof StickyBelt belt && belt.create_sticky$sticky();
    }

    static boolean isSticky(Level level, BlockPos pos) {
        return isSticky(level.getBlockEntity(pos));
    }

    /** A sticky belt going straight up: the case Create can't carry items on, and we can. */
    static boolean isStickyVertical(@Nullable BlockEntity be) {
        return isSticky(be) && be.getBlockState().is(AllBlocks.BELT)
            && be.getBlockState().getValue(BeltBlock.SLOPE) == BeltSlope.VERTICAL;
    }

    /** Which way a vertical belt's chain runs from its first segment (Create's "forward"): up or down. */
    static Direction forward(BlockState state) {
        return state.getValue(BeltBlock.HORIZONTAL_FACING).getAxisDirection() == Direction.AxisDirection.POSITIVE
            ? Direction.UP : Direction.DOWN;
    }

    /**
     * The face of a vertical belt that items ride: the one whose surface moves the way Create moves the items (Create
     * turns a shaft's spin into the same direction for every belt along an axis).
     */
    static Direction itemFace(BlockState state) {
        return Direction.get(Direction.AxisDirection.NEGATIVE, state.getValue(BeltBlock.HORIZONTAL_FACING).getAxis());
    }

    /** Which way items going up leave the top: over it to the far side from the face they ride, as round the pulley. */
    static Direction overSide(BlockState state) {
        return itemFace(state).getOpposite();
    }

    /** The highest block of a vertical belt, from its controller. */
    static BlockPos top(BeltBlockEntity controller) {
        return forward(controller.getBlockState()) == Direction.UP
            ? controller.getBlockPos().above(Math.max(controller.beltLength - 1, 0)) : controller.getBlockPos();
    }

    /** Where items going up end: the block beside the top, on the far side. They go into it, or land on top of it. */
    static BlockPos overTarget(BeltBlockEntity controller) {
        return top(controller).relative(overSide(controller.getBlockState()));
    }

    /** Marks (or clears) every segment of the belt through {@code pos}, walking its blocks: works before Create links them. */
    static void setChain(Level level, BlockPos pos, boolean sticky) {
        BlockPos start = pos;
        for (int limit = 1000; limit > 0; limit--) {
            BlockState state = level.getBlockState(start);
            if (!state.is(AllBlocks.BELT))
                return;
            BlockPos previous = BeltBlock.nextSegmentPosition(state, start, false);
            if (previous == null || !level.getBlockState(previous).is(AllBlocks.BELT))
                break;
            start = previous;
        }
        BlockPos current = start;
        for (int limit = 1000; current != null && limit > 0; limit--) {
            BlockState state = level.getBlockState(current);
            if (!state.is(AllBlocks.BELT))
                return;
            if (level.getBlockEntity(current) instanceof BeltBlockEntity belt && belt instanceof StickyBelt flag
                && flag.create_sticky$sticky() != sticky) {
                flag.create_sticky$setSticky(sticky);
                belt.setChanged();
                belt.sendData();
            }
            current = BeltBlock.nextSegmentPosition(state, current, true);
        }
    }

    final class Holder {
        @Nullable
        private static Consumer<BeltBlockEntity> clientHook;

        private Holder() {
        }
    }
}
