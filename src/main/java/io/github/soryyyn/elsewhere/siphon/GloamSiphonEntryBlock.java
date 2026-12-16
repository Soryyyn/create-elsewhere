package io.github.soryyyn.elsewhere.siphon;

import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The block of a Gloam Siphon with its entry. It has no contents of its own and no item ({@link GloamSiphonBlock}). */
public class GloamSiphonEntryBlock extends SiphonPartBlock implements IBE<GloamSiphonEntryBlockEntity> {
    public GloamSiphonEntryBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
        boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        if (hasOther(level, pos, state))
            level.destroyBlock(other(pos, state), true);
    }

    /** Broken in creative or with the wrong tool the Siphon drops nothing, whichever of its blocks is broken. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && hasOther(level, pos, state)
            && (player.preventsBlockDrops() || !player.hasCorrectToolForDrops(state)))
            level.destroyBlock(other(pos, state), false);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
        Direction side, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        if (!hasOther(level, pos, state))
            ticks.scheduleTick(pos, this, 1);
        return state;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!hasOther(level, pos, state))
            level.removeBlock(pos, false);
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        BlockPos exit = other(context.getClickedPos(), state);
        if (!hasOther(context.getLevel(), context.getClickedPos(), state))
            return InteractionResult.PASS;
        return super.onSneakWrenched(context.getLevel().getBlockState(exit), new UseOnContext(context.getLevel(),
            context.getPlayer(), context.getHand(), context.getItemInHand(),
            new BlockHitResult(context.getClickLocation(), context.getClickedFace(), exit, context.isInside())));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return GloamSiphonShapes.entry(state.getValue(FACING));
    }

    @Override
    public Class<GloamSiphonEntryBlockEntity> getBlockEntityClass() {
        return GloamSiphonEntryBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends GloamSiphonEntryBlockEntity> getBlockEntityType() {
        return ElsewhereBlockEntityTypes.GLOAM_SIPHON_ENTRY;
    }
}
