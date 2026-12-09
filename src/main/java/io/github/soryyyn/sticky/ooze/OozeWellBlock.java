package io.github.soryyyn.sticky.ooze;

import com.zurrtum.create.content.kinetics.base.HorizontalKineticBlock;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import io.github.soryyyn.sticky.registry.StickyBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * The Ooze Well ({@link OozeWellBlockEntity}), a pumpjack 3 blocks long and 2 tall. This block is its crank box, at the
 * back: placed, the well reaches 2 blocks on away from the placer, the shaft goes in at the back of the crank box, and
 * pumps take what it pumps up at the wellhead in front. The other blocks are {@link OozeWellStructureBlock}s, placed a
 * tick later as Create places a Large Water Wheel's; if one can't be, the well breaks.
 */
public class OozeWellBlock extends HorizontalKineticBlock implements IBE<OozeWellBlockEntity> {

    public OozeWellBlock(Properties properties) {
        super(properties);
    }

    /** Facing the way the placer looks, if the 5 blocks it reaches into are free. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction front = context.getHorizontalDirection();
        return fits(context.getLevel(), context.getClickedPos(), front)
            ? defaultBlockState().setValue(HORIZONTAL_FACING, front) : null;
    }

    /** Whether a well with its crank box at {@code pos}, facing {@code front}, has room. */
    public static boolean fits(Level level, BlockPos pos, Direction front) {
        for (OozeWellPart part : OozeWellPart.values())
            if (part != OozeWellPart.CRANK && !level.getBlockState(part.from(pos, front)).canBeReplaced())
                return false;
        return true;
    }

    /** The block a part of a well facing {@code front} is. */
    public static BlockState structure(OozeWellPart part, Direction front) {
        if (part == OozeWellPart.WELLHEAD)
            return StickyBlocks.OOZE_WELLHEAD.defaultBlockState().setValue(OozeWellStructureBlock.FACING, front);
        return StickyBlocks.OOZE_WELL_PART.defaultBlockState().setValue(OozeWellStructureBlock.FACING, front)
            .setValue(OozeWellPartBlock.PART, part);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
        super.onPlace(state, level, pos, oldState, moving);
        if (!level.getBlockTicks().hasScheduledTick(pos, this))
            level.scheduleTick(pos, this, 1);
    }

    /** Fills in the rest of the well; breaks if something is in the way. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Direction front = state.getValue(HORIZONTAL_FACING);
        for (OozeWellPart part : OozeWellPart.values()) {
            if (part == OozeWellPart.CRANK)
                continue;
            BlockPos at = part.from(pos, front);
            BlockState required = structure(part, front);
            BlockState there = level.getBlockState(at);
            if (there == required)
                continue;
            if (!there.canBeReplaced()) {
                level.destroyBlock(pos, true);
                return;
            }
            level.setBlockAndUpdate(at, required);
        }
    }

    /** Gone, it takes its other blocks with it. */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moving) {
        super.affectNeighborsAfterRemoval(state, level, pos, moving);
        Direction front = state.getValue(HORIZONTAL_FACING);
        for (OozeWellPart part : OozeWellPart.values()) {
            BlockPos at = part.from(pos, front);
            if (part != OozeWellPart.CRANK && level.getBlockState(at) == structure(part, front))
                level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OozeWellPart.CRANK.shape(state.getValue(HORIZONTAL_FACING));
    }

    /** Turning it would leave its other blocks behind. */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return InteractionResult.PASS;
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
    public Class<OozeWellBlockEntity> getBlockEntityClass() {
        return OozeWellBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends OozeWellBlockEntity> getBlockEntityType() {
        return StickyBlockEntityTypes.OOZE_WELL;
    }
}
