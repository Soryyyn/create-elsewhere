package io.github.soryyyn.elsewhere.gametest.mixin;

import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Ends the process as soon as the client game tests have passed, before Create Fly stops Flywheel's worker threads.
 * That can wait forever (a worker that goes to sleep just after {@code ParallelTaskExecutor.stopWorkers} notifies it
 * is never woken) and held GitHub Actions until the job's 60 minutes were up. A failed test or a crash never gets
 * here: {@code Minecraft.run} throws or exits with an error first, so those runs still fail.
 */
@Mixin(Minecraft.class)
public class QuitAfterTestsMixin {
    @Inject(method = "exitWorldAndClose", at = @At("HEAD"))
    private void quit(CallbackInfo ci) {
        LoggerFactory.getLogger("QuitAfterTests").info("Client game tests done, quitting");
        Runtime.getRuntime().halt(0);
    }
}
