package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import io.github.soryyyn.elsewhere.client.depths.VoidMist;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Consumer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws the void's mist between what is solid and what is see-through. Without improved transparency both are drawn in one pass, which
 * can't read its own depth: there the see-through part waits for a pass of its own.
 */
@Mixin(LevelRenderer.class)
abstract class LevelRendererMistMixin {
    @Shadow
    @Final
    private LevelRenderState levelRenderState;
    @Shadow
    @Final
    private GameRenderer gameRenderer;
    @Unique
    private @Nullable Consumer<RenderPass> create_elsewhere$seeThrough;

    @WrapOperation(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;executeClassicTransparency(Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;Lcom/mojang/renderpearl/api/commands/RenderPass;)V"))
    private void create_elsewhere$waitForMist(LevelRenderer self, ChunkSectionsToRender chunks, FeatureRenderDispatcher.PreparedFrame frame,
        RenderPass pass, Operation<Void> original) {
        if (VoidMist.isHere())
            create_elsewhere$seeThrough = next -> original.call(self, chunks, frame, next);
        else
            original.call(self, chunks, frame, pass);
    }

    @Inject(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;executeOutline(Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;)V"))
    private void create_elsewhere$mistThenSeeThrough(CallbackInfo ci) {
        Consumer<RenderPass> seeThrough = create_elsewhere$seeThrough;
        if (seeThrough == null)
            return;
        create_elsewhere$seeThrough = null;
        RenderTarget main = gameRenderer.mainRenderTarget();
        VoidMist.draw(main, levelRenderState);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "See-through, after the mist",
            main.getColorTextureView(), Optional.empty(), main.getDepthTextureView(), OptionalDouble.empty())) {
            RenderSystem.bindDefaultUniforms(pass);
            seeThrough.accept(pass);
        }
    }

    @Inject(method = "executeOit", at = @At("HEAD"))
    private void create_elsewhere$mist(CallbackInfo ci) {
        if (VoidMist.isHere())
            VoidMist.draw(gameRenderer.mainRenderTarget(), levelRenderState);
    }
}
