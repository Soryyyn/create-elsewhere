package io.github.soryyyn.elsewhere.gametest.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.server.MinecraftServer;
import net.minecraft.util.TimeUtil;

/** The server's half of {@link FastClientTicksMixin}. The tick rate the game itself reads stays 20. */
@Mixin(MinecraftServer.class)
public class FastServerTicksMixin {
    @ModifyExpressionValue(method = "runServer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/ServerTickRateManager;nanosecondsPerTick()J"))
    private long fast(long nanos) {
        int ticks = Integer.getInteger("create_elsewhere.testTicks", 20);
        return ticks > 20 ? TimeUtil.NANOSECONDS_PER_SECOND / ticks : nanos;
    }
}
