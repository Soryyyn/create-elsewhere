package io.github.soryyyn.elsewhere.rift;

import com.zurrtum.create.api.equipment.goggles.IProxyHoveringInformation;
import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidInventoryProvider;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * One of the eight blocks of a Gloam Rift besides its front ({@link GloamRiftBlock}). It has no contents of its own:
 * items, Gloam, clicks and goggles go through to the front's block entity.
 */
public class GloamRiftEdgeBlock extends Block implements IBE<GloamRiftEdgeBlockEntity>, IWrenchable,
    IProxyHoveringInformation, ItemInventoryProvider<GloamRiftEdgeBlockEntity>,
    FluidInventoryProvider<GloamRiftEdgeBlockEntity> {
    public static final EnumProperty<RiftPart> PART = EnumProperty.create("part", RiftPart.class);
    public static final BooleanProperty OPEN = GloamRiftBlock.OPEN;

    public GloamRiftEdgeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(PART, RiftPart.CENTER).setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, OPEN);
    }

    /** Where the Rift's front is, or null when it is gone. */
    public static @Nullable BlockPos front(BlockGetter level, BlockPos pos, BlockState state) {
        if (!state.is(ElsewhereBlocks.GLOAM_RIFT_EDGE))
            return null;
        BlockPos center = state.getValue(PART).center(pos);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState there = level.getBlockState(center.relative(side));
            if (there.is(ElsewhereBlocks.GLOAM_RIFT) && there.getValue(GloamRiftBlock.FACING) == side)
                return center.relative(side);
        }
        return null;
    }

    static @Nullable GloamRiftBlockEntity rift(BlockGetter level, BlockPos pos, BlockState state) {
        BlockPos front = front(level, pos, state);
        return front != null && level.getBlockEntity(front) instanceof GloamRiftBlockEntity rift ? rift : null;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
        boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        BlockPos front = front(level, pos, state);
        if (front != null)
            level.destroyBlock(front, true);
    }

    /** In creative the Rift goes without dropping its item, whichever of its blocks is broken. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos front = front(level, pos, state);
        if (front != null && !level.isClientSide() && player.isCreative())
            level.destroyBlock(front, false);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
        Direction side, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        if (front(level, pos, state) == null)
            ticks.scheduleTick(pos, this, 1);
        return state;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (front(level, pos, state) == null)
            level.removeBlock(pos, false);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
        InsideBlockEffectApplier effects, boolean precise) {
        GloamRiftBlockEntity rift = rift(level, pos, state);
        if (rift != null && !level.isClientSide() && entity instanceof PackageEntity box)
            rift.swallow(box);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(PART, state.getValue(PART).rotate(rotation));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(PART, state.getValue(PART).mirror(mirror));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return GloamRiftShapes.of(state.getValue(PART));
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(ElsewhereItems.GLOAM_RIFT);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
        InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty())
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        GloamRiftBlockEntity rift = rift(level, pos, state);
        return rift == null ? InteractionResult.PASS : rift.gloam().useItem(level, pos, player, hand, stack);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
        BlockHitResult hit) {
        GloamRiftBlockEntity rift = rift(level, pos, state);
        return rift == null ? InteractionResult.PASS : rift.takeArrived(player);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        BlockPos front = front(context.getLevel(), context.getClickedPos(), state);
        if (front == null)
            return InteractionResult.PASS;
        return IWrenchable.super.onSneakWrenched(context.getLevel().getBlockState(front), new UseOnContext(
            context.getLevel(), context.getPlayer(), context.getHand(), context.getItemInHand(),
            new BlockHitResult(context.getClickLocation(), context.getClickedFace(), front, context.isInside())));
    }

    @Override
    public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
        BlockPos front = front(level, pos, state);
        return front == null ? pos : front;
    }

    @Override
    public @Nullable Container getInventory(LevelAccessor level, BlockPos pos, BlockState state,
        GloamRiftEdgeBlockEntity edge, @Nullable Direction side) {
        return edge.inventory(side);
    }

    @Override
    public @Nullable FluidInventory getFluidInventory(LevelAccessor level, BlockPos pos, BlockState state,
        GloamRiftEdgeBlockEntity edge, @Nullable Direction side) {
        return edge.gloam;
    }

    @Override
    public Class<GloamRiftEdgeBlockEntity> getBlockEntityClass() {
        return GloamRiftEdgeBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends GloamRiftEdgeBlockEntity> getBlockEntityType() {
        return ElsewhereBlockEntityTypes.GLOAM_RIFT_EDGE;
    }
}
