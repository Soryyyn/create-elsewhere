package io.github.soryyyn.sticky.bendy;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllShapes;
import com.zurrtum.create.content.kinetics.base.DirectionalKineticBlock;
import com.zurrtum.create.content.kinetics.base.IRotate;
import com.zurrtum.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * A shaft end a Bendy Shaft hangs from: the shaft with a caged collar of slime on the end the cable leaves from ({@code FACING}). It turns
 * with the shaft behind it and with the coupling at the cable's other end. A wrench takes the cable down and turns
 * both ends back into plain shafts; breaking one end does the same and drops the cable.
 */
public class BendyCouplingBlock extends DirectionalKineticBlock implements IBE<BendyCouplingBlockEntity> {
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.values()) {
            // the caged collar: 12 px across, the last 6.5 px of the block on the cable's side
            double[] min = {2, 2, 2}, max = {14, 14, 14};
            int along = facing.getAxis().ordinal();
            boolean positive = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE;
            min[along] = positive ? 9.5 : 0;
            max[along] = positive ? 16 : 6.5;
            SHAPES.put(facing, Shapes.or(AllShapes.SIX_VOXEL_POLE.get(facing.getAxis()),
                Block.box(min[0], min[1], min[2], max[0], max[1], max[2])));
        }
    }

    public BendyCouplingBlock(Properties properties) {
        super(properties);
    }

    /** Whether a Bendy Shaft can hang from this face of the block at pos: a plain shaft's end with nothing turning on it. */
    public static boolean isFreeShaftEnd(LevelReader level, BlockPos pos, Direction face) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(AllBlocks.SHAFT) || state.getValue(RotatedPillarKineticBlock.AXIS) != face.getAxis())
            return false;
        BlockPos next = pos.relative(face);
        BlockState there = level.getBlockState(next);
        return !(there.getBlock() instanceof IRotate rotate && rotate.hasShaftTowards(level, next, there,
            face.getOpposite()));
    }

    /** The plain shaft this coupling was made from. */
    public static BlockState shaft(BlockState coupling) {
        return AllBlocks.SHAFT.defaultBlockState().setValue(RotatedPillarKineticBlock.AXIS,
            coupling.getValue(FACING).getAxis());
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    /** It joins the shaft behind it; the cable leaves the other end. */
    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING).getOpposite();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    /** Drawn turning by its renderer, with the cable. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(StickyItems.BENDY_SHAFT);
    }

    /** Takes the cable down: both ends turn back into shafts, the cable goes back to the player. */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide() && level.getBlockEntity(context.getClickedPos()) instanceof BendyCouplingBlockEntity
            coupling)
            coupling.takeDown(context.getPlayer());
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        return onWrenched(state, context);
    }

    @Override
    public Class<BendyCouplingBlockEntity> getBlockEntityClass() {
        return BendyCouplingBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends BendyCouplingBlockEntity> getBlockEntityType() {
        return StickyBlockEntityTypes.BENDY_COUPLING;
    }
}
