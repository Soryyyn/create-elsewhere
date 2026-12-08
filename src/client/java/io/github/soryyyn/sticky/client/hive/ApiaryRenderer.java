package io.github.soryyyn.sticky.client.hive;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import io.github.soryyyn.sticky.hive.HoneyTank;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.soryyyn.sticky.CreateSticky;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The inside of an apiary, seen through the sight glasses: dark comb walls, and the honey (or Royal Jelly) like the
 * fluid in Create's tanks, a fluid box from the bottom board up to the fill level. Drawn by the controller for the
 * whole apiary. The comb is a box turned inside out (its faces look inward), so through a sight glass you see the far
 * wall of the hive, never the world behind it.
 */
public class ApiaryRenderer implements BlockEntityRenderer<ApiaryBlockEntity, ApiaryRenderer.State> {
    /** The walls, bottom board and lid the honey sits inside of, in blocks. */
    private static final float WALL = 2 / 16f;
    private static final float FLOOR = 2 / 16f;
    private static final float LID = 3 / 16f;
    /** The comb walls sit just inside the hive's outer faces, behind the glass and in front of the honey. */
    private static final float COMB = 1 / 16f;
    private static final SpriteId INSIDE = new SpriteId(TextureAtlas.LOCATION_BLOCKS,
        CreateSticky.asResource("block/apiary_inside"));
    /** The inside is a little darker than outside. */
    private static final int SHADE = 0xFFB8B8B8;

    public ApiaryRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        FluidRenderHelper.@Nullable FluidRenderState fluid;
        boolean inside;
        int width;
        int height;
        int light;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ApiaryBlockEntity apiary, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(apiary, state, partialTick, camera, crumbling);
        state.fluid = null;
        state.inside = false;
        if (!(apiary.getLevel() instanceof ClientLevel level) || !apiary.isController())
            return;
        state.inside = true;
        state.width = apiary.getWidth();
        state.height = apiary.getHeight();
        state.light = LightCoordsUtil.getLightCoords(level, apiary.getBlockPos().above(apiary.getHeight()));
        HoneyTank tank = apiary.honey();
        FluidStack stack = tank.getFluid();
        int capacity = tank.capacityMillibuckets();
        if (stack.isEmpty() || capacity <= 0)
            return;
        float fill = Math.clamp(tank.millibuckets() / (float) capacity, 0, 1);
        int width = apiary.getWidth();
        float top = FLOOR + fill * (apiary.getHeight() - FLOOR - LID);
        if (top <= FLOOR + 0.01f)
            return;
        state.fluid = FluidRenderHelper.extractFluidRenderState(level, apiary.getBlockPos(),
            Minecraft.getInstance().getModelManager().getFluidStateModelSet(), stack.getFluid(),
            stack.getComponentChanges(), WALL, FLOOR, WALL, width - WALL, top, width - WALL,
            state.light, false, false);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.inside) {
            TextureAtlasSprite comb = Minecraft.getInstance().getAtlasManager().get(INSIDE);
            collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(TextureAtlas.LOCATION_BLOCKS),
                (pose, consumer) -> inside(pose, consumer, comb, state.width, state.height, state.light));
        }
        if (state.fluid != null)
            state.fluid.submit(poseStack, collector);
    }

    /**
     * The comb box, {@code COMB} in from the hive's outer faces, every face looking inward (so from outside only the
     * far ones show). One comb tile per block.
     */
    private static void inside(PoseStack.Pose pose, VertexConsumer consumer, TextureAtlasSprite comb, int width,
        int height, int light) {
        float lo = COMB, side = width - 2 * COMB, tall = height - 2 * COMB, far = width - COMB, top = height - COMB;
        // floor (looks up), ceiling (looks down)
        face(pose, consumer, comb, light, new Vector3f(lo, lo, lo), new Vector3f(1, 0, 0), new Vector3f(0, 0, 1),
            side, side, 0, 1, 0);
        face(pose, consumer, comb, light, new Vector3f(lo, top, far), new Vector3f(1, 0, 0), new Vector3f(0, 0, -1),
            side, side, 0, -1, 0);
        // the four walls, each looking into the hive
        face(pose, consumer, comb, light, new Vector3f(lo, top, far), new Vector3f(0, 0, -1), new Vector3f(0, -1, 0),
            side, tall, 1, 0, 0);
        face(pose, consumer, comb, light, new Vector3f(far, top, lo), new Vector3f(0, 0, 1), new Vector3f(0, -1, 0),
            side, tall, -1, 0, 0);
        face(pose, consumer, comb, light, new Vector3f(lo, top, lo), new Vector3f(1, 0, 0), new Vector3f(0, -1, 0),
            side, tall, 0, 0, 1);
        face(pose, consumer, comb, light, new Vector3f(far, top, far), new Vector3f(-1, 0, 0), new Vector3f(0, -1, 0),
            side, tall, 0, 0, -1);
    }

    /**
     * A face from its top left corner {@code origin}, running {@code across} along {@code right} and {@code down} along
     * {@code below}, cut where it crosses a block edge so each block shows one whole tile. Corners go top left, bottom
     * left, bottom right, top right, like vanilla's block faces, so the face looks toward its normal.
     */
    private static void face(PoseStack.Pose pose, VertexConsumer consumer, TextureAtlasSprite sprite, int light,
        Vector3f origin, Vector3f right, Vector3f below, float across, float down, float nx, float ny, float nz) {
        // in sixteenths of a block, so the cuts land exactly on block edges
        int inset = Math.round(COMB * 16), wide = Math.round(across * 16), deep = Math.round(down * 16);
        for (int a = 0; a < wide; ) {
            int a1 = Math.min(wide, ((inset + a) / 16 + 1) * 16 - inset);
            float x0 = a / 16f, x1 = a1 / 16f, u0 = (inset + a) % 16 / 16f, u1 = u0 + (a1 - a) / 16f;
            for (int b = 0; b < deep; ) {
                int b1 = Math.min(deep, ((inset + b) / 16 + 1) * 16 - inset);
                float y0 = b / 16f, y1 = b1 / 16f, v0 = (inset + b) % 16 / 16f, v1 = v0 + (b1 - b) / 16f;
                vertex(pose, consumer, sprite, light, origin, right, below, x0, y0, u0, v0, nx, ny, nz);
                vertex(pose, consumer, sprite, light, origin, right, below, x0, y1, u0, v1, nx, ny, nz);
                vertex(pose, consumer, sprite, light, origin, right, below, x1, y1, u1, v1, nx, ny, nz);
                vertex(pose, consumer, sprite, light, origin, right, below, x1, y0, u1, v0, nx, ny, nz);
                b = b1;
            }
            a = a1;
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, TextureAtlasSprite sprite, int light,
        Vector3f origin, Vector3f right, Vector3f below, float a, float b, float u, float v, float nx, float ny,
        float nz) {
        consumer.addVertex(pose, origin.x + right.x * a + below.x * b, origin.y + right.y * a + below.y * b,
                origin.z + right.z * a + below.z * b)
            .setColor(SHADE)
            .setUv(sprite.getU(u), sprite.getV(v))
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(nx, ny, nz);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
