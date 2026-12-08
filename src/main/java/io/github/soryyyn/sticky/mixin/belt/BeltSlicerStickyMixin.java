package io.github.soryyyn.sticky.mixin.belt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.content.kinetics.belt.BeltBlock;
import com.zurrtum.create.content.kinetics.belt.BeltHelper;
import com.zurrtum.create.content.kinetics.belt.BeltPart;
import com.zurrtum.create.content.kinetics.belt.BeltSlicer;
import io.github.soryyyn.sticky.belt.StickyBelt;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Extending a coated belt with a belt connector coats the new segment; belts only join ones with the same coat. */
@Mixin(BeltSlicer.class)
public abstract class BeltSlicerStickyMixin {
    @WrapOperation(method = "useConnector", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/content/kinetics/belt/BeltSlicer;beltStatesCompatible(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private static boolean create_sticky$onlyJoinAlike(BlockState state, BlockState nextState, Operation<Boolean> original,
                                                       @Local(argsOnly = true) Level level,
                                                       @Local(argsOnly = true) BlockPos pos) {
        BlockPos vector = BlockPos.containing(BeltHelper.getBeltVector(state));
        BlockPos next = state.getValue(BeltBlock.PART) == BeltPart.START ? pos.subtract(vector) : pos.offset(vector);
        return original.call(state, nextState)
            && StickyBelt.coat(level.getBlockEntity(pos)) == StickyBelt.coat(level.getBlockEntity(next));
    }

    @Inject(method = "useConnector", at = @At("RETURN"))
    private static void create_sticky$coatNewSegment(BlockState state, Level level, BlockPos pos, Player player,
                                                     InteractionHand hand, BlockHitResult hit, BeltSlicer.Feedback feedback,
                                                     CallbackInfoReturnable<InteractionResult> cir) {
        if (!level.isClientSide() && cir.getReturnValue() == InteractionResult.SUCCESS && StickyBelt.isSticky(level, pos))
            StickyBelt.setChain(level, pos, StickyBelt.coat(level.getBlockEntity(pos)));
    }
}
