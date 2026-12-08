package io.github.soryyyn.sticky.mixin.belt;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.kinetics.belt.BeltBlock;
import com.zurrtum.create.content.kinetics.belt.BeltHelper;
import com.zurrtum.create.content.kinetics.belt.BeltPart;
import com.zurrtum.create.content.kinetics.belt.BeltSlicer;
import io.github.soryyyn.sticky.belt.StickyBelt;
import io.github.soryyyn.sticky.registry.StickyItems;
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
 * Cutting a Sticky Belt with the wrench costs a Sticky Belt (and refunds one); extending one coats the new segment, and
 * a sticky belt only joins a sticky one.
 */
@Mixin(BeltSlicer.class)
public abstract class BeltSlicerStickyMixin {
    @WrapOperation(method = "useWrench", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z"))
    private static boolean create_sticky$cutWithStickyBelt(ItemStack stack, Object item, Operation<Boolean> original,
                                                           @Local(argsOnly = true) Level level,
                                                           @Local(argsOnly = true) BlockPos pos) {
        if (item == AllItems.BELT_CONNECTOR && StickyBelt.isSticky(level, pos))
            return stack.is(StickyItems.STICKY_BELT);
        return original.call(stack, item);
    }

    @ModifyExpressionValue(method = {"useWrench", "useConnector"}, at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/content/kinetics/belt/item/BeltConnectorItem;getDefaultInstance()Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack create_sticky$refundStickyBelt(ItemStack refund, @Local(argsOnly = true) Level level,
                                                            @Local(argsOnly = true) BlockPos pos) {
        return StickyBelt.isSticky(level, pos) ? new ItemStack(StickyItems.STICKY_BELT) : refund;
    }

    @WrapOperation(method = "useConnector", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/content/kinetics/belt/BeltSlicer;beltStatesCompatible(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private static boolean create_sticky$onlyJoinAlike(BlockState state, BlockState nextState, Operation<Boolean> original,
                                                       @Local(argsOnly = true) Level level,
                                                       @Local(argsOnly = true) BlockPos pos) {
        BlockPos vector = BlockPos.containing(BeltHelper.getBeltVector(state));
        BlockPos next = state.getValue(BeltBlock.PART) == BeltPart.START ? pos.subtract(vector) : pos.offset(vector);
        return original.call(state, nextState) && StickyBelt.isSticky(level, pos) == StickyBelt.isSticky(level, next);
    }

    @Inject(method = "useConnector", at = @At("RETURN"))
    private static void create_sticky$coatNewSegment(BlockState state, Level level, BlockPos pos, Player player,
                                                     InteractionHand hand, BlockHitResult hit, BeltSlicer.Feedback feedback,
                                                     CallbackInfoReturnable<InteractionResult> cir) {
        if (!level.isClientSide() && cir.getReturnValue() == InteractionResult.SUCCESS && StickyBelt.isSticky(level, pos))
            StickyBelt.setChain(level, pos, true);
    }
}
