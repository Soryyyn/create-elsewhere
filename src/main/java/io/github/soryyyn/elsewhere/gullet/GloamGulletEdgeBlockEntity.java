package io.github.soryyyn.elsewhere.gullet;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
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
 * and comes back as a new block entity. So this has slots of its own ({@link GulletFace}) that pass every call
 * on to the front as it is now, and are empty and closed while the front isn't there.
 */
public class GloamGulletEdgeBlockEntity extends SmartBlockEntity {
    private final List<SidedItemInventory> faces = GulletFace.of(this::gullet, worldPosition);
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
}
