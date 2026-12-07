package io.github.soryyyn.sticky.compat.carryon;

import io.github.soryyyn.sticky.hive.MechanicalHiveBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Carry On saves a picked up block here, into the player's arms. A Mechanical Hive is told first, so it is saved
 * knowing where it came from, and the directory and its bees know it's carried.
 */
@Pseudo
@Mixin(targets = "tschipp.carryon.common.carry.CarryOnData")
public abstract class CarryOnDataMixin {
    @Inject(method = "setBlock(Lnet/minecraft/world/level/block/state/BlockState;"
        + "Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/server/level/ServerPlayer;"
        + "Lnet/minecraft/core/BlockPos;)V", at = @At("HEAD"), require = 0)
    private void createSticky$hiveCarried(BlockState state, BlockEntity tile, ServerPlayer player, BlockPos pos,
        CallbackInfo ci) {
        if (tile instanceof MechanicalHiveBlockEntity hive)
            hive.carriedAway();
    }
}
