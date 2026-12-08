package io.github.soryyyn.sticky.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zurrtum.create.catnip.levelWrappers.WrappedLevel;
import com.zurrtum.create.client.catnip.render.SpriteShiftEntry;
import com.zurrtum.create.client.content.kinetics.belt.BeltRenderer;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import com.zurrtum.create.content.kinetics.belt.BeltBlock;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.BeltPart;
import com.zurrtum.create.content.kinetics.belt.BeltSlope;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import io.github.soryyyn.sticky.belt.StickyBelt;
import io.github.soryyyn.sticky.client.belt.StickyBeltLook;
import io.github.soryyyn.sticky.client.belt.StickyBeltRenderState;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A Sticky Belt drawn without Flywheel (and its items always): the honey or slime models and scroll, items on a
 * vertical one stuck to its face, lit by the block they are in, and the items stuck underneath: hanging upside down
 * under the belt, or on the back of an upright one.
 */
@Mixin(BeltRenderer.class)
public abstract class BeltRendererStickyMixin {
    @Unique
    private static final String EXTRACT = "extractRenderState(Lcom/zurrtum/create/content/kinetics/belt/BeltBlockEntity;Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer$BeltRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V";
    @Unique
    private static final String SUBMIT = "submit(Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer$BeltRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";

    @WrapOperation(method = EXTRACT, at = @At(value = "INVOKE", target = "Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer;getBeltPartial(Lcom/zurrtum/create/content/kinetics/belt/BeltSlope;Lcom/zurrtum/create/content/kinetics/belt/BeltPart;Z)Lcom/zurrtum/create/client/flywheel/lib/model/baked/PartialModel;"))
    private PartialModel create_sticky$stickyModel(BeltSlope slope, BeltPart part, boolean casing, Operation<PartialModel> original,
                                                   @Local(argsOnly = true) BeltBlockEntity belt) {
        return StickyBeltLook.partial(original.call(slope, part, casing), StickyBelt.coat(belt));
    }

    @WrapOperation(method = EXTRACT, at = @At(value = "INVOKE", target = "Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer;getSpriteShiftEntry(Lnet/minecraft/world/item/DyeColor;Z)Lcom/zurrtum/create/client/catnip/render/SpriteShiftEntry;"))
    private SpriteShiftEntry create_sticky$stickyScroll(@Nullable DyeColor color, boolean diagonal, Operation<SpriteShiftEntry> original,
                                                        @Local(argsOnly = true) BeltBlockEntity belt) {
        SpriteShiftEntry shift = StickyBeltLook.spriteShift(StickyBelt.coat(belt), diagonal);
        return shift != null ? shift : original.call(color, diagonal);
    }

    @Inject(method = EXTRACT, at = @At("HEAD"))
    private void create_sticky$reset(BeltBlockEntity belt, BeltRenderer.BeltRenderState state, float tickProgress,
                                     Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling, CallbackInfo ci) {
        StickyBeltRenderState sticky = (StickyBeltRenderState) state;
        sticky.create_sticky$setVertical(null, Direction.NORTH);
        sticky.create_sticky$setUnder(null);
    }

    @Inject(method = EXTRACT, at = @At("TAIL"))
    private void create_sticky$stickyItems(BeltBlockEntity belt, BeltRenderer.BeltRenderState state, float tickProgress,
                                           Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling, CallbackInfo ci) {
        if (!StickyBelt.isSticky(belt) || !belt.isController() || belt.beltLength == 0)
            return;
        Level level = belt.getLevel();
        List<TransportedItemStack> under = ((StickyBelt) belt).create_sticky$underside().items();
        if (state.items == null) {
            if (under.isEmpty())
                return;
            // nothing on top, so Create set none of this up
            SmartBlockEntityRenderer.extractBase(level, belt, state, crumbling);
            state.items = new BeltRenderer.BeltItemState[0];
            state.beltLength = belt.beltLength;
            state.beltFacing = belt.getBeltFacing();
            state.directionVec = state.beltFacing.getUnitVec3i();
            state.beltStartOffset = Vec3.atLowerCornerOf(state.directionVec).scale(-0.5).add(0.5, 15 / 16.0f, 0.5);
            state.slope = belt.getBlockState().getValue(BeltBlock.SLOPE);
            state.verticality = state.slope == BeltSlope.DOWNWARD ? -1 : state.slope == BeltSlope.UPWARD ? 1 : 0;
            state.slopeAxis = state.beltFacing.getAxis() == Direction.Axis.X ? Axis.ZP : Axis.XP;
            state.partialTicks = tickProgress;
            state.camera = camera;
            state.onContraption = level instanceof WrappedLevel;
        }
        boolean vertical = StickyBelt.isStickyVertical(belt);
        Direction forward = StickyBelt.forward(belt.getBlockState());
        Direction face = StickyBelt.itemFace(belt.getBlockState());
        if (vertical) {
            ((StickyBeltRenderState) state).create_sticky$setVertical(forward, face);
            // the belt's start: the bottom of its first block going up, the top going down
            state.beltStartOffset = new Vec3(0.5, forward == Direction.UP ? 0 : 1, 0.5);
            // lit like the air in front of the face they ride (Create looks sideways along the belt, as for flat ones)
            create_sticky$relight(belt, state, state.items, forward, face);
        }
        if (under.isEmpty())
            return;
        BeltRenderer.BeltItemState[] items = new BeltRenderer.BeltItemState[under.size()];
        boolean stopped = belt.getSpeed() == 0;
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        BeltRendererAccessor renderer = (BeltRendererAccessor) this;
        for (int i = 0; i < items.length; i++)
            items[i] = BeltRenderer.BeltItemState.create(renderer.create_sticky$itemModels(), under.get(i), state,
                stopped, level, mutable);
        if (vertical)
            create_sticky$relight(belt, state, items, forward, face.getOpposite());
        ((StickyBeltRenderState) state).create_sticky$setUnder(items);
    }

