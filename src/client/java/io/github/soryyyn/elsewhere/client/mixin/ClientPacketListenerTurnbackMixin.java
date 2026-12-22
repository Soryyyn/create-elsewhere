package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.soryyyn.elsewhere.lost.Domes;
import io.github.soryyyn.elsewhere.lost.Law;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Mobs are drawn gliding to where the server says they are. One that a Turnback sends to its other side would be seen flying through the bubble. */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerTurnbackMixin {
    private static final double JUMP = 25;

    @Shadow
    private ClientLevel level;

    @ModifyExpressionValue(method = "handleEntityPositionSync", at = @At(value = "CONSTANT", args = "doubleValue=4096.0"))
    private double create_elsewhere$jump(double furthest) {
        return Domes.in(level).stream().anyMatch(dome -> dome.law() == Law.TURNBACK) ? JUMP : furthest;
    }
}
