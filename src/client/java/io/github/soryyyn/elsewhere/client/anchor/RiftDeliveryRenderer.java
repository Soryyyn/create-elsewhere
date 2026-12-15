package io.github.soryyyn.elsewhere.client.anchor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.anchor.RiftDelivery;
import io.github.soryyyn.elsewhere.client.rift.WarpedPackage;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The round rift on the floor, laid over the blocks there, and the package that rises out of it. */
public class RiftDeliveryRenderer extends EntityRenderer<RiftDelivery, RiftDeliveryRenderer.State> {
    /** White: the colours are {@link PlayerRiftPool}'s. */
    private static final RenderType POOL =
        RenderTypes.entityCutoutZOffset(CreateElsewhere.asResource("textures/block/gloam_rift_ripple.png"));
    private static final float SPIN = 540, HOP = 0.3f, SUNK = -0.45f, LYING_OVER = 0.01f;
    /** How far the package swings out over the pool on its way up, and how far round, in degrees. */
    private static final float SWING = 0.22f, SWIRL = 300;
    private static final float PIXEL = 1 / 16f;
    /** Blocks the pool can reach along each side. */
    private static final int FLOORS = 3;
    /** In ticks. */
    private static final float LAG = 7;

    public RiftDeliveryRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** A row of pixels of one colour, in blocks from the entity. */
    private record Row(float x0, float x1, float y, float z, int colour) {
    }

    public static class State extends EntityRenderState {
        /** The floor of the blocks round the entity, by {@link #floorAt}. */
        private final float[] floors = new float[FLOORS * FLOORS];
        private int floorX, floorZ;
        private List<WarpedPackage> box = List.of();
        private float radius;
        private int seed;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected AABB getBoundingBoxForCulling(RiftDelivery entity, float partialTick) {
        return super.getBoundingBoxForCulling(entity, partialTick).inflate(RiftDelivery.POOL_RADIUS, 1,
            RiftDelivery.POOL_RADIUS);
    }

    @Override
    public void extractRenderState(RiftDelivery entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.radius = RiftDelivery.POOL_RADIUS / PIXEL * entity.poolOpen(partialTick);
        state.seed = entity.getId();
        state.floorX = Mth.floor(entity.getX()) - 1;
        state.floorZ = Mth.floor(entity.getZ()) - 1;
        for (int i = 0; i < state.floors.length; i++)
            state.floors[i] = (float) (floor(entity.level(), state.floorX + i % FLOORS, state.floorZ + i / FLOORS,
                entity.getY()) - entity.getY());
        state.box = box(entity, state, partialTick);
    }

    /** The floor at x, z from the entity, or NaN. */
    private static float floorAt(State state, float x, float z) {
        int column = Mth.floor(state.x + x) - state.floorX, row = Mth.floor(state.z + z) - state.floorZ;
        return column < 0 || row < 0 || column >= FLOORS || row >= FLOORS ? Float.NaN
            : state.floors[row * FLOORS + column];
    }

    /** The height of the floor at x, z, at most a block over or under {@code y}, or NaN. */
    private static double floor(Level level, int x, int z, double y) {
        for (int up = 0; up >= -2; up--) {
            BlockPos pos = new BlockPos(x, Mth.floor(y + 0.01) + up, z);
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty())
                return level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                    ? pos.getY() + shape.max(Direction.Axis.Y) : Double.NaN;
        }
        return Double.NaN;
    }

    /** Its bottom leaves the pool later than its top, so it is pulled long on the way out. */
    private static List<WarpedPackage> box(RiftDelivery entity, State state, float partialTick) {
        float taken = entity.taken(partialTick);
        if (entity.risen(partialTick) <= 0 || taken >= 1)
            return List.of();
        float lag = LAG * (1 - Mth.smoothstep(entity.risen(partialTick)));
        return WarpedPackage.of(entity.box(), height -> pose(entity, state, partialTick, lag * (1 - height)), Vec3.ZERO,
            state.lightCoords);
    }

    private static WarpedPackage.Pose pose(RiftDelivery entity, State state, float partialTick, float behind) {
        float risen = entity.risen(partialTick - behind), taken = entity.taken(partialTick);
        float left = 1 - risen, gone = left * left;
        double bob = 0.04 * Mth.sin(state.ageInTicks / 60 * Mth.TWO_PI) * risen;
        double hop = HOP * 6.75 * risen * risen * left, swing = Mth.sin(Mth.PI * risen);
        Vec3 out = new Vec3(SWING * swing * swing, Mth.lerp(gone, RiftDelivery.HEIGHT, SUNK) + hop + bob, 0)
            .yRot(SWIRL * gone * Mth.DEG_TO_RAD);
        Vec3 pos = out.lerp(entity.toPlayer(partialTick), taken * taken);
        float size = (1 - 0.95f * gone) * (1 - 0.8f * taken);
        return new WarpedPackage.Pose(pos.scale(16), state.ageInTicks + SPIN * gone, size, size,
            Math.min(1, 1.3f * gone));
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        List<Row> pool = pool(state, camera);
        if (!pool.isEmpty())
            collector.submitCustomGeometry(poseStack, POOL, (pose, buffer) -> pool.forEach(row -> {
                corner(row, pose, buffer, row.x0, row.z);
                corner(row, pose, buffer, row.x0, row.z + PIXEL);
                corner(row, pose, buffer, row.x1, row.z + PIXEL);
                corner(row, pose, buffer, row.x1, row.z);
            }));
        state.box.forEach(face -> face.submit(poseStack, collector));
    }

    /** The pixels lie on those of the blocks under them. */
    private static List<Row> pool(State state, CameraRenderState camera) {
        List<Row> rows = new ArrayList<>();
        if (state.radius < 1)
            return rows;
        Vec3 eye = camera.pos.subtract(state.x, state.y, state.z).scale(1 / PIXEL);
        PlayerRiftPool pool = new PlayerRiftPool(state.radius, state.ageInTicks, eye, state.seed);
        int size = Mth.ceil(state.radius) + 1;
        float shiftX = (float) (Mth.floor(state.x / PIXEL) - state.x / PIXEL);
        float shiftZ = (float) (Mth.floor(state.z / PIXEL) - state.z / PIXEL);
        for (int k = -size; k <= size; k++) {
            float z = k + shiftZ;
            Row last = null;
            for (int i = -size; i <= size; i++) {
                float x = i + shiftX;
                int colour = pool.colour(x + 0.5f, z + 0.5f);
                float floor = colour == PlayerRiftPool.CLEAR ? Float.NaN
                    : floorAt(state, (x + 0.5f) * PIXEL, (z + 0.5f) * PIXEL) + LYING_OVER;
                boolean goesOn = last != null && last.colour == colour && last.y == floor;
                if (last != null && !goesOn)
                    rows.add(last);
                last = Float.isNaN(floor) ? null
                    : new Row(goesOn ? last.x0 : x * PIXEL, (x + 1) * PIXEL, floor, z * PIXEL, colour);
            }
            if (last != null)
                rows.add(last);
        }
        return rows;
    }

    private static void corner(Row row, PoseStack.Pose pose, VertexConsumer buffer, float x, float z) {
        buffer.addVertex(pose, x, row.y, z).setColor(row.colour).setUv(0.5f, 0.5f)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
