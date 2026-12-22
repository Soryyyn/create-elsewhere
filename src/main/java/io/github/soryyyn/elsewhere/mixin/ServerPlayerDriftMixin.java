package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.soryyyn.elsewhere.drift.UnstableMatterDrift;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The server moves a player here, and not where it ticks the other entities. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerPlayerDriftMixin {
    @WrapOperation(method = "tickPlayer",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;doTick()V"))
    private void create_elsewhere$drift(ServerPlayer player, Operation<Void> original) {
        UnstableMatterDrift.tickPlayer(player, () -> original.call(player));
    }
}
