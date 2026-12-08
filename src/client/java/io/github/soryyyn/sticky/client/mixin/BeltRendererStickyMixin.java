package io.github.soryyyn.sticky.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.SpriteShiftEntry;
import com.zurrtum.create.client.content.kinetics.belt.BeltRenderer;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.BeltPart;
import com.zurrtum.create.content.kinetics.belt.BeltSlope;
import io.github.soryyyn.sticky.belt.StickyBelt;
import io.github.soryyyn.sticky.client.belt.StickyBeltLook;
import io.github.soryyyn.sticky.client.belt.StickyBeltRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A Sticky Belt drawn without Flywheel (and its items always): the honey models and scroll, and items on a vertical
 * one stuck to its face, lit by the block they are in.
 */
@Mixin(BeltRenderer.class)
public abstract class BeltRendererStickyMixin {
    @WrapOperation(method = "extractRenderState(Lcom/zurrtum/create/content/kinetics/belt/BeltBlockEntity;Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer$BeltRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V",
        at = @At(value = "INVOKE", target = "Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer;getBeltPartial(Lcom/zurrtum/create/content/kinetics/belt/BeltSlope;Lcom/zurrtum/create/content/kinetics/belt/BeltPart;Z)Lcom/zurrtum/create/client/flywheel/lib/model/baked/PartialModel;"))
    private PartialModel create_sticky$stickyModel(BeltSlope slope, BeltPart part, boolean casing, Operation<PartialModel> original,
                                                   @Local(argsOnly = true) BeltBlockEntity belt) {
        PartialModel model = original.call(slope, part, casing);
        return StickyBelt.isSticky(belt) ? StickyBeltLook.partial(model) : model;
    }

    @WrapOperation(method = "extractRenderState(Lcom/zurrtum/create/content/kinetics/belt/BeltBlockEntity;Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer$BeltRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V",
        at = @At(value = "INVOKE", target = "Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer;getSpriteShiftEntry(Lnet/minecraft/world/item/DyeColor;Z)Lcom/zurrtum/create/client/catnip/render/SpriteShiftEntry;"))
    private SpriteShiftEntry create_sticky$stickyScroll(@Nullable DyeColor color, boolean diagonal, Operation<SpriteShiftEntry> original,
                                                        @Local(argsOnly = true) BeltBlockEntity belt) {
        return StickyBelt.isSticky(belt) ? StickyBeltLook.spriteShift(diagonal) : original.call(color, diagonal);
    }

    @Inject(method = "extractRenderState(Lcom/zurrtum/create/content/kinetics/belt/BeltBlockEntity;Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer$BeltRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V",
        at = @At("HEAD"))
    private void create_sticky$resetVertical(BeltBlockEntity belt, BeltRenderer.BeltRenderState state, float tickProgress,
                                             Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling, CallbackInfo ci) {
        ((StickyBeltRenderState) state).create_sticky$setVertical(null, Direction.NORTH);
    }

    @Inject(method = "extractRenderState(Lcom/zurrtum/create/content/kinetics/belt/BeltBlockEntity;Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer$BeltRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V",
        at = @At("TAIL"))
    private void create_sticky$verticalItems(BeltBlockEntity belt, BeltRenderer.BeltRenderState state, float tickProgress,
                                             Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling, CallbackInfo ci) {
        if (state.items == null || !StickyBelt.isStickyVertical(belt))
            return;
        Direction forward = StickyBelt.forward(belt.getBlockState());
        ((StickyBeltRenderState) state).create_sticky$setVertical(forward, StickyBelt.itemFace(belt.getBlockState()));
        // the belt's start: the bottom of its first block going up, the top going down
        state.beltStartOffset = new Vec3(0.5, forward == Direction.UP ? 0 : 1, 0.5);
        // lit like the air in front of the face they ride (Create looks sideways along the belt, as for flat ones)
        if (state.onContraption || belt.getLevel() == null)
            return;
        Direction face = StickyBelt.itemFace(belt.getBlockState());
        for (int i = 0; i < state.items.length; i++) {
            BeltRenderer.BeltItemState item = state.items[i];
            int segment = Math.clamp((int) Math.floor(item.offset()), 0, Math.max(belt.beltLength - 1, 0));
            BlockPos at = state.blockPos.relative(forward, segment).relative(face);
            state.items[i] = new BeltRenderer.BeltItemState(item.state(), item.offset(), item.sideOffset(),
                LightCoordsUtil.getLightCoords(belt.getLevel(), at), item.upright(), item.box(), item.angle(), item.count());
        }
    }

    @WrapOperation(method = "submit(Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer$BeltRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at = @At(value = "INVOKE", target = "Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer;renderItem(Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer$BeltRenderState;Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer$BeltItemState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V"))
    private void create_sticky$renderStuckItem(BeltRenderer renderer, BeltRenderer.BeltRenderState state,
                                               BeltRenderer.BeltItemState item, PoseStack ms, SubmitNodeCollector queue,
                                               Operation<Void> original) {
        StickyBeltRenderState sticky = (StickyBeltRenderState) state;
        if (sticky.create_sticky$forward() == null)
            original.call(renderer, state, item, ms, queue);
        else
            StickyBeltLook.renderVerticalItem(item, sticky.create_sticky$forward(), sticky.create_sticky$face(), ms, queue);
    }
}
