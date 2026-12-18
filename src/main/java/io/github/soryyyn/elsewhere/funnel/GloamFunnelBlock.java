package io.github.soryyyn.elsewhere.funnel;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.logistics.funnel.BeltFunnelBlock;
import com.zurrtum.create.content.logistics.funnel.FunnelBlockEntity;
import com.zurrtum.create.content.schematics.requirement.ItemRequirement;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * A Gloam Funnel: it swallows items off the belt or depot below it, and the one it is linked to spits them out. To Create
 * it is one of its belt funnels, so belts and depots give it their items as they do to those.
 */
public class GloamFunnelBlock extends BeltFunnelBlock {
    public GloamFunnelBlock(Properties properties) {
        super(AllBlocks.BRASS_FUNNEL, properties);
    }

    /** Its mouth is turned to the player. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        Direction facing = clicked.getAxis().isHorizontal() ? clicked : context.getHorizontalDirection().getOpposite();
        BlockPos pos = context.getClickedPos();
        BlockState state = super.getStateForPlacement(context).setValue(HORIZONTAL_FACING, facing)
            .setValue(SHAPE, getShapeForPosition(context.getLevel(), pos, facing, false));
        return turned(state, context.getLevel(), pos, false);
    }

    /**
     * The state as it has to be for one that spits out or swallows. At the side of a belt that is its shape. Across a belt
     * it is the way it faces: with the belt, or against it.
     */
    static BlockState turned(BlockState state, BlockGetter level, BlockPos pos, boolean receives) {
        Shape shape = state.getValue(SHAPE);
        if (shape == Shape.PUSHING || shape == Shape.PULLING)
            return state.setValue(SHAPE, receives ? Shape.PUSHING : Shape.PULLING);
        if (!(level.getBlockEntity(pos.below()) instanceof BeltBlockEntity belt) || belt.getSpeed() == 0)
            return state;
        Direction along = belt.getMovementFacing();
        return state.setValue(HORIZONTAL_FACING, receives ? along : along.getOpposite());
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return isOnValidBelt(state, level, pos);
    }

    /** Create's turn into a funnel on a wall without a belt. This one breaks. */
    @Override
    public BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
        Direction direction, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        if (!canSurvive(state, level, pos))
            return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbour, random);
    }

    /** Create's funnels keep theirs when they turn into one another. */
    @Override
    protected boolean shouldChangedStateKeepBlockEntity(BlockState oldState) {
        return false;
    }

    /** The one that swallowed now spits out, and the other way round. */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof GloamFunnelBlockEntity funnel && funnel.turn())
            IWrenchable.playRotateSound(level, pos);
        return InteractionResult.SUCCESS;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(this);
    }

    @Override
    public ItemRequirement getRequiredItems(BlockState state, @Nullable BlockEntity be) {
        return new ItemRequirement(ItemRequirement.ItemUseType.CONSUME, asItem());
    }

    @Override
    public BlockEntityType<? extends FunnelBlockEntity> getBlockEntityType() {
        return ElsewhereBlockEntityTypes.GLOAM_FUNNEL;
    }
}
