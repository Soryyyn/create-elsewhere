package io.github.soryyyn.sticky.mixin;

import com.zurrtum.create.AllHandle;
import com.zurrtum.create.infrastructure.packet.c2s.EjectorPlacementPacket;
import io.github.soryyyn.sticky.rebound.SlimeRebounderBlockEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Create's ejector target packet only sets targets on Weighted Ejectors: this sets it on a Slime Rebounder too, whose
 * placement asks the client for the target the same way.
 */
@Mixin(AllHandle.class)
public class EjectorPlacementMixin {
    @Inject(method = "onEjectorPlacement", at = @At("TAIL"))
    private static void createSticky$targetRebounder(ServerGamePacketListenerImpl listener, EjectorPlacementPacket packet,
        CallbackInfo ci) {
        ServerLevel level = listener.player.level();
        if (level.isLoaded(packet.pos()) && level.getBlockEntity(packet.pos()) instanceof SlimeRebounderBlockEntity rebounder)
            rebounder.setTarget(packet.h(), packet.v(), packet.facing());
    }
}
