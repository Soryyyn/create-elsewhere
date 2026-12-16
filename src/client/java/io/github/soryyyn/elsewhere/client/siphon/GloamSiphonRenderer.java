package io.github.soryyyn.elsewhere.client.siphon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zurrtum.create.client.AllFluidConfigs;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.QuadRenderHelper;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.client.gullet.GloamRenderTypes;
import io.github.soryyyn.elsewhere.client.siphon.SiphonSpecks.Speck;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlockEntity;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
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
 * What moves in a Gloam Siphon. On a sender the liquid runs through the funnel in a straight column, gets darker and is
 * gone when it touches the Gloam; on a receiver it comes out of the Gloam and leaves through the spout. Rings run over
 * the Gloam meanwhile. The frame and the Gloam are block models.
 *
 * <p>All heights are in pixels on a Siphon that stands with its exit down, 0 being its exit and 32 its entry: it is
 * drawn like that and turned.
 */
public class GloamSiphonRenderer implements BlockEntityRenderer<GloamSiphonBlockEntity, GloamSiphonRenderer.State> {
    private static final float FUNNEL_HALF = 3.5f, SPOUT_HALF = 2.5f, FUNNEL_TOP = 31, SPOUT_END = 1;
    /** Where on its way to the Gloam the liquid starts to get darker. */
    private static final float DARKENS_FROM = 0.45f;
    private static final int GLOAM = 0xFF1B1433;
    private static final int RINGS = 2, RING_TICKS = 40;
    private static final int[] RING_COLOURS = {0xFF8BDCF7, 0xFFF773DB};
    private static final int RING_MIDDLE = 0xFF52309E, RING_END = 0xFF2B195B;

