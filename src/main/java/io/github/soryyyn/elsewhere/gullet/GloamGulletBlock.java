package io.github.soryyyn.elsewhere.gullet;

import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidInventoryProvider;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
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
 * A Gloam Gullet: a square basin over 3x3 blocks. This is the block in the middle of its front, with the frequency slots
 * and the mode; it faces whoever placed it and puts the other eight ({@link GloamGulletEdgeBlock}) down behind it.
 * Breaking any of them breaks them all.
 */
public class GloamGulletBlock extends Block implements IBE<GloamGulletBlockEntity>, IWrenchable,
    ItemInventoryProvider<GloamGulletBlockEntity>, FluidInventoryProvider<GloamGulletBlockEntity> {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    public GloamGulletBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN);
    }

    public static BlockPos center(BlockPos pos, BlockState state) {
        return pos.relative(state.getValue(FACING).getOpposite());
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        if (blocked(context).isEmpty())
            return placed(context);
        if (context.getPlayer() != null && context.getLevel().isClientSide())
            context.getPlayer().sendOverlayMessage(
                Component.translatable("create_elsewhere.gullet.no_room").withStyle(ChatFormatting.RED));
        return null;
    }

    private static BlockState placed(BlockPlaceContext context) {
        return ElsewhereBlocks.GLOAM_GULLET.defaultBlockState()
            .setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    /** The nine blocks a Gullet would be there, open. */
    public static Map<BlockPos, BlockState> blocks(BlockPlaceContext context) {
        BlockState front = placed(context).setValue(OPEN, true);
        BlockPos center = center(context.getClickedPos(), front);
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        for (GulletPart part : GulletPart.values())
            blocks.put(part.from(center), edge(part).setValue(OPEN, true));
        blocks.put(context.getClickedPos(), front);
        return blocks;
    }

    /** Which of the nine blocks a Gullet can't take up there. */
    public static List<BlockPos> blocked(BlockPlaceContext context) {
        BlockPos center = center(context.getClickedPos(), placed(context));
        return Arrays.stream(GulletPart.values()).filter(part -> !hasRoom(context, part.from(center), edge(part)))
            .map(part -> part.from(center)).toList();
    }

    /** What the game checks only for the clicked block. */
    private static boolean hasRoom(BlockPlaceContext context, BlockPos pos, BlockState edge) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        return (pos.equals(context.getClickedPos()) || level.getBlockState(pos).canBeReplaced())
            && level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos)
            && (player == null || level.mayInteract(player, pos))
            && level.isUnobstructed(edge, pos, CollisionContext.placementContext(player));
    }

    private static BlockState edge(GulletPart part) {
        return ElsewhereBlocks.GLOAM_GULLET_EDGE.defaultBlockState().setValue(GloamGulletEdgeBlock.PART, part);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this))
            level.scheduleTick(pos, this, 1);
    }

    /**
     * Puts down the blocks that are missing. Not in {@link #onPlace}: a schematic, a structure or a clone places the
     * others itself, in any order, before or after this one.
     */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos center = center(pos, state);
        List<GulletPart> missing = Arrays.stream(GulletPart.values())
            .filter(part -> !part.from(center).equals(pos) && !isEdge(level.getBlockState(part.from(center)), part))
            .toList();
        if (missing.stream().allMatch(part -> level.getBlockState(part.from(center)).canBeReplaced()))
            missing.forEach(part -> level.setBlockAndUpdate(part.from(center),
                edge(part).setValue(OPEN, state.getValue(OPEN))));
        else
            level.destroyBlock(pos, true);
    }

    private static boolean isEdge(BlockState state, GulletPart part) {
        return state.is(ElsewhereBlocks.GLOAM_GULLET_EDGE) && state.getValue(GloamGulletEdgeBlock.PART) == part;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
        InsideBlockEffectApplier effects, boolean precise) {
        GloamGulletBlockEntity gullet = getBlockEntity(level, pos);
        if (gullet != null && !level.isClientSide() && entity instanceof PackageEntity box)
            gullet.swallow(box);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
        boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        BlockPos center = center(pos, state);
        for (GulletPart part : GulletPart.values())
            if (isEdge(level.getBlockState(part.from(center)), part))
                level.removeBlock(part.from(center), false);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return GloamGulletShapes.of(GulletPart.of(state.getValue(FACING)));
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
        InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty())
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        return onBlockEntityUseItemOn(level, pos, gullet -> gullet.gloam().useItem(level, pos, player, hand, stack));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
        BlockHitResult hit) {
        return onBlockEntityUse(level, pos, gullet -> gullet.takeArrived(player));
    }

    /** Turning only this block would tear it from the other eight. */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return InteractionResult.PASS;
    }

    @Override
    public @Nullable Container getInventory(LevelAccessor level, BlockPos pos, BlockState state,
        GloamGulletBlockEntity gullet, @Nullable Direction side) {
        return gullet.inventory(side);
    }

    @Override
    public @Nullable FluidInventory getFluidInventory(LevelAccessor level, BlockPos pos, BlockState state,
        GloamGulletBlockEntity gullet, @Nullable Direction side) {
        return gullet.gloam();
    }

    @Override
    public Class<GloamGulletBlockEntity> getBlockEntityClass() {
        return GloamGulletBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends GloamGulletBlockEntity> getBlockEntityType() {
        return ElsewhereBlockEntityTypes.GLOAM_GULLET;
    }
}
