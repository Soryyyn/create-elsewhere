package io.github.soryyyn.sticky.mixin.belt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.content.kinetics.belt.BeltBlock;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import io.github.soryyyn.sticky.belt.BeltCoat;
import io.github.soryyyn.sticky.belt.StickyBelt;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Coating a belt: a honey bottle or a slimeball on any belt coats the whole belt, like a dye colours it (a dye coat
 * goes; a deployer can do it too). A vertical sticky belt keeps its items and lends them to funnels and the like.
 */
@Mixin(BeltBlock.class)
public abstract class BeltBlockStickyMixin {
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void create_sticky$coat(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                    InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        BeltCoat coat = BeltCoat.of(stack);
        if (coat == null || player.isShiftKeyDown() || !player.mayBuild())
            return;
        if (!(level.getBlockEntity(pos) instanceof BeltBlockEntity belt) || StickyBelt.coat(belt) == coat) {
            cir.setReturnValue(InteractionResult.TRY_WITH_EMPTY_HAND);
            return;
        }
        if (!level.isClientSide()) {
            StickyBelt.setChain(level, pos, coat);
            level.playSound(null, pos, coat.sound(), SoundSource.BLOCKS, 1, 1);
            if (!player.hasInfiniteMaterials())
                player.setItemInHand(hand, coat == BeltCoat.HONEY
                    ? ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE))
                    : stack.consumeAndReturn(1, player));
        }
        cir.setReturnValue(InteractionResult.SUCCESS);
    }

    @WrapOperation(method = "getInventory(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lcom/zurrtum/create/content/kinetics/belt/BeltBlockEntity;Lnet/minecraft/core/Direction;)Lnet/minecraft/world/Container;",
        at = @At(value = "INVOKE", target = "Lcom/zurrtum/create/content/kinetics/belt/BeltBlock;canTransportObjects(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean create_sticky$verticalInventory(BlockState state, Operation<Boolean> original,
                                                    @Local(argsOnly = true) BeltBlockEntity belt) {
        return original.call(state) || StickyBelt.isStickyVertical(belt);
    }

    @WrapOperation(method = "initBelt", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/content/kinetics/belt/BeltBlock;canTransportObjects(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private static boolean create_sticky$keepVerticalItems(BlockState state, Operation<Boolean> original,
                                                           @Local BeltBlockEntity belt) {
        return original.call(state) || StickyBelt.isStickyVertical(belt);
    }
}
