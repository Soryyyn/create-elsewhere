package io.github.soryyyn.sticky.ooze;

import com.zurrtum.create.api.equipment.goggles.IProxyHoveringInformation;
import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import io.github.soryyyn.sticky.registry.StickyBlocks;
import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A block of an Ooze Well other than its crank box ({@link OozeWellBlock}), as Create's Large Water Wheel fills its
 * space: it drops nothing and breaks the whole well when broken, goggles and wrenches on it act on the crank box, and
 * it goes away when the crank box does. Which part it is says where the crank box is.
 */
public abstract class OozeWellStructureBlock extends Block implements IWrenchable, IProxyHoveringInformation {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    protected OozeWellStructureBlock(Properties properties) {
        super(properties);
    }

    public abstract OozeWellPart part(BlockState state);

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FACING));
    }

    public BlockPos crank(BlockPos pos, BlockState state) {
        return part(state).crank(pos, state.getValue(FACING));
    }

    /** Whether the crank box this belongs to is still there, facing the same way. */
    public boolean stillValid(BlockGetter level, BlockPos pos, BlockState state) {
        if (!state.is(this))
            return false;
        BlockState crank = level.getBlockState(crank(pos, state));
        return crank.is(StickyBlocks.OOZE_WELL) && crank.getValue(OozeWellBlock.HORIZONTAL_FACING) == state.getValue(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return part(state).shape(state.getValue(FACING));
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(StickyItems.OOZE_WELL);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return InteractionResult.PASS;
    }

    /** Picking it up with a wrench picks up the whole well. */
    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (stillValid(level, pos, state)) {
            BlockPos crank = crank(pos, state);
            context = new UseOnContext(level, context.getPlayer(), context.getHand(), context.getItemInHand(),
                new BlockHitResult(context.getClickLocation(), context.getClickedFace(), crank, context.isInside()));
            state = level.getBlockState(crank);
        }
        return IWrenchable.super.onSneakWrenched(state, context);
    }

    /** Broken, it takes the well with it (which drops itself). */
    @Override
    public void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moving) {
        if (stillValid(level, pos, state))
            level.destroyBlock(crank(pos, state), true);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (stillValid(level, pos, state)) {
            BlockPos crank = crank(pos, state);
            level.destroyBlockProgress(crank.hashCode(), crank, -1);
            if (!level.isClientSide() && player.isCreative())
                level.destroyBlock(crank, false);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
        Direction direction, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        if (!stillValid(level, pos, state))
            ticks.scheduleTick(pos, this, 1);
        return state;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!stillValid(level, pos, state))
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
    }

    @Override
    public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
        return stillValid(level, pos, state) ? crank(pos, state) : pos;
    }
}
