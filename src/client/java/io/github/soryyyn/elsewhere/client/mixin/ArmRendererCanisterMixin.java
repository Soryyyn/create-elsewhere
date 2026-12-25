package io.github.soryyyn.elsewhere.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import com.zurrtum.create.client.content.kinetics.mechanicalArm.ArmRenderer.ArmItemData;
import com.zurrtum.create.client.content.kinetics.mechanicalArm.ArmRenderer.ArmRenderState;
import com.zurrtum.create.client.content.kinetics.mechanicalArm.ArmRenderer;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterItem;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A Mechanical Arm holds a Vacuum Canister upright however its claw is turned, as it reaches into a Canister Rack from the side.
 */
@Mixin(ArmRenderer.class)
abstract class ArmRendererCanisterMixin {
    @Inject(method = "extractRenderState(Lcom/zurrtum/create/content/kinetics/mechanicalArm/ArmBlockEntity;Lcom/zurrtum/create/client/content/kinetics/mechanicalArm/ArmRenderer$ArmRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V", at = @At("RETURN"))
    private void create_elsewhere$upright(ArmBlockEntity arm, ArmRenderState state, float partialTick, Vec3 camera,
        @Nullable CrumblingOverlay crumbling, CallbackInfo info) {
        if (state.item == null || !(arm.heldItem.getItem() instanceof VacuumCanisterItem))
            return;
        float claw = state.lowerArmAngle + state.upperArmAngle + state.headAngle + (state.rotate ? 180 : 0);
        ArmItemData canister = new ArmItemData() {
            @Override
            public void submit(PoseStack matrices, SubmitNodeCollector queue, int light) {
                Pose pose = matrices.last();
                pose.rotate(Axis.XP, 90 * Mth.DEG_TO_RAD);
                pose.translate(0, offset, 0);
                pose.rotate(Axis.XP, -(claw + 90) * Mth.DEG_TO_RAD);
                pose.scale(scale, scale, scale);
                this.state.submit(matrices, queue, light, OverlayTexture.NO_OVERLAY, 0);
            }
        };
        canister.state = state.item.state;
        canister.offset = state.item.offset;
        canister.scale = state.item.scale;
        state.item = canister;
    }
}
