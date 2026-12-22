package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.content.contraptions.pulley.AbstractPulleyRenderer;
import com.zurrtum.create.client.content.contraptions.pulley.AbstractPulleyRenderer.PulleyRenderState;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.elsewhere.client.depths.SwingView;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The same as {@link AbstractPulleyVisualSwingMixin}, for when Flywheel is off. */
@Mixin(AbstractPulleyRenderer.class)
public abstract class AbstractPulleyRendererSwingMixin {
    @Inject(method = "extractRenderState(Lcom/zurrtum/create/content/kinetics/base/KineticBlockEntity;Lcom/zurrtum/create/client/content/contraptions/pulley/AbstractPulleyRenderer$PulleyRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V",
        at = @At("RETURN"))
    private void create_elsewhere$whereItHangs(KineticBlockEntity pulley, PulleyRenderState state, float partialTicks, Vec3 camera,
        CrumblingOverlay crumbling, CallbackInfo ci) {
        float rope = -state.magnetOffset;
        ((SwingView.Leaning) state).create_elsewhere$lean(rope < 0.5F ? Vec3.ZERO : SwingView.off(pulley, partialTicks).scale(1 / rope));
    }

    @WrapOperation(method = "submit(Lcom/zurrtum/create/client/content/contraptions/pulley/AbstractPulleyRenderer$PulleyRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
    private void create_elsewhere$leanEnds(PoseStack poses, float x, float y, float z, Operation<Void> original, @Local(argsOnly = true) PulleyRenderState state) {
        Vec3 lean = ((SwingView.Leaning) state).create_elsewhere$lean();
        original.call(poses, x - (float) lean.x * y, y, z - (float) lean.z * y);
    }

    @WrapOperation(method = "submit(Lcom/zurrtum/create/client/content/contraptions/pulley/AbstractPulleyRenderer$PulleyRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;translate(FFF)Lorg/joml/Matrix4f;"))
    private Matrix4f create_elsewhere$leanRope(PoseStack.Pose pose, float x, float y, float z, Operation<Matrix4f> original, @Local(argsOnly = true) PulleyRenderState state) {
        Vec3 lean = ((SwingView.Leaning) state).create_elsewhere$lean();
        return original.call(pose, x - (float) lean.x * y, y, z - (float) lean.z * y);
    }
}
