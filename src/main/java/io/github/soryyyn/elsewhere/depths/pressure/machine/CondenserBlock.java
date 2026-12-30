package io.github.soryyyn.elsewhere.depths.pressure.machine;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.content.fluids.transfer.GenericItemEmptying;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.foundation.fluid.FluidHelper;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidInventoryProvider;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterItem;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A heavy pot that cooks water and some potions into vacuum over Create's heat. Pipes join its copper port, lines, pumps and engines its steel one. */
public class CondenserBlock extends Block implements IBE<CondenserBlockEntity>, IWrenchable, ItemInventoryProvider<CondenserBlockEntity>,
    FluidInventoryProvider<CondenserBlockEntity> {
    /** The side of its steel port. The copper one is on its back. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether it cooks: its coil glows and steam leaves its lid. */
    public static final BooleanProperty COOKING = BooleanProperty.create("cooking");
    /** What it cooks, or cooked last. The stronger its vacuum, the brighter the coil. */
    public static final EnumProperty<Liquid> LIQUID = EnumProperty.create("liquid", Liquid.class);
    private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(box(1, 0, 1, 15, 9, 15), box(2, 9, 2, 14, 14, 14),
        box(5, 14, 5, 11, 15, 11), box(7, 15, 7, 9, 16, 9), box(3, 3, 0, 13, 13, 2), box(3, 3, 14, 13, 13, 16)));

    public CondenserBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(COOKING, false).setValue(LIQUID, Liquid.WATER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COOKING, LIQUID);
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
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
        BlockHitResult hit) {
        if (stack.getItem() instanceof VacuumCanisterItem || stack.is(AllItems.WRENCH))
            return InteractionResult.PASS;
        if (!(level.getBlockEntity(pos) instanceof CondenserBlockEntity condenser) || !GenericItemEmptying.canItemBeEmptied(level, stack))
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        boolean bottle = stack.getItem() instanceof PotionItem;
        if (!FluidHelper.tryEmptyItemIntoBE(level, player, hand, stack, condenser))
            return InteractionResult.CONSUME;
        if (!level.isClientSide())
            level.playSound(null, pos, bottle ? SoundEvents.BOTTLE_EMPTY : SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1, 0.8F);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CondenserBlockEntity condenser) || condenser.pot().getItem(CondenserBlockEntity.BOTTLES).isEmpty())
            return InteractionResult.PASS;
        if (!level.isClientSide())
            player.getInventory().placeItemBackInInventory(condenser.takeBottles(), Prediction.SERVER_ONLY);
        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable Container getInventory(LevelAccessor level, BlockPos pos, BlockState state, CondenserBlockEntity condenser,
        @Nullable Direction side) {
        return condenser.pot();
    }

    @Override
    public @Nullable FluidInventory getFluidInventory(LevelAccessor level, BlockPos pos, BlockState state, CondenserBlockEntity condenser,
        @Nullable Direction side) {
        return condenser.tank(side);
    }

    @Override
    public Class<CondenserBlockEntity> getBlockEntityClass() {
        return CondenserBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CondenserBlockEntity> getBlockEntityType() {
        return PressureMachines.CONDENSER_ENTITY;
    }
}
