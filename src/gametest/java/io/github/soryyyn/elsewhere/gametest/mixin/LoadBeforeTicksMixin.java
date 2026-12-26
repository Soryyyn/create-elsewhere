package io.github.soryyyn.elsewhere.gametest.mixin;

import java.util.concurrent.locks.LockSupport;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The server loads chunks in the time a tick leaves over, and with {@link FastServerTicksMixin} there is none: a machine
 * a test sets down could stand still for a second's worth of ticks. So the next tick waits until every chunk that should
 * tick does.
 */
@Mixin(MinecraftServer.class)
public class LoadBeforeTicksMixin {
    @Inject(method = "waitUntilNextTick", at = @At("HEAD"))
    private void load(CallbackInfo ci) {
        if (Integer.getInteger("create_elsewhere.testTicks", 20) <= 20)
            return;
        MinecraftServer server = (MinecraftServer) (Object) this;
        while (loading(server))
            LockSupport.parkNanos(100_000);
    }

    private static boolean loading(MinecraftServer server) {
        boolean loading = false;
        for (ServerLevel level : server.getAllLevels()) {
            while (level.getChunkSource().pollTask()) {
            }
            for (ChunkHolder chunk : ((ChunkMapAccessor) level.getChunkSource().chunkMap).create_elsewhere$visibleChunks().values())
                loading |= ChunkLevel.isBlockTicking(chunk.getTicketLevel()) && !chunk.getTickingChunkFuture().isDone()
                        || ChunkLevel.isEntityTicking(chunk.getTicketLevel()) && !chunk.getEntityTickingChunkFuture().isDone();
        }
        return loading;
    }
}
