package io.github.soryyyn.sticky.mixin;

import com.zurrtum.create.content.redstone.link.controller.LinkedControllerItem;
import io.github.soryyyn.sticky.registry.StickyBlocks;
import io.github.soryyyn.sticky.wax.WaxRecorderBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A Linked Controller clicked on a Wax Recorder that isn't armed reaches the Recorder, to arm it. Create runs the
 * controller's own click before any block's and, on a block it doesn't know, turns the controller on and ends the click
 * there. On an armed Recorder that stays so: a held or second click turns the controller on instead of stopping.
 */
@Mixin(LinkedControllerItem.class)
public abstract class LinkedControllerRecorderMixin {
    @Inject(method = "onItemUseFirst", at = @At("HEAD"), cancellable = true)
    private static void createSticky$letRecorderHandle(Level world, Player player, ItemStack stack,
        InteractionHand hand, BlockHitResult ray, BlockPos pos, CallbackInfoReturnable<InteractionResult> cir) {
        BlockState state = world.getBlockState(pos);
        if (!player.isShiftKeyDown() && state.is(StickyBlocks.WAX_RECORDER)
            && !state.getValue(WaxRecorderBlock.RECORDING))
            cir.setReturnValue(null);
    }
}