    public GloamSiphonRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        Quaternionf turn = new Quaternionf();
        boolean sends;
        float flow, time, end;
        List<Speck> specks = List.of();
        @Nullable Liquid liquid;
    }

    record Liquid(RenderType layer, TextureAtlasSprite still, TextureAtlasSprite flowing, int tint, int light) {
        /** Its colour, {@code dark} of the way to Gloam. */
        int colour(float dark) {
            return ARGB.opaque(ARGB.srgbLerp(Mth.clamp(dark, 0, 1), tint, GLOAM));
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(GloamSiphonBlockEntity siphon, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(siphon, state, crumbling);
        state.turn = siphon.facing().getOpposite().getRotation();
        state.sends = siphon.direction().sends();
        state.flow = siphon.flow(partialTick);
        state.time = AnimationTickHolder.getRenderTime(level);
        state.end = siphon.gap() == 0 ? SPOUT_END : -16 * siphon.gap();
        boolean flows = state.flow > 0.02f && !siphon.passing().isEmpty();
        state.liquid = flows ? liquid(siphon.passing(), level, state) : null;
        state.specks = flows ? SiphonSpecks.flowing(siphon, state.sends, state.time, state.flow)
            : siphon.status().isOpen() ? SiphonSpecks.idle(siphon, state.time, 1) : List.of();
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
        if (state.specks.isEmpty())
            return;
        poseStack.pushPose();
        poseStack.translate(0.5f, 0.5f, 0.5f);
        poseStack.rotate(state.turn);
        poseStack.translate(-0.5f, -0.5f, -0.5f);
        poseStack.scale(1 / 16f, 1 / 16f, 1 / 16f);
        Quaternionf back = new Quaternionf(state.turn).conjugate();
        Vector3f up = back.transform(new Vector3f(0, 1, 0));
        Quaternionf facing = new Quaternionf(back).mul(camera.orientation);
        Vector3f across = facing.transform(new Vector3f(1, 0, 0)), upward = facing.transform(new Vector3f(0, 1, 0));
        Liquid liquid = state.liquid;
        collector.submitCustomGeometry(poseStack, GloamRenderTypes.PLAIN, (pose, buffer) -> {
            Plain plain = new Plain(pose, buffer, up);
            for (Speck speck : state.specks)
                if (!speck.liquid())
                    plain.speck(speck, across, upward);
            if (liquid != null)
                rings(state, plain);
        });
        if (liquid != null)
            collector.submitCustomGeometry(poseStack, liquid.layer(), (pose, buffer) -> {
                column(state, liquid, pose, buffer);
                for (Speck speck : state.specks)
                    if (speck.liquid())
                        droplet(liquid, speck, across, upward, pose, buffer);
            });
        poseStack.popPose();
    }

    /** Flat colours at full brightness, lit as if they all faced up. */
    private record Plain(PoseStack.Pose pose, VertexConsumer buffer, Vector3f up) {
        void corner(float x, float y, float z, int colour) {
            buffer.addVertex(pose, x, y, z).setColor(colour).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, up.x, up.y, up.z);
        }

        void speck(Speck speck, Vector3f across, Vector3f upward) {
            for (Vector3f at : corners(speck, across, upward))
                corner(at.x, at.y, at.z, speck.colour());
        }

        /** @param faces 1 to be seen from the entry's side, -1 from the exit's */
        void bar(float x0, float z0, float x1, float z1, float height, int faces, int colour) {
            corner(x0, height, faces > 0 ? z0 : z1, colour);
            corner(x0, height, faces > 0 ? z1 : z0, colour);
            corner(x1, height, faces > 0 ? z1 : z0, colour);
            corner(x1, height, faces > 0 ? z0 : z1, colour);
        }
    }

    /** The corners of a square that faces the camera, against the clock from its lower left. */
    private static Vector3f[] corners(Speck speck, Vector3f across, Vector3f upward) {
        Vector3f right = new Vector3f(across).mul(speck.half()), top = new Vector3f(upward).mul(speck.half());
        return new Vector3f[]{new Vector3f(speck.at()).sub(right).sub(top), new Vector3f(speck.at()).add(right).sub(top),
            new Vector3f(speck.at()).add(right).add(top), new Vector3f(speck.at()).sub(right).add(top)};
    }

    /** Flat square rings running out over the face of the Gloam that the liquid goes through. */
    private static void rings(State state, Plain plain) {
        float height = state.sends ? SiphonSpecks.GLOAM_HIGH + 0.05f : SiphonSpecks.GLOAM_LOW - 0.05f;
        int faces = state.sends ? 1 : -1;
        for (int i = 0; i < RINGS; i++) {
            float t = Mth.positiveModulo(state.time + i * RING_TICKS / (float) RINGS, RING_TICKS) / RING_TICKS;
            float out = Mth.lerp(t, 2.6f, SiphonSpecks.GLOAM_HALF), line = (0.55f * (1 - t) + 0.1f) * state.flow;
            int colour = t < 0.25f ? RING_COLOURS[i] : t < 0.7f ? RING_MIDDLE : RING_END;
            float near = 8 - out, far = 8 + out, lift = height + faces * 0.02f * i;
            plain.bar(near, near, far, near + line, lift, faces, colour);
            plain.bar(near, far - line, far, far, lift, faces, colour);
            plain.bar(near, near + line, near + line, far - line, lift, faces, colour);
            plain.bar(far - line, near + line, far, far - line, lift, faces, colour);
        }
    }

    /** The liquid between the end of the Siphon and the Gloam, a slice a pixel so that it can get darker. */
    private static void column(State state, Liquid liquid, PoseStack.Pose pose, VertexConsumer buffer) {
        float gloam = state.sends ? SiphonSpecks.GLOAM_HIGH : SiphonSpecks.GLOAM_LOW;
        float end = state.sends ? FUNNEL_TOP : state.end;
        float inside = state.sends ? FUNNEL_TOP : SPOUT_END;
        float half = (state.sends ? FUNNEL_HALF : SPOUT_HALF) * state.flow;
        float bottom = Math.min(gloam, end), top = Math.max(gloam, end);
        for (float y = bottom; y < top; y++)
            for (Direction side : Direction.Plane.HORIZONTAL)
                slice(liquid, side, half, y, Math.min(y + 1, top), top, darkness(y, gloam, inside),
                    darkness(Math.min(y + 1, top), gloam, inside), pose, buffer);
        cap(liquid, half, end, state.sends, pose, buffer);
    }

    private static float darkness(float height, float gloam, float end) {
        float near = 1 - Math.min(1, Math.abs(height - gloam) / Math.abs(end - gloam));
        return (near - DARKENS_FROM) / (1 - DARKENS_FROM);
    }

    /** One pixel of one side. The flowing texture has two blocks to a side. */
    private static void slice(Liquid liquid, Direction side, float half, float y0, float y1, float top, float dark0,
        float dark1, PoseStack.Pose pose, VertexConsumer buffer) {
        Direction right = side.getCounterClockWise();
        float x = 8 + side.getStepX() * half, z = 8 + side.getStepZ() * half;
        float rx = right.getStepX() * half, rz = right.getStepZ() * half;
        float u0 = liquid.flowing.getU((8 - half) / 32), u1 = liquid.flowing.getU((8 + half) / 32);
        float from = (top - y1) % 16;
        float v1 = liquid.flowing.getV(from / 32), v0 = liquid.flowing.getV((from + y1 - y0) / 32);
        int low = liquid.colour(dark0), high = liquid.colour(dark1);
        corner(buffer, pose, x - rx, y1, z - rz, high, u0, v1, side, liquid.light);
        corner(buffer, pose, x - rx, y0, z - rz, low, u0, v0, side, liquid.light);
        corner(buffer, pose, x + rx, y0, z + rz, low, u1, v0, side, liquid.light);
        corner(buffer, pose, x + rx, y1, z + rz, high, u1, v1, side, liquid.light);
    }

    private static void cap(Liquid liquid, float half, float height, boolean up, PoseStack.Pose pose,
        VertexConsumer buffer) {
        float u0 = liquid.still.getU((8 - half) / 16), u1 = liquid.still.getU((8 + half) / 16);
        float v0 = liquid.still.getV((8 - half) / 16), v1 = liquid.still.getV((8 + half) / 16);
        float near = 8 - half, far = 8 + half, first = up ? near : far, last = up ? far : near;
        Direction side = up ? Direction.UP : Direction.DOWN;
        corner(buffer, pose, near, height, first, liquid.colour(0), u0, v0, side, liquid.light);
        corner(buffer, pose, near, height, last, liquid.colour(0), u0, v1, side, liquid.light);
        corner(buffer, pose, far, height, last, liquid.colour(0), u1, v1, side, liquid.light);
        corner(buffer, pose, far, height, first, liquid.colour(0), u1, v0, side, liquid.light);
    }

    private static void droplet(Liquid liquid, Speck speck, Vector3f across, Vector3f upward, PoseStack.Pose pose,
        VertexConsumer buffer) {
        Vector3f[] corners = corners(speck, across, upward);
        float u0 = liquid.still.getU(0.25f), u1 = liquid.still.getU(0.3125f);
        float v0 = liquid.still.getV(0.25f), v1 = liquid.still.getV(0.3125f);
        for (int i = 0; i < corners.length; i++)
            corner(buffer, pose, corners[i].x, corners[i].y, corners[i].z, liquid.colour(speck.dark()),
                i == 0 || i == 3 ? u0 : u1, i < 2 ? v1 : v0, Direction.UP, liquid.light);
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, int colour, float u,
        float v, Direction side, int light) {
        buffer.addVertex(pose, x, y, z).setColor(colour).setUv(u, v).setLight(light)
            .setNormal(pose, side.getStepX(), side.getStepY(), side.getStepZ());
    }
}
