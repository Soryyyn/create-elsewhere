package io.github.soryyyn.sticky.compat.carryon;

import io.github.soryyyn.sticky.hive.MechanicalHiveBlockEntity;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Carry On lifts one block. Only a Mechanical Hive of one block may go: one block of a bigger hive would tear the
 * hive apart (break it with a wrench instead).
 */
@Pseudo
@Mixin(targets = "tschipp.carryon.common.carry.PickupHandler")
public abstract class CarryOnPickupMixin {
    @Inject(method = "tryPickUpBlock(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/core/BlockPos;"
        + "Lnet/minecraft/world/level/Level;Ljava/util/function/BiFunction;)Z", at = @At("HEAD"), cancellable = true,
        require = 0)
    private static void createSticky$onlyWholeHives(ServerPlayer player, BlockPos pos, Level level,
        BiFunction<BlockState, BlockPos, Boolean> callback, CallbackInfoReturnable<Boolean> cir) {
        if (level.getBlockEntity(pos) instanceof MechanicalHiveBlockEntity hive && !hive.carriable())
            cir.setReturnValue(false);
    }
}
