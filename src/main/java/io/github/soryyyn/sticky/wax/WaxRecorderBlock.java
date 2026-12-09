package io.github.soryyyn.sticky.wax;

import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Records a Linked Controller onto a blank Wax Cylinder (see {@link WaxRecorderBlockEntity}). */
public class WaxRecorderBlock extends HorizontalDirectionalBlock implements IBE<WaxRecorderBlockEntity> {
    public static final BooleanProperty LOADED = BooleanProperty.create("loaded");
    public static final BooleanProperty RECORDING = BooleanProperty.create("recording");

    public WaxRecorderBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, net.minecraft.core.Direction.NORTH)
            .setValue(LOADED, false).setValue(RECORDING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LOADED, RECORDING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
        InteractionHand hand, BlockHitResult hit) {
        return onBlockEntityUseItemOn(level, pos, recorder -> recorder.use(player, hand, stack));
    }

    @Override
    public Class<WaxRecorderBlockEntity> getBlockEntityClass() {
        return WaxRecorderBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends WaxRecorderBlockEntity> getBlockEntityType() {
        return StickyBlockEntityTypes.WAX_RECORDER;
    }
}
