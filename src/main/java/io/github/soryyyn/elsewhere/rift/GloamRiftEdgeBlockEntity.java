package io.github.soryyyn.elsewhere.rift;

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
 * Takes in and hands out what its Rift's front block holds. Create's chutes, arms and pipes keep the inventory they
 * found at a block for as long as that block's chunk is loaded, while the front may be in another chunk that unloads
 * and comes back as a new block entity. So this has slots ({@link RiftFace}) and a tank of its own that pass every call on
 * to the front as it is now, and are empty and closed while the front isn't there.
 */
public class GloamRiftEdgeBlockEntity extends SmartBlockEntity {
    private final List<SidedItemInventory> faces = RiftFace.of(this::rift, worldPosition);
    public final SidedFluidInventory gloam = new Gloam();
    private @Nullable GloamRiftBlockEntity rift;

    public GloamRiftEdgeBlockEntity(BlockPos pos, BlockState state) {
        super(ElsewhereBlockEntityTypes.GLOAM_RIFT_EDGE, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        behaviours.add(new DirectBeltInputBehaviour(this).setInsertionHandler((item, side, simulate) -> {
            GloamRiftBlockEntity rift = rift();
            return rift == null ? item.stack : rift.insert(worldPosition, item, side, simulate);
        }));
    }

    /** The Rift's slots at one side of this block. */
    public SidedItemInventory inventory(@Nullable Direction side) {
        return RiftFace.at(faces, side);
    }

    /** The Rift this block is part of, or null while its front is gone or not loaded. */
    private @Nullable GloamRiftBlockEntity rift() {
        if (rift != null && !rift.isRemoved())
            return rift;
        rift = null;
        if (level == null || isRemoved())
            return null;
        BlockPos center = getBlockState().getValue(GloamRiftEdgeBlock.PART).center(worldPosition);
        for (Direction side : Direction.Plane.HORIZONTAL)
            if (!level.isLoaded(center.relative(side)))
                return null;
        return rift = GloamRiftEdgeBlock.rift(level, worldPosition, getBlockState());
    }

    private final class Gloam implements SidedFluidInventory {
        private static final int[] SLOTS = {0};

        @Override
        public int size() {
            return 1;
        }

        @Override
        public FluidStack getStack(int slot) {
            GloamRiftBlockEntity rift = rift();
            return rift == null ? FluidStack.EMPTY : rift.gloam().getStack(slot);
        }

        @Override
        public void setStack(int slot, FluidStack stack) {
            GloamRiftBlockEntity rift = rift();
            if (rift != null)
                rift.gloam().setStack(slot, stack);
        }

        @Override
        public void markDirty() {
            GloamRiftBlockEntity rift = rift();
            if (rift != null)
                rift.gloam().markDirty();
        }

        @Override
        public int getMaxAmountPerStack() {
            GloamRiftBlockEntity rift = rift();
            return rift == null ? 0 : rift.gloam().getMaxAmountPerStack();
        }

        @Override
        public FluidStack onExtract(FluidStack stack) {
            GloamRiftBlockEntity rift = rift();
            return rift == null ? stack : rift.gloam().onExtract(stack);
        }

        @Override
        public boolean isValid(int slot, FluidStack stack) {
            GloamRiftBlockEntity rift = rift();
            return rift != null && rift.gloam().isValid(slot, stack);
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
