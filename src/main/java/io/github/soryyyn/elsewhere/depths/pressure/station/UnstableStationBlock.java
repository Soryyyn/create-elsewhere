package io.github.soryyyn.elsewhere.depths.pressure.station;

import com.zurrtum.create.content.trains.station.StationBlock;
import com.zurrtum.create.content.trains.station.StationBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Create's Train Station, with a slot for Stabilized Matter and room for vacuum. */
public class UnstableStationBlock extends StationBlock {
    public UnstableStationBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntityType<? extends StationBlockEntity> getBlockEntityType() {
        return PressureMachines.UNSTABLE_STATION_ENTITY;
    }

    @Override
    public Container getInventory(LevelAccessor level, BlockPos pos, BlockState state, StationBlockEntity station, @Nullable Direction side) {
        return station instanceof UnstableStationBlockEntity unstable ? unstable.stock() : super.getInventory(level, pos, state, station, side);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    /** Stronger and stronger until the train goes or comes. */
    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof UnstableStationBlockEntity station ? station.signal() : 0;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
        BlockHitResult hit) {
        if (!stack.is(ElsewhereItems.STABILIZED_MATTER) || !(level.getBlockEntity(pos) instanceof UnstableStationBlockEntity station))
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (level.isClientSide())
            return InteractionResult.SUCCESS;
        int put = station.matter().load(stack);
        if (put == 0)
            return InteractionResult.CONSUME;
        stack.consume(put, player);
        level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 0.7F);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown() || !(level.getBlockEntity(pos) instanceof UnstableStationBlockEntity station) || station.matter().pieces() == 0)
            return super.useWithoutItem(state, level, pos, player, hit);
        if (!level.isClientSide())
            player.getInventory().placeItemBackInInventory(station.matter().removeItemNoUpdate(0), Prediction.SERVER_ONLY);
        return InteractionResult.SUCCESS;
    }
}
