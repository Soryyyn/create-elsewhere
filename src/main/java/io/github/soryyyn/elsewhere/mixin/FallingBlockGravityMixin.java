package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.soryyyn.elsewhere.lost.Gravity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.FallingBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Sand in front of a Gravity Inverter falls up. */
@Mixin(FallingBlock.class)
public abstract class FallingBlockGravityMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;below()Lnet/minecraft/core/BlockPos;"))
    private BlockPos create_elsewhere$whereItFalls(BlockPos pos, Operation<BlockPos> original, @Local(argsOnly = true) ServerLevel level) {
        return Gravity.below(level, pos);
    }
}
