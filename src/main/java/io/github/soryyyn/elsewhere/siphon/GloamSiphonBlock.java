package io.github.soryyyn.elsewhere.siphon;

import com.zurrtum.create.api.schematic.state.SchematicStateFilter;
import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A Gloam Siphon: a Gloam Gullet for liquids, in any of the six directions. It is a sender, with an opening that liquid
 * goes into, or a receiver, with a spout that it comes out of. A wrench makes one the other.
 */
public class GloamSiphonBlock extends Block implements IBE<GloamSiphonBlockEntity>, IWrenchable, SchematicStateFilter {
    /** Where its mouth is: the opening or the spout. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN, RECEIVES = BooleanProperty.create("receives");

    public GloamSiphonBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP).setValue(OPEN, false)
            .setValue(RECEIVES, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, RECEIVES);
    }

    /**
     * A receiver's spout points at the block it is placed against, a sender's opening away from it; sneaking turns it
     * round. The item knows which of the two it is if another Siphon was copied to it.
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        SiphonSettings copied = context.getItemInHand().get(ElsewhereDataComponents.SIPHON_SETTINGS);
        boolean receives = copied != null && copied.receives();
        Direction face = context.getClickedFace();
        return defaultBlockState().setValue(RECEIVES, receives)
            .setValue(FACING, receives == context.isSecondaryUseActive() ? face : face.getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        SiphonSettings copied = stack.get(ElsewhereDataComponents.SIPHON_SETTINGS);
        if (copied != null && !level.isClientSide())
            withBlockEntityDo(level, pos, siphon -> siphon.apply(copied));
    }

    /** A printed Siphon has no Gloam yet. */
    @Override
    public BlockState filterStates(@Nullable BlockEntity be, BlockState state) {
        return state.setValue(OPEN, false);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
        InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty())
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        return onBlockEntityUseItemOn(level, pos, siphon -> siphon.useItem(player, hand, stack));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
        BlockHitResult hit) {
        return onBlockEntityUse(level, pos, siphon -> siphon.openScreen(player));
    }

    /** Makes a sender a receiver and back. Its mouth stays where it is, so that pipes stay joined to it. */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!level.isClientSide()) {
            withBlockEntityDo(level, pos, siphon -> siphon.setReceiver(!siphon.isReceiver()));
            IWrenchable.playRotateSound(level, pos);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return GloamSiphonShapes.of(state.getValue(FACING), state.getValue(RECEIVES));
    }

    @Override
    public Class<GloamSiphonBlockEntity> getBlockEntityClass() {
        return GloamSiphonBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends GloamSiphonBlockEntity> getBlockEntityType() {
        return ElsewhereBlockEntityTypes.GLOAM_SIPHON;
    }
}
