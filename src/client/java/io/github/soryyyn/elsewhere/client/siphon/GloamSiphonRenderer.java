package io.github.soryyyn.elsewhere.client.siphon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
import org.joml.Quaternionf;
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
        Quaternionf turn = new Quaternionf();
        boolean open, receiver;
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
        state.turn = siphon.facing().getRotation();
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
        poseStack.rotate(state.turn);
        poseStack.translate(-0.5f, -0.5f, -0.5f);
        poseStack.scale(1 / 16f, 1 / 16f, 1 / 16f);
        Vector3f up = new Quaternionf(state.turn).conjugate().transform(new Vector3f(0, 1, 0));
        if (state.open)
            collector.submitCustomGeometry(poseStack, GloamRenderTypes.PLAIN,
                (pose, buffer) -> tongues(state, up, pose, buffer));
        if (liquid != null)
            collector.submitCustomGeometry(poseStack, liquid.layer(), (pose, buffer) -> {
                inside(state, liquid, up, pose, buffer);
                if (state.receiver && state.gap > 0 && state.flow > 0.02f)
                    pour(state, liquid, pose, buffer);
            });
        poseStack.popPose();
    }

    /** They rise and sink in steps of half a pixel, just behind the glass; without liquid they hardly do. */
    private static void tongues(State state, Vector3f up, PoseStack.Pose pose, VertexConsumer buffer) {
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
                            .setNormal(pose, up.x, up.y, up.z);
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

    /** The liquid between the Gloam and the end of the glass. It lies on whatever is below in the world. */
    private static void inside(State state, Liquid liquid, Vector3f up, PoseStack.Pose pose, VertexConsumer buffer) {
        Vector3f min = new Vector3f(8 - HALF, FACE, 8 - HALF);
        Vector3f max = new Vector3f(8 + HALF, state.receiver ? RECEIVER_GLASS : SENDER_GLASS, 8 + HALF);
        int axis = up.maxComponent();
        float high = (max.get(axis) - min.get(axis)) * state.filled;
        if (up.get(axis) > 0)
            max.setComponent(axis, min.get(axis) + high);
        else
            min.setComponent(axis, max.get(axis) - high);
        if (high < 0.05f)
            return;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Direction across = side.getCounterClockWise();
            float out = reach(side, min, max), left = -reach(across.getOpposite(), min, max), right = reach(across, min, max);
            for (float y = min.y; y < max.y; y++) {
                float top = Math.min(y + 1, max.y);
                Vector3f[] corners = side(side, out, left, right, y, top);
                int low = liquid.colour(y - FACE), light = liquid.colour(top - FACE);
                for (int i = 0; i < corners.length; i++) {
                    boolean above = i == 0 || i == 3;
                    corner(buffer, pose, corners[i], above ? light : low, liquid.still.getU((8 + (i < 2 ? left : right)) / 16),
                        liquid.still.getV(1 - corners[i].y / 16), side, liquid.light);
                }
            }
        }
        cap(liquid, min, max, max.y, true, pose, buffer);
        cap(liquid, min, max, min.y, false, pose, buffer);
    }

    /** How far the box goes from the middle to {@code side}. */
    private static float reach(Direction side, Vector3f min, Vector3f max) {
        return switch (side) {
            case EAST -> max.x - 8;
            case WEST -> 8 - min.x;
            case SOUTH -> max.z - 8;
            case NORTH -> 8 - min.z;
            case UP -> max.y - 8;
            case DOWN -> 8 - min.y;
        };
    }

    private static void cap(Liquid liquid, Vector3f min, Vector3f max, float height, boolean up, PoseStack.Pose pose,
        VertexConsumer buffer) {
        float first = up ? min.z : max.z, last = up ? max.z : min.z;
        for (Vector3f at : new Vector3f[]{new Vector3f(min.x, height, first), new Vector3f(min.x, height, last),
            new Vector3f(max.x, height, last), new Vector3f(max.x, height, first)})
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
        cap(liquid, new Vector3f(8 - half, 0, 8 - half), new Vector3f(8 + half, 0, 8 + half), end, true, pose, buffer);
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, Vector3f at, int colour, float u, float v,
        Direction side, int light) {
        buffer.addVertex(pose, at.x, at.y, at.z).setColor(colour).setUv(u, v).setLight(light)
            .setNormal(pose, side.getStepX(), side.getStepY(), side.getStepZ());
    }
}
