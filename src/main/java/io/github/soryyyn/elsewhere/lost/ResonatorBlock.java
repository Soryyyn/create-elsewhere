package io.github.soryyyn.elsewhere.lost;

import io.github.soryyyn.elsewhere.registry.LostMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Struck with a block, it tells that block's note. */
public class ResonatorBlock extends LostMachineBlock<ResonatorBlockEntity> {
    public ResonatorBlock(Properties properties) {
        super(ResonatorBlockEntity.class, () -> LostMachines.RESONATOR_ENTITY, true, properties);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
        BlockHitResult hit) {
        if (player.isShiftKeyDown() || !(stack.getItem() instanceof BlockItem item))
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (!level.isClientSide()) {
            int note = ResonatorBlockEntity.note(item.getBlock());
            player.sendOverlayMessage(Component.translatable("create_elsewhere.resonator.note", item.getBlock().getName(), note));
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 1, ResonatorBlockEntity.pitch(note));
        }
        return InteractionResult.SUCCESS;
    }
}
