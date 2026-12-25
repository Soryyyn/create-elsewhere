package io.github.soryyyn.elsewhere.client.mixin;

import com.zurrtum.create.client.content.kinetics.mechanicalArm.ArmRenderer.ArmRenderState;
import com.zurrtum.create.client.content.kinetics.mechanicalArm.ArmRenderer;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterItem;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A Mechanical Arm holds a Vacuum Canister by its top, as big as in a Canister Pump. On belts (its "fixed" display) it is smaller and stands on its foot. */
@Mixin(ArmRenderer.class)
abstract class ArmRendererCanisterMixin {
    private static final float SIZE = 0.8F / 1.2F, LOWER = 0.233F;

    @Inject(method = "extractRenderState(Lcom/zurrtum/create/content/kinetics/mechanicalArm/ArmBlockEntity;Lcom/zurrtum/create/client/content/kinetics/mechanicalArm/ArmRenderer$ArmRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V", at = @At("RETURN"))
    private void create_elsewhere$byItsTop(ArmBlockEntity arm, ArmRenderState state, float partialTick, Vec3 camera,
        @Nullable CrumblingOverlay crumbling, CallbackInfo info) {
        if (state.item == null || !(arm.heldItem.getItem() instanceof VacuumCanisterItem))
            return;
        state.item.scale = SIZE;
        state.item.offset -= LOWER;
    }
}
