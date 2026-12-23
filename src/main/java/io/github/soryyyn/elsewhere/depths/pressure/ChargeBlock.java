package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;

/** A Void Lung with a Pelagite Shard for a fuse. A redstone signal sets it off: it caves in, and the blocks around it with it. */
public class ChargeBlock extends Block implements IBE<ChargeBlockEntity> {
    public static final IntegerProperty ATM = VoidLungBlock.ATM;
    /** While it is, its renderer draws all of it, as it trembles. */
    public static final BooleanProperty SET_OFF = BooleanProperty.create("set_off");

    public ChargeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ATM, 0).setValue(SET_OFF, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ATM, SET_OFF);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        if (level.hasNeighborSignal(pos))
            withBlockEntityDo(level, pos, ChargeBlockEntity::setOff);
    }

    @Override
    public Class<ChargeBlockEntity> getBlockEntityClass() {
        return ChargeBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ChargeBlockEntity> getBlockEntityType() {
        return PressureBlocks.CHARGE_ENTITY;
    }
}