    /** Items on an upright belt, lit by the air in front of the face they ride. */
    @Unique
    private static void create_sticky$relight(BeltBlockEntity belt, BeltRenderer.BeltRenderState state,
                                              BeltRenderer.BeltItemState[] items, Direction forward, Direction face) {
        if (state.onContraption || belt.getLevel() == null)
            return;
        for (int i = 0; i < items.length; i++) {
            BeltRenderer.BeltItemState item = items[i];
            int segment = Math.clamp((int) Math.floor(item.offset()), 0, Math.max(belt.beltLength - 1, 0));
            BlockPos at = state.blockPos.relative(forward, segment).relative(face);
            items[i] = new BeltRenderer.BeltItemState(item.state(), item.offset(), item.sideOffset(),
                LightCoordsUtil.getLightCoords(belt.getLevel(), at), item.upright(), item.box(), item.angle(), item.count());
        }
    }

    @WrapOperation(method = SUBMIT, at = @At(value = "INVOKE", target = "Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer;renderItem(Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer$BeltRenderState;Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer$BeltItemState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V"))
    private void create_sticky$renderStuckItem(BeltRenderer renderer, BeltRenderer.BeltRenderState state,
                                               BeltRenderer.BeltItemState item, PoseStack ms, SubmitNodeCollector queue,
                                               Operation<Void> original) {
        StickyBeltRenderState sticky = (StickyBeltRenderState) state;
        if (sticky.create_sticky$forward() == null)
            original.call(renderer, state, item, ms, queue);
        else
            StickyBeltLook.renderVerticalItem(item, sticky.create_sticky$forward(), sticky.create_sticky$face(), ms, queue);
    }

    /** The items underneath: Create's way of drawing them on top, turned over the belt's middle line. */
    @Inject(method = SUBMIT, at = @At("TAIL"))
    private void create_sticky$renderUnder(BeltRenderer.BeltRenderState state, PoseStack ms, SubmitNodeCollector queue,
                                           CameraRenderState camera, CallbackInfo ci) {
        StickyBeltRenderState sticky = (StickyBeltRenderState) state;
        BeltRenderer.BeltItemState[] under = sticky.create_sticky$under();
        if (under == null || under.length == 0 || state.items == null)
            return;
        // Create left the pose at the belt's start
        Direction forward = sticky.create_sticky$forward();
        if (forward != null) {
            for (BeltRenderer.BeltItemState item : under)
                StickyBeltLook.renderVerticalItem(item, forward, sticky.create_sticky$face().getOpposite(), ms, queue);
            return;
        }
        Vec3 start = state.beltStartOffset;
        Vector3f axis = new Vector3f(state.directionVec.getX(), state.verticality, state.directionVec.getZ()).normalize();
        ms.pushPose();
        // turned over the line through the middle of the belt block
        ms.rotateAround(new Quaternionf().rotationAxis((float) Math.PI, axis), (float) (0.5 - start.x),
            (float) (0.5 - start.y), (float) (0.5 - start.z));
        for (BeltRenderer.BeltItemState item : under)
            ((BeltRendererAccessor) this).create_sticky$renderItem(state, item, ms, queue);
        ms.popPose();
    }
}
