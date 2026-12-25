package io.github.soryyyn.elsewhere.client.depths.pressure.imploder;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import com.zurrtum.create.content.logistics.box.PackageItem;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.depths.pressure.imploder.ImploderLook.Door;
import io.github.soryyyn.elsewhere.client.depths.pressure.imploder.ImploderLook.Frame;
import io.github.soryyyn.elsewhere.depths.pressure.imploder.Act;
import io.github.soryyyn.elsewhere.depths.pressure.imploder.ImploderBelt;
import io.github.soryyyn.elsewhere.depths.pressure.imploder.ImploderBlock;
import io.github.soryyyn.elsewhere.depths.pressure.imploder.ImploderBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws an Imploder: the steel tunnel, the door at each of its ends, and the package that comes out of it. */
public class ImploderRenderer implements BlockEntityRenderer<ImploderBlockEntity, ImploderRenderer.State> {
    private static final RenderType TUNNEL = type("imploder"), MATTER = type("imploder_matter");
    private static final int NORTH = 0, EAST = 1, SOUTH = 2, WEST = 3, UP = 4, DOWN = 5;
    private static final float[][] NORMALS = {{0, 0, -1}, {1, 0, 0}, {0, 0, 1}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};
    /** Where the pictures lie on the tunnel's sheet, as tools/imploder.py puts them, and how big a sheet is. */
    private static final float[] SIDE = {0, 0}, END = {16, 0}, TOP = {32, 0}, UNDER = {48, 0}, INNER = {0, 24}, TILE = {48, 24}, DOOR = {0, 44};
    /** The piece of matter at rest and in three steps brighter, and the walls' inside in two steps of the light between the doors. */
    private static final float[][] PIECES = {{16, 24}, {24, 24}, {32, 24}, {40, 24}}, LIT = {INNER, {16, 44}, {32, 44}};
    private static final float SHEET = 64;
    /** The lower left corner of the socket in a wall, seen from outside. */
    private static final float[] SOCKET = {5, 3};
    private static final float PANE = 6;
    /** How much deeper the plates lie than the corner pieces at the sides, and on top, where they are level and only must not flicker. */
    private static final float SUNK = 0.5F, LEVEL = 0.02F;
    /** How tall a door is, and how far behind the tunnel's end it lies. Open, it is up in the roof: what would stick out on top is not drawn. */
    private static final float DOOR_TALL = ImploderLook.CEILING - ImploderLook.BELT_TOP, DOOR_NEAR = 1, DOOR_FAR = 2.5F;
    /** Which row of the matter's sheet a side has, how big a picture is there, and how far the matter lies over the package that it turns into. */
    private static final int[] ROWS = {2, 0, 2, 1, 3, 4};
    private static final float CELL = 12, OVER = 0.05F;
    /** Where a belt draws a package, seen from this block, and how big. */
    private static final float ON_BELT = -1 / 16F + 0.25F, AS_BIG = 1.5F;
    private final ItemModelResolver items;

    public ImploderRenderer(BlockEntityRendererProvider.Context context) {
        items = context.itemModelResolver();
    }

    private static RenderType type(String texture) {
        return RenderTypes.entityCutout(CreateElsewhere.asResource("textures/block/" + texture + ".png"));
    }

    public static class State extends BlockEntityRenderState {
        private @Nullable Frame frame;
        private boolean alongZ;
        /** The package in it, and how far the matter has turned into it. */
        private @Nullable ItemStackRenderState box;
        private int turned;
        private float half, tall;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ImploderBlockEntity imploder, State state, float partialTick, Vec3 camera, @Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(imploder, state, crumbling);
        if (imploder.getLevel() != null)
            state.lightCoords = LightCoordsUtil.max(state.lightCoords, LightCoordsUtil.getLightCoords(imploder.getLevel(), imploder.getBlockPos().above()));
        state.frame = BlockEntityBehaviour.get(imploder, AnimationBehaviour.TYPE) instanceof ImploderAir air ? air.frame(partialTick)
            : ImploderLook.frame(null, 0, imploder.pieces() > 0);
        state.alongZ = imploder.getBlockState().getValue(ImploderBlock.AXIS) == Direction.Axis.Z;
        state.box = null;
        Act act = imploder.act();
        ItemStack inside = imploder.inside();
        if (act == null || inside.isEmpty() || imploder.tick(act) < act.opens)
            return;
        ImploderBelt belt = imploder.belt();
        if (belt != null && belt.holds())
            return;
        state.box = new ItemStackRenderState();
        items.updateForTopItem(state.box, inside, ItemDisplayContext.FIXED, null, null, 0);
        state.turned = act == Act.SENDS ? 4 : ImploderLook.turned(imploder.tick(act));
        state.half = PackageItem.getWidth(inside) * 8;
        state.tall = PackageItem.getHeight(inside) * 16;
    }

