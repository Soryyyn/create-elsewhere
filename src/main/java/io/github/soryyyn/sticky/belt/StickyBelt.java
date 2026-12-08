package io.github.soryyyn.sticky.belt;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.content.kinetics.belt.BeltBlock;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.BeltSlope;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * A Sticky Belt is Create's own belt coated with honey or slime (a honey bottle or slimeball on it, like a dye; water
 * washes it off): every segment's block entity carries the coat (kept with the block, sent to the client). Items stick
 * to it, so they ride it straight up and down too, and under it the other way ({@link StickyUnderside}); it can't be
 * dyed.
 */
public interface StickyBelt {
    BeltCoat create_sticky$coat();

    void create_sticky$setCoat(BeltCoat coat);

    /** The items stuck under the belt; only the controller holds them. */
    StickyUnderside create_sticky$underside();

    /** The client rebuilds a belt's look when it turns sticky or plain: Create picks the belt's model only once. */
    static void setClientHook(Consumer<BeltBlockEntity> hook) {
        Holder.clientHook = hook;
    }

    static void clientChanged(BeltBlockEntity belt) {
        if (Holder.clientHook != null)
            Holder.clientHook.accept(belt);
    }

    static boolean isSticky(@Nullable BlockEntity be) {
        return be instanceof StickyBelt belt && belt.create_sticky$coat() != BeltCoat.NONE;
    }

    static BeltCoat coat(@Nullable BlockEntity be) {
        return be instanceof StickyBelt belt ? belt.create_sticky$coat() : BeltCoat.NONE;
    }

    /** The underside of the sticky belt through this segment, from its controller; null if not sticky or unlinked. */
    @Nullable
    static StickyUnderside underside(@Nullable BlockEntity be) {
        if (!isSticky(be) || !(be instanceof BeltBlockEntity belt))
            return null;
        BeltBlockEntity controller = belt.isController() ? belt : belt.getControllerBE();
        return controller instanceof StickyBelt sticky && controller.beltLength > 0 ? sticky.create_sticky$underside() : null;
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

    /** The face of a vertical belt a lane rides: the items' face on top, the one behind it underneath. */
    static Direction laneFace(BlockState state, boolean under) {
        return under ? itemFace(state).getOpposite() : itemFace(state);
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

    /** Coats (or clears) every segment of the belt through {@code pos}, walking its blocks: works before Create links them. */
    static void setChain(Level level, BlockPos pos, BeltCoat coat) {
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
                && flag.create_sticky$coat() != coat) {
                if (coat == BeltCoat.NONE && belt.isController())
                    flag.create_sticky$underside().dropAll();
                flag.create_sticky$setCoat(coat);
                if (coat != BeltCoat.NONE)
                    belt.color = Optional.empty();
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
