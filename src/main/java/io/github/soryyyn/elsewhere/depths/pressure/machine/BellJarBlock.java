package io.github.soryyyn.elsewhere.depths.pressure.machine;

import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidInventoryProvider;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** A glass dome on an iron plate, where ender pearls boil away into Unstable Matter at -10 atm. */
public class BellJarBlock extends Block implements IBE<BellJarBlockEntity>, ItemInventoryProvider<BellJarBlockEntity>,
    FluidInventoryProvider<BellJarBlockEntity> {
    /** Where its gauge's needle stands: how hard it pulls, in whole atm. */
    public static final IntegerProperty ATM = IntegerProperty.create("atm", 0, (int) Pressure.DEEPEST);

    public BellJarBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ATM, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ATM);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
        BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BellJarBlockEntity jar))
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (stack.is(Items.BUCKET)) {
            if (jar.matter().millibuckets() < BellJarBlockEntity.TANK)
                return InteractionResult.CONSUME;
            if (!level.isClientSide()) {
                jar.matter().take(BellJarBlockEntity.TANK);
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1, 1);
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(ElsewhereFluids.BUCKET_OF_UNSTABLE_MATTER)));
            }
            return InteractionResult.SUCCESS;
        }
        if (!stack.is(Items.ENDER_PEARL))
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level.isClientSide())
            return InteractionResult.SUCCESS;
        if (!jar.add(player.hasInfiniteMaterials() ? stack.copy() : stack))
            return InteractionResult.CONSUME;
        level.playSound(null, pos, SoundEvents.BUNDLE_INSERT, SoundSource.BLOCKS, 0.8F, 0.7F);
        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable Container getInventory(LevelAccessor level, BlockPos pos, BlockState state, BellJarBlockEntity jar, @Nullable Direction side) {
        return jar.pearls();
    }

    @Override
    public @Nullable FluidInventory getFluidInventory(LevelAccessor level, BlockPos pos, BlockState state, BellJarBlockEntity jar,
        @Nullable Direction side) {
        return jar.matter();
    }

    @Override
    public Class<BellJarBlockEntity> getBlockEntityClass() {
        return BellJarBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends BellJarBlockEntity> getBlockEntityType() {
        return PressureMachines.BELL_JAR_ENTITY;
    }
}
