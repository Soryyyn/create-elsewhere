package io.github.soryyyn.elsewhere.client.siphon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.zurrtum.create.client.AllFluidConfigs;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.QuadRenderHelper;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.client.gullet.GloamRenderTypes;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlockEntity;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * What moves in a Gloam Siphon, besides its filter: the liquid behind the glass, as high as it stands in it and darker
 * near the Gloam, the tongues of Gloam that reach into it, and what pours out of a receiver's spout through air. The rest
 * is the block model ({@code tools/siphon_model.py}).
 *
 * <p>Positions are in pixels on a Siphon whose mouth is up: it is drawn like that and turned.
 */
public class GloamSiphonRenderer extends SmartBlockEntityRenderer<GloamSiphonBlockEntity, GloamSiphonRenderer.State> {
    /** The face of the Gloam, the end of the glass, the mouth, and half as wide as what is behind the glass. */
    private static final float FACE = 7, SENDER_GLASS = 12.95f, RECEIVER_GLASS = 10.95f, MOUTH = 16, HALF = 5.7f;
    private static final float POUR_HALF = 1.5f;
    /** How much the liquid is darkened where it touches the Gloam, and how far from it. */
    private static final float DARKENED = 0.55f, DARKENS_WITHIN = 3;
    private static final int GLOAM = 0xFF1B1433, TONGUE = 0xFF231747;
    private static final int TONGUES = 10, TONGUE_TICKS = 80;

    public GloamSiphonRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    public static class State extends SmartRenderState {
        boolean mouthUp, open, receiver;
        float flow, filled, time;
        int gap;
        long seed;
        @Nullable Liquid liquid;
    }

    record Liquid(RenderType layer, TextureAtlasSprite still, TextureAtlasSprite flowing, int tint, int light) {
        /** Its colour at a height over the Gloam. */
        int colour(float over) {
            return ARGB.opaque(ARGB.srgbLerp(DARKENED * (1 - Mth.clamp(over / DARKENS_WITHIN, 0, 1)), tint, GLOAM));
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(GloamSiphonBlockEntity siphon, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        super.extractRenderState(siphon, state, partialTick, camera, crumbling);
        Level level = siphon.getLevel();
        state.mouthUp = siphon.facing() == Direction.UP;
        state.open = siphon.status().isOpen();
        state.receiver = siphon.isReceiver();
        state.flow = siphon.flow(partialTick);
        state.filled = siphon.filled(partialTick);
        state.gap = siphon.gap();
        state.time = AnimationTickHolder.getRenderTime(level);
        state.seed = siphon.getBlockPos().asLong();
        FluidStack inside = siphon.tank().isEmpty() ? siphon.passing() : siphon.tank().getFluid();
        state.liquid = inside.isEmpty() || state.filled < 0.01f && state.flow < 0.02f ? null : liquid(inside, level, state);
    }

    private static Liquid liquid(FluidStack stack, @Nullable Level level, State state) {
        FluidState fluid = stack.getFluid().defaultFluidState();
        BlockState block = fluid.createLegacyBlock();
        FluidModel model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid);
        RenderType layer = switch (model.layer()) {
            case SOLID -> RenderTypes.solidMovingBlock();
            case CUTOUT -> RenderTypes.cutoutMovingBlock();
            case TRANSLUCENT -> RenderTypes.translucentMovingBlock();
        };
        TextureAtlasSprite still = model.stillMaterial().sprite(), flowing = model.flowingMaterial().sprite();
        QuadRenderHelper.markSpriteActive(still);
        QuadRenderHelper.markSpriteActive(flowing);
        int tint = AllFluidConfigs.getTint(level instanceof BlockAndTintGetter getter ? getter : null, state.blockPos, block,
            model, stack.getFluid(), stack.getComponentChanges());
        return new Liquid(layer, still, flowing, ARGB.opaque(tint),
            LightCoordsUtil.lightCoordsWithEmission(state.lightCoords, block.getLightEmission()));
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        Liquid liquid = state.liquid;
        if (!state.open && liquid == null)
            return;
        poseStack.pushPose();
        poseStack.translate(0.5f, 0.5f, 0.5f);
        if (!state.mouthUp)
            poseStack.rotateDegrees(Axis.XP, 180);
        poseStack.translate(-0.5f, -0.5f, -0.5f);
        poseStack.scale(1 / 16f, 1 / 16f, 1 / 16f);
        if (state.open)
            collector.submitCustomGeometry(poseStack, GloamRenderTypes.PLAIN,
                (pose, buffer) -> tongues(state, pose, buffer));
        if (liquid != null)
            collector.submitCustomGeometry(poseStack, liquid.layer(), (pose, buffer) -> {
                inside(state, liquid, pose, buffer);
                if (state.receiver && state.gap > 0 && state.flow > 0.02f)
                    pour(state, liquid, pose, buffer);
            });
        poseStack.popPose();
    }

