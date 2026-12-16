package io.github.soryyyn.elsewhere.siphon;

import com.zurrtum.create.api.equipment.goggles.IProxyHoveringInformation;
import com.zurrtum.create.api.schematic.state.SchematicStateFilter;
import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlock;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * One of the two blocks of a Gloam Siphon: its exit ({@link GloamSiphonBlock}), which keeps everything, or its entry
 * ({@link GloamSiphonEntryBlock}). Clicks and goggles on either go to the exit's block entity.
 */
public abstract class SiphonPartBlock extends Block implements IWrenchable, IProxyHoveringInformation,
    SchematicStateFilter {
    /** The way the liquid goes: from the entry to the exit, and out. The same in both blocks. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    protected SiphonPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.DOWN).setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN);
    }

    protected static BlockState exit(Direction facing) {
        return ElsewhereBlocks.GLOAM_SIPHON.defaultBlockState().setValue(FACING, facing);
    }

    protected static BlockState entry(Direction facing) {
        return ElsewhereBlocks.GLOAM_SIPHON_ENTRY.defaultBlockState().setValue(FACING, facing);
    }

    /** Where the Siphon's other block belongs. */
    static BlockPos other(BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        return pos.relative(state.is(ElsewhereBlocks.GLOAM_SIPHON) ? facing.getOpposite() : facing);
    }

    static boolean hasOther(BlockGetter level, BlockPos pos, BlockState state) {
        BlockState there = level.getBlockState(other(pos, state));
        return there.getBlock() instanceof SiphonPartBlock && !there.is(state.getBlock())
            && there.getValue(FACING) == state.getValue(FACING);
    }

    /** The exit of the Siphon that has the block at {@code pos}, or where it should be. */
    static BlockPos exitPos(BlockPos pos, BlockState state) {
        return state.is(ElsewhereBlocks.GLOAM_SIPHON) ? pos : other(pos, state);
    }

    static @Nullable GloamSiphonBlockEntity siphon(BlockGetter level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(exitPos(pos, state)) instanceof GloamSiphonBlockEntity siphon
            && siphon.facing() == state.getValue(FACING) ? siphon : null;
    }

    /**
     * The two blocks a Siphon would be there, open. Its exit points at the block it is placed against; sneaking turns it
     * round.
     */
    public static Map<BlockPos, BlockState> blocks(BlockPlaceContext context) {
        BlockPos near = context.getClickedPos(), far = near.relative(context.getClickedFace());
        Direction against = context.getClickedFace().getOpposite();
        return context.isSecondaryUseActive()
            ? Map.of(near, entry(against.getOpposite()).setValue(OPEN, true),
                far, exit(against.getOpposite()).setValue(OPEN, true))
            : Map.of(near, exit(against).setValue(OPEN, true), far, entry(against).setValue(OPEN, true));
    }

    /** Which of the two blocks a Siphon can't take up there. */
    public static List<BlockPos> blocked(BlockPlaceContext context) {
        return blocks(context).entrySet().stream()
            .filter(part -> !GloamGulletBlock.hasRoom(context, part.getKey(), part.getValue())).map(Map.Entry::getKey)
            .toList();
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        if (blocked(context).isEmpty())
            return blocks(context).get(context.getClickedPos()).setValue(OPEN, false);
        if (context.getPlayer() != null && context.getLevel().isClientSide())
            context.getPlayer().sendOverlayMessage(
                Component.translatable("create_elsewhere.siphon.no_room").withStyle(ChatFormatting.RED));
        return null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide())
            placeOther(level, pos, state);
    }

    static void placeOther(Level level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        BlockState other = state.is(ElsewhereBlocks.GLOAM_SIPHON) ? entry(facing) : exit(facing);
        level.setBlockAndUpdate(other(pos, state), other.setValue(OPEN, state.getValue(OPEN)));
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
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(ElsewhereItems.GLOAM_SIPHON);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
        InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty())
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        GloamSiphonBlockEntity siphon = siphon(level, pos, state);
        return siphon == null ? InteractionResult.PASS : siphon.useItem(player, hand, stack);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
        BlockHitResult hit) {
        GloamSiphonBlockEntity siphon = siphon(level, pos, state);
        return siphon == null ? InteractionResult.PASS : siphon.openScreen(player);
    }

    /** Swaps entry and exit. */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        GloamSiphonBlockEntity siphon = siphon(context.getLevel(), context.getClickedPos(), state);
        if (siphon == null || !hasOther(context.getLevel(), context.getClickedPos(), state))
            return InteractionResult.PASS;
        if (context.getLevel() instanceof ServerLevel level) {
            siphon.turnRound(level);
            IWrenchable.playRotateSound(level, context.getClickedPos());
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
        return exitPos(pos, state);
    }
}
