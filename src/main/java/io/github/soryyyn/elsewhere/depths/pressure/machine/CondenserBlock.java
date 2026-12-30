package io.github.soryyyn.elsewhere.depths.pressure.machine;

import com.zurrtum.create.content.fluids.transfer.GenericItemEmptying;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.foundation.fluid.FluidHelper;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidInventoryProvider;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterItem;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A heavy pot that cooks water and some potions into vacuum over Create's heat. */
public class CondenserBlock extends Block implements IBE<CondenserBlockEntity>, ItemInventoryProvider<CondenserBlockEntity>,
    FluidInventoryProvider<CondenserBlockEntity> {
    /** Whether it cooks: its coil glows and steam leaves its lid. */
    public static final BooleanProperty COOKING = BooleanProperty.create("cooking");
    private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 8, 15), box(2, 8, 2, 14, 14, 14),
        box(5, 14, 5, 11, 15, 11), box(7, 15, 7, 9, 16, 9));

    public CondenserBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(COOKING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COOKING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** A thin wisp of steam from under its lid. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(COOKING) && random.nextInt(4) == 0)
            level.addParticle(ParticleTypes.WHITE_SMOKE, pos.getX() + 0.3 + 0.4 * random.nextFloat(), pos.getY() + 0.95,
                    pos.getZ() + 0.3 + 0.4 * random.nextFloat(), 0, 0.03, 0);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
        BlockHitResult hit) {
        if (stack.getItem() instanceof VacuumCanisterItem)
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
        return condenser.tank();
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
