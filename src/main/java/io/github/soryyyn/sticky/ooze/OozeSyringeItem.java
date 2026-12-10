package io.github.soryyyn.sticky.ooze;

import com.zurrtum.create.AllBlocks;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.syringe.SyringeItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A syringe of ooze for clutches: used on a Create Clutch it makes an Ooze Clutch with one dose, used on an Ooze
 * Clutch it adds one, up to {@link OozeClutchBlock#MAX_DOSES}. Five doses; an empty one fills with a slime ball.
 */
public class OozeSyringeItem extends SyringeItem {
    public OozeSyringeItem(Properties properties) {
        super(properties, StickyDataComponents.OOZE_USES, 0x76C481, ChatFormatting.GREEN);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        boolean clutch = state.is(AllBlocks.CLUTCH);
        if (dosesIn(context.getItemInHand()) <= 0 || !clutch && !(state.getBlock() instanceof OozeClutchBlock))
            return InteractionResult.PASS;
        Player player = context.getPlayer();
        if (!clutch && state.getValue(OozeClutchBlock.DOSES) >= OozeClutchBlock.MAX_DOSES) {
            if (player != null && !level.isClientSide())
                player.sendOverlayMessage(Component.translatable("create_sticky.ooze_clutch.full"));
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            if (clutch)
                OozeClutchBlock.ooze(level, pos, state);
            else
                ((OozeClutchBlock) state.getBlock()).addDose(level, pos, state);
            level.playSound(null, pos, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.8f, 1.2f);
            if (player != null && !player.hasInfiniteMaterials())
                player.setItemInHand(context.getHand(), lessOne(context.getItemInHand()));
        }
        return InteractionResult.SUCCESS;
    }
}
