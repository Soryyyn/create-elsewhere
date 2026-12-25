package io.github.soryyyn.elsewhere.depths.pressure.canister;

import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A Vacuum Canister, set down. Lines, pumps and engines join its valve, on top. An empty hand picks it up with what it holds. */
public class VacuumCanisterBlock extends Block implements IBE<VacuumCanisterBlockEntity>, IWrenchable {
    /** The side its level is on. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** How many marks its level stands at when it is full. */
    public static final int FULL = 7;
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, FULL);
    private static final VoxelShape SHAPE = Shapes.or(Block.box(1, 0, 1, 15, 11.5, 15), Block.box(3, 11.5, 3, 13, 16, 13));

    public VacuumCanisterBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(FILL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FILL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty() || player.isShiftKeyDown() || !(level.getBlockEntity(pos) instanceof VacuumCanisterBlockEntity canister))
            return InteractionResult.PASS;
        if (level.isClientSide())
            return InteractionResult.SUCCESS;
        player.setItemInHand(InteractionHand.MAIN_HAND, canister.item());
        level.removeBlock(pos, false);
        level.playSound(null, pos, getSoundType(state).getPlaceSound(), SoundSource.BLOCKS, 0.75F, 1.2F);
        return InteractionResult.SUCCESS;
    }

    @Override
    public Class<VacuumCanisterBlockEntity> getBlockEntityClass() {
        return VacuumCanisterBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends VacuumCanisterBlockEntity> getBlockEntityType() {
        return PressureBlocks.VACUUM_CANISTER_ENTITY;
    }
}
