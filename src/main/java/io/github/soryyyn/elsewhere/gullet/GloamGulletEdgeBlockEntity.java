package io.github.soryyyn.elsewhere.gullet;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import com.zurrtum.create.infrastructure.fluids.SidedFluidInventory;
import com.zurrtum.create.infrastructure.items.SidedItemInventory;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Takes in and hands out what its Gullet's front block holds. Create's chutes, arms and pipes keep the inventory they
 * found at a block for as long as that block's chunk is loaded, while the front may be in another chunk that unloads
 * and comes back as a new block entity. So this has slots ({@link GulletFace}) and a tank of its own that pass every call on
 * to the front as it is now, and are empty and closed while the front isn't there.
 */
public class GloamGulletEdgeBlockEntity extends SmartBlockEntity {
    private final List<SidedItemInventory> faces = GulletFace.of(this::gullet, worldPosition);
    public final SidedFluidInventory gloam = new Gloam();
    private @Nullable GloamGulletBlockEntity gullet;

    public GloamGulletEdgeBlockEntity(BlockPos pos, BlockState state) {
        super(ElsewhereBlockEntityTypes.GLOAM_GULLET_EDGE, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        behaviours.add(new DirectBeltInputBehaviour(this).setInsertionHandler((item, side, simulate) -> {
            GloamGulletBlockEntity gullet = gullet();
            return gullet == null ? item.stack : gullet.insert(worldPosition, item, side, simulate);
        }));
    }

    /** The Gullet's slots at one side of this block. */
    public SidedItemInventory inventory(@Nullable Direction side) {
        return GulletFace.at(faces, side);
    }

    /** The Gullet this block is part of, or null while its front is gone or not loaded. */
    private @Nullable GloamGulletBlockEntity gullet() {
        if (gullet != null && !gullet.isRemoved())
            return gullet;
        gullet = null;
        if (level == null || isRemoved())
            return null;
        BlockPos center = getBlockState().getValue(GloamGulletEdgeBlock.PART).center(worldPosition);
        for (Direction side : Direction.Plane.HORIZONTAL)
            if (!level.isLoaded(center.relative(side)))
                return null;
        return gullet = GloamGulletEdgeBlock.gullet(level, worldPosition, getBlockState());
    }

    private final class Gloam implements SidedFluidInventory {
        private static final int[] SLOTS = {0};

        @Override
        public int size() {
            return 1;
        }

        @Override
        public FluidStack getStack(int slot) {
            GloamGulletBlockEntity gullet = gullet();
            return gullet == null ? FluidStack.EMPTY : gullet.gloam().getStack(slot);
        }

        @Override
        public void setStack(int slot, FluidStack stack) {
            GloamGulletBlockEntity gullet = gullet();
            if (gullet != null)
                gullet.gloam().setStack(slot, stack);
        }

        @Override
        public void markDirty() {
            GloamGulletBlockEntity gullet = gullet();
            if (gullet != null)
                gullet.gloam().markDirty();
        }

        @Override
        public int getMaxAmountPerStack() {
            GloamGulletBlockEntity gullet = gullet();
            return gullet == null ? 0 : gullet.gloam().getMaxAmountPerStack();
        }

        @Override
        public FluidStack onExtract(FluidStack stack) {
            GloamGulletBlockEntity gullet = gullet();
            return gullet == null ? stack : gullet.gloam().onExtract(stack);
        }

        @Override
        public boolean isValid(int slot, FluidStack stack) {
            GloamGulletBlockEntity gullet = gullet();
            return gullet != null && gullet.gloam().isValid(slot, stack);
        }

        @Override
        public int[] getAvailableSlots(@Nullable Direction side) {
            return SLOTS;
        }

        @Override
        public boolean canInsert(int slot, FluidStack stack, @Nullable Direction side) {
            return isValid(slot, stack);
        }

        @Override
        public boolean canExtract(int slot, FluidStack stack, @Nullable Direction side) {
            return false;
        }
    }
}
