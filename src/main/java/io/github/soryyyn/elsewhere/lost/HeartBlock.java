package io.github.soryyyn.elsewhere.lost;

import com.zurrtum.create.content.kinetics.base.KineticBlock;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
import io.github.soryyyn.elsewhere.registry.LostMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Gives rotation on all six sides for as long as it is fed, by hand or by funnels. */
public class HeartBlock extends KineticBlock implements IBE<HeartBlockEntity>, ItemInventoryProvider<HeartBlockEntity> {
    public HeartBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
        BlockHitResult hit) {
        if (!HeartBlockEntity.isFood(stack) || !(level.getBlockEntity(pos) instanceof HeartBlockEntity heart))
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (level.isClientSide())
            return InteractionResult.SUCCESS;
        if (!heart.feed(stack))
            return InteractionResult.CONSUME;
        stack.consume(1, player);
        level.playSound(null, pos, SoundEvents.GENERIC_EAT.value(), SoundSource.BLOCKS, 0.8f, 0.6f);
        return InteractionResult.SUCCESS;
    }

    @Override
    public Axis getRotationAxis(BlockState state) {
        return Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return true;
    }

    @Override
    public Container getInventory(LevelAccessor level, BlockPos pos, BlockState state, HeartBlockEntity heart, @Nullable Direction side) {
        return heart.stomach();
    }

    @Override
    public Class<HeartBlockEntity> getBlockEntityClass() {
        return HeartBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends HeartBlockEntity> getBlockEntityType() {
        return LostMachines.HEART_ENTITY;
    }
}
