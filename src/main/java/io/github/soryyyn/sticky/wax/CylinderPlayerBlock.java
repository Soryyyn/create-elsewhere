package io.github.soryyyn.sticky.wax;

import com.zurrtum.create.content.kinetics.base.HorizontalKineticBlock;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Plays a recorded Wax Cylinder (see {@link CylinderPlayerBlockEntity}); the shaft goes in at its back. */
public class CylinderPlayerBlock extends HorizontalKineticBlock implements IBE<CylinderPlayerBlockEntity> {
    public static final BooleanProperty LOADED = BooleanProperty.create("loaded");

    public CylinderPlayerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LOADED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(LOADED));
    }

    /** Placed beside a shaft, it turns its back to it (as Create's Cuckoo Clock does); else it faces the placer. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction shaft = getPreferredHorizontalFacing(context);
        if (shaft != null)
            return defaultBlockState().setValue(HORIZONTAL_FACING, shaft.getOpposite());
        return defaultBlockState().setValue(HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(HORIZONTAL_FACING).getOpposite();
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
        InteractionHand hand, BlockHitResult hit) {
        return onBlockEntityUseItemOn(level, pos, player2 -> player2.use(player, hand, stack));
    }

    @Override
    public Class<CylinderPlayerBlockEntity> getBlockEntityClass() {
        return CylinderPlayerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CylinderPlayerBlockEntity> getBlockEntityType() {
        return StickyBlockEntityTypes.CYLINDER_PLAYER;
    }
}