    @Override
    public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        Frame frame = state.frame;
        if (frame == null)
            return;
        int light = state.lightCoords;
        if (state.box != null && state.turned > 0) {
            stack.pushPose();
            stack.translate(0.5F, ON_BELT, 0.5F);
            stack.rotate(Axis.YP, Mth.PI);
            stack.scale(AS_BIG, AS_BIG, AS_BIG);
            state.box.submit(stack, collector, light, OverlayTexture.NO_OVERLAY, 0);
            stack.popPose();
        }
        stack.pushPose();
        if (state.alongZ) {
            stack.translate(0.5F, 0, 0.5F);
            stack.rotate(Axis.YP, Mth.HALF_PI);
            stack.translate(-0.5F, 0, -0.5F);
        }
        stack.scale(1 / 16F, 1 / 16F, 1 / 16F);
        if (state.box != null && state.turned < 4) {
            int column = state.turned;
            float half = state.half, tall = state.tall;
            collector.submitCustomGeometry(stack, MATTER, (pose, buffer) -> matter(pose, buffer, column, half, tall, light));
        }
        collector.submitCustomGeometry(stack, TUNNEL, (pose, buffer) -> whole(pose, buffer, frame, light));
        stack.popPose();
    }

    /** What the package is still made of, with holes where it is a package already. */
    private static void matter(PoseStack.Pose pose, VertexConsumer buffer, int column, float half, float tall, int light) {
        float foot = ImploderLook.BELT_TOP, wide = half + OVER;
        sides(pose, buffer, new float[] {8 - wide, foot + OVER, 8 - wide}, new float[] {8 + wide, foot + tall + OVER, 8 + wide}, (side, x, y, z, out) -> {
            float across = side == NORTH ? 8 - x : side == EAST ? 8 - z : side == WEST ? z - 8 : x - 8;
            float down = side == UP ? CELL / 2 + z - 8 : side == DOWN ? CELL / 2 + 8 - z : CELL - (y - foot);
            out[0] = CELL * column + Mth.clamp(CELL / 2 + across, 0, CELL);
            out[1] = CELL * ROWS[side] + Mth.clamp(down, 0, CELL);
        }, light, 0b111111);
    }

    /** A roof and two walls, the eight corner pieces that hold them, the doors, and the piece of Stabilized Matter that shows in the socket of each wall. */
    private static void whole(PoseStack.Pose pose, VertexConsumer buffer, Frame frame, int light) {
        int window = frame.window(), within = frame.inside() == 0 ? light : LightCoordsUtil.FULL_BRIGHT;
        float[] lit = LIT[frame.inside()];
        SideTexel outside = ImploderRenderer::outside, inside = (side, x, y, z, out) -> inside(side, x, y, z, lit, out);
        float far = 16 - SUNK;
        float[] roofLow = {SUNK, ImploderLook.CEILING, SUNK}, roofHigh = {far, ImploderLook.HIGH - LEVEL, far};
        sides(pose, buffer, roofLow, roofHigh, outside, light, 0b011111);
        sides(pose, buffer, roofLow, roofHigh, inside, within, 1 << DOWN);
        for (boolean south : new boolean[] {false, true}) {
            float[] low = {SUNK, ImploderLook.LOW, south ? 16 - ImploderLook.WALL : SUNK}, high = {far, ImploderLook.CEILING, south ? far : ImploderLook.WALL};
            int inner = 1 << (south ? NORTH : SOUTH);
            sides(pose, buffer, low, high, outside, light, 0b101111 & ~inner);
            sides(pose, buffer, low, high, inside, within, inner);
        }
        float[] corner = new float[3];
        for (int i = 0; i < 8; i++) {
            for (int a = 0; a < 3; a++)
                corner[a] = ImploderLook.corner(i, a);
            piece(pose, buffer, i, corner, ImploderLook.side(i, 1) > 0 ? ImploderLook.PIECE : ImploderLook.WALL - LEVEL, light);
        }
        door(pose, buffer, frame.west(), false, light);
        door(pose, buffer, frame.east(), true, light);
        if (window >= 0)
            sides(pose, buffer, new float[] {SOCKET[0], SOCKET[1], SUNK - 0.03F}, new float[] {SOCKET[0] + PANE, SOCKET[1] + PANE, far + 0.03F}, (side, x, y, z, out) -> {
                out[0] = PIECES[window][0] + (side == NORTH ? SOCKET[0] + PANE - x : x - SOCKET[0]);
                out[1] = PIECES[window][1] + SOCKET[1] + PANE - y;
            }, window == 0 ? light : LightCoordsUtil.FULL_BRIGHT, 1 << NORTH | 1 << SOUTH);
    }

    /** The door at that end. Where it leaves its place it slips into a wall, so the steel's picture moves along with it. */
    private static void door(PoseStack.Pose pose, VertexConsumer buffer, Door door, boolean east, int light) {
        float near = Math.max(DOOR_NEAR + door.in(), SUNK + 0.1F), far = near + DOOR_FAR - DOOR_NEAR;
        float foot = door.foot(), top = Math.min(foot + DOOR_TALL, ImploderLook.HIGH - 0.1F), left = ImploderLook.WALL + door.aside(), right = 16 - ImploderLook.WALL + door.aside();
        sides(pose, buffer, new float[] {east ? 16 - far : near, foot, left}, new float[] {east ? 16 - near : far, top, right}, (side, x, y, z, out) -> {
            out[0] = DOOR[0] + (side == EAST ? right - z : z - left);
            out[1] = DOOR[1] + (side == UP ? 0.5F : side == DOWN ? DOOR_TALL - 0.5F : DOOR_TALL - y + foot);
        }, light, 0b111010);
    }

    /** One of the eight, from its outer corner inward, so deep across the belt. It wears the same tile on every side. */
    private static void piece(PoseStack.Pose pose, VertexConsumer buffer, int i, float[] corner, float deep, int light) {
        float[] low = new float[3], high = new float[3], middle = new float[2];
        for (int a = 0; a < 3; a++) {
            float inner = corner[a] - ImploderLook.side(i, a) * (a == 2 ? deep : ImploderLook.PIECE);
            low[a] = Math.min(corner[a], inner);
            high[a] = Math.max(corner[a], inner);
        }
        sides(pose, buffer, low, high, (side, x, y, z, out) -> {
            onCube(side, i, x, y, z, corner, out);
            onCube(side, i, (low[0] + high[0]) / 2, (low[1] + high[1]) / 2, (low[2] + high[2]) / 2, corner, middle);
            out[0] += TILE[0] - (middle[0] > 4 ? 4 : 0);
            out[1] += TILE[1] - (middle[1] > 4 ? 4 : 0);
        }, light, 0b111111);
    }

    /** Which pixel of a side of the cube of 8 pixels that the pieces make is at that place on piece {@code i}. */
    private static void onCube(int side, int i, float x, float y, float z, float[] corner, float[] out) {
        float cx = inCube(i, 0, x, corner), cy = inCube(i, 1, y, corner), cz = inCube(i, 2, z, corner);
        out[0] = side == NORTH ? 8 - cx : side == EAST ? 8 - cz : side == WEST ? cz : cx;
        out[1] = side == UP ? cz : side == DOWN ? 8 - cz : 8 - cy;
    }

    /** Where a place on piece {@code i} is along that axis in the cube of 8 pixels that the pieces make. */
    private static float inCube(int i, int axis, float at, float[] corner) {
        float in = (corner[axis] - at) * ImploderLook.side(i, axis);
        return ImploderLook.side(i, axis) > 0 ? 8 - in : in;
    }

    private static void outside(int side, float x, float y, float z, float[] out) {
        float[] from = side == UP ? TOP : side == DOWN ? UNDER : side == NORTH || side == SOUTH ? SIDE : END;
        out[0] = from[0] + (side == NORTH ? 16 - x : side == EAST ? 16 - z : side == WEST ? z : x);
        out[1] = from[1] + (side == UP ? z : side == DOWN ? 16 - z : 16 - y);
    }

    private static void inside(int side, float x, float y, float z, float[] from, float[] out) {
        out[0] = from[0] + Mth.clamp(side == EAST || side == WEST ? z : x, 0, 16);
        out[1] = from[1] + Mth.clamp(side >= UP ? z : ImploderLook.CEILING - y, 0, 16);
    }

    /** Which pixel of a sheet is at a place on a side, in pixels of the block. */
    private interface SideTexel {
        void at(int side, float x, float y, float z, float[] out);
    }

    /** The sides of a box whose bit is set, each with its corners as seen from outside: top left first, then downward. */
    private static void sides(PoseStack.Pose pose, VertexConsumer buffer, float[] low, float[] high, SideTexel texel, int light, int which) {
        float[] uv = new float[2];
        for (int side = 0; side < 6; side++) {
            if ((which >> side & 1) == 0)
                continue;
            float nx = NORMALS[side][0], ny = NORMALS[side][1], nz = NORMALS[side][2];
            float ux = 0, uy = ny == 0 ? 1 : 0, uz = -ny;
            float rx = uy * nz - uz * ny, ry = uz * nx - ux * nz, rz = ux * ny - uy * nx;
            for (int corner = 0; corner < 4; corner++) {
                float a = corner < 2 ? -1 : 1, b = corner == 0 || corner == 3 ? 1 : -1;
                float x = along(low[0], high[0], nx + rx * a + ux * b), y = along(low[1], high[1], ny + ry * a + uy * b), z = along(low[2], high[2], nz + rz * a + uz * b);
                texel.at(side, x, y, z, uv);
                buffer.addVertex(pose, x, y, z).setColor(-1).setUv(uv[0] / SHEET, uv[1] / SHEET).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
            }
        }
    }

    private static float along(float low, float high, float where) {
        return where < 0 ? low : high;
    }

    /** Its walls reach below its block. */
    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
