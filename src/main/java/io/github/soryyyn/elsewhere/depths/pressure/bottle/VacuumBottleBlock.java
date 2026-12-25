package io.github.soryyyn.elsewhere.depths.pressure.bottle;

import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A bottle for vacuum, set down. Lines, pumps and engines join its valve, on top. An empty hand picks it up with what it holds. */
public class VacuumBottleBlock extends Block implements IBE<VacuumBottleBlockEntity>, IWrenchable {
    /** How far up the red float stands in its slot. */
    public static final int FULL = 6;
    public static final IntegerProperty FLOAT = IntegerProperty.create("float", 0, FULL);
    private static final VoxelShape SHAPE = Shapes.or(Block.box(1, 0, 1, 15, 11, 15), Block.box(3, 11, 3, 13, 16, 13));

    public VacuumBottleBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FLOAT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FLOAT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty() || player.isShiftKeyDown() || !(level.getBlockEntity(pos) instanceof VacuumBottleBlockEntity bottle))
            return InteractionResult.PASS;
        if (level.isClientSide())
            return InteractionResult.SUCCESS;
        player.setItemInHand(InteractionHand.MAIN_HAND, bottle.item());
        level.removeBlock(pos, false);
        level.playSound(null, pos, getSoundType(state).getPlaceSound(), SoundSource.BLOCKS, 0.75F, 1.2F);
        return InteractionResult.SUCCESS;
    }

    @Override
    public Class<VacuumBottleBlockEntity> getBlockEntityClass() {
        return VacuumBottleBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends VacuumBottleBlockEntity> getBlockEntityType() {
        return PressureBlocks.VACUUM_BOTTLE_ENTITY;
    }
}