    /** They rise and sink in steps of half a pixel, just behind the glass; without liquid they hardly do. */
    private static void tongues(State state, PoseStack.Pose pose, VertexConsumer buffer) {
        Random random = new Random(state.seed);
        float most = state.filled > 0.05f ? state.receiver ? RECEIVER_GLASS - FACE : SENDER_GLASS - FACE : 0.5f;
        for (Direction side : Direction.Plane.HORIZONTAL)
            for (int i = 0; i < TONGUES; i++) {
                float phase = random.nextFloat(), big = 0.3f + 1.1f * random.nextFloat();
                int turns = 1 + random.nextInt(2);
                float wave = 1 + Mth.sin(Mth.TWO_PI * (turns * state.time / TONGUE_TICKS + phase));
                float high = Math.min(most, Math.round(2 * big * wave) / 2f);
                if (high > 0)
                    for (Vector3f at : side(side, HALF + 0.02f, i - TONGUES / 2f, i + 1 - TONGUES / 2f, FACE, FACE + high))
                        buffer.addVertex(pose, at.x, at.y, at.z).setColor(TONGUE).setUv(0.5f, 0.5f)
                            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT)
                            .setNormal(pose, 0, state.mouthUp ? 1 : -1, 0);
            }
    }

    /** The corners of a rectangle that faces {@code side}, {@code left} and {@code right} counted from its middle. */
    private static Vector3f[] side(Direction side, float out, float left, float right, float bottom, float top) {
        Direction across = side.getCounterClockWise();
        float x = 8 + side.getStepX() * out, z = 8 + side.getStepZ() * out;
        float x0 = x + across.getStepX() * left, z0 = z + across.getStepZ() * left;
        float x1 = x + across.getStepX() * right, z1 = z + across.getStepZ() * right;
        return new Vector3f[]{new Vector3f(x0, top, z0), new Vector3f(x0, bottom, z0), new Vector3f(x1, bottom, z1),
            new Vector3f(x1, top, z1)};
    }

    /** The liquid behind the glass: on the Gloam, or on the end of the glass if the mouth is down. */
    private static void inside(State state, Liquid liquid, PoseStack.Pose pose, VertexConsumer buffer) {
        float glass = state.receiver ? RECEIVER_GLASS : SENDER_GLASS, high = (glass - FACE) * state.filled;
        if (high < 0.05f)
            return;
        float bottom = state.mouthUp ? FACE : glass - high, end = bottom + high;
        for (Direction side : Direction.Plane.HORIZONTAL)
            for (float y = bottom; y < end; y++) {
                float top = Math.min(y + 1, end);
                Vector3f[] corners = side(side, HALF, -HALF, HALF, y, top);
                int low = liquid.colour(y - FACE), light = liquid.colour(top - FACE);
                for (int i = 0; i < corners.length; i++)
                    corner(buffer, pose, corners[i], i == 0 || i == 3 ? light : low,
                        liquid.still.getU((8 + (i < 2 ? -HALF : HALF)) / 16), liquid.still.getV(1 - corners[i].y / 16), side,
                        liquid.light);
            }
        cap(liquid, HALF, end, true, pose, buffer);
        cap(liquid, HALF, bottom, false, pose, buffer);
    }

    private static void cap(Liquid liquid, float half, float height, boolean up, PoseStack.Pose pose, VertexConsumer buffer) {
        float left = 8 - half, right = 8 + half, first = up ? left : right, last = up ? right : left;
        for (Vector3f at : new Vector3f[]{new Vector3f(left, height, first), new Vector3f(left, height, last),
            new Vector3f(right, height, last), new Vector3f(right, height, first)})
            corner(buffer, pose, at, liquid.colour(height - FACE), liquid.still.getU(at.x / 16), liquid.still.getV(at.z / 16),
                up ? Direction.UP : Direction.DOWN, liquid.light);
    }

    /** From the spout through the air to what takes it. The flowing texture has two blocks to a side. */
    private static void pour(State state, Liquid liquid, PoseStack.Pose pose, VertexConsumer buffer) {
        float half = POUR_HALF * state.flow, end = MOUTH + 16 * state.gap;
        float u0 = liquid.flowing.getU((8 - half) / 32), u1 = liquid.flowing.getU((8 + half) / 32);
        for (Direction side : Direction.Plane.HORIZONTAL)
            for (float from = MOUTH; from < end; from += 16) {
                Vector3f[] corners = side(side, half, -half, half, from, from + 16);
                for (int i = 0; i < corners.length; i++)
                    corner(buffer, pose, corners[i], liquid.tint, i < 2 ? u0 : u1,
                        liquid.flowing.getV(i == 0 || i == 3 ? 0.5f : 0), side, liquid.light);
            }
        cap(liquid, half, end, true, pose, buffer);
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, Vector3f at, int colour, float u, float v,
        Direction side, int light) {
        buffer.addVertex(pose, at.x, at.y, at.z).setColor(colour).setUv(u, v).setLight(light)
            .setNormal(pose, side.getStepX(), side.getStepY(), side.getStepZ());
    }
}
