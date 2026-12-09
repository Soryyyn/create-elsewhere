package io.github.soryyyn.sticky.ooze;

import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidInventoryProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** The Ooze Well's wellhead, at its front: pumps and pipes take what the well pumped up from here, from any side. */
public class OozeWellheadBlock extends OozeWellStructureBlock implements FluidInventoryProvider<OozeWellBlockEntity> {
    public OozeWellheadBlock(Properties properties) {
        super(properties);
    }

    @Override
    public OozeWellPart part(BlockState state) {
        return OozeWellPart.WELLHEAD;
    }

    /** The crank box's tank: the wellhead has no block entity of its own. */
    @Override
    public @Nullable FluidInventory getFluidInventory(@Nullable BlockState state, LevelAccessor level, BlockPos pos,
        @Nullable BlockEntity blockEntity, @Nullable Direction side) {
        if (state == null)
            state = level.getBlockState(pos);
        if (!stillValid(level, pos, state))
            return null;
        return level.getBlockEntity(crank(pos, state)) instanceof OozeWellBlockEntity well ? well.tank : null;
    }

    @Override
    public @Nullable FluidInventory getFluidInventory(LevelAccessor level, BlockPos pos, BlockState state,
        OozeWellBlockEntity well, @Nullable Direction side) {
        return well.tank;
    }

    @Override
    public Class<OozeWellBlockEntity> getBlockEntityClass() {
        return OozeWellBlockEntity.class;
    }
}
