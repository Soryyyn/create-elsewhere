package io.github.soryyyn.elsewhere.rift;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import com.zurrtum.create.infrastructure.fluids.SidedFluidInventory;
import com.zurrtum.create.infrastructure.items.SidedItemInventory;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Takes in and hands out what its Rift's front block holds. Create's chutes, arms and pipes keep the inventory they
 * found at a block for as long as that block's chunk is loaded, while the front may be in another chunk that unloads
 * and comes back as a new block entity. So this has an {@link #inventory} and a tank of its own that pass every call on
 * to the front as it is now, and are empty and closed while the front isn't there.
 */
public class GloamRiftEdgeBlockEntity extends SmartBlockEntity {
    public final SidedItemInventory inventory = new Items();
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

    private final class Items implements SidedItemInventory {
        private static final int[] SLOTS = IntStream.range(0, RiftInventory.SIZE).toArray();

        @Override
        public int getContainerSize() {
            return RiftInventory.SIZE;
        }

        @Override
        public ItemStack getItem(int slot) {
            GloamRiftBlockEntity rift = rift();
            return rift == null ? ItemStack.EMPTY : rift.inventory.getItem(slot);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            GloamRiftBlockEntity rift = rift();
            if (rift != null)
                rift.inventory.setItem(slot, stack);
        }

        @Override
        public void setChanged() {
            GloamRiftBlockEntity rift = rift();
            if (rift != null)
                rift.inventory.setChanged();
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return stack.getMaxStackSize();
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            GloamRiftBlockEntity rift = rift();
            return rift != null && rift.inventory.canPlaceItem(slot, stack);
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return SLOTS;
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
            GloamRiftBlockEntity rift = rift();
            return rift != null && rift.inventory.canPlaceItemThroughFace(slot, stack, side);
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            GloamRiftBlockEntity rift = rift();
            return rift != null && rift.inventory.canTakeItemThroughFace(slot, stack, side);
        }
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
