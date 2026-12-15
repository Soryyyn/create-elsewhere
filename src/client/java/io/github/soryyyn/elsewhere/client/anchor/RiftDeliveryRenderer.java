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

/** The round pool on the floor under a player, laid over the blocks there, and the package that rises out of it. */
public class RiftDeliveryRenderer extends EntityRenderer<RiftDelivery, RiftDeliveryRenderer.State> {
    private static final RenderType POOL =
        RenderTypes.entityCutoutZOffset(CreateElsewhere.asResource("textures/entity/player_rift.png"));
    /** The frames of the texture, one under the other, and how long one shows. */
    private static final int FRAMES = 16;
    private static final float FRAME_TICKS = 2;
    private static final float SPIN = 540, HOP = 0.3f, SUNK = -0.45f, LYING_OVER = 0.01f;
    /** In ticks. */
    private static final float LAG = 7;

    public RiftDeliveryRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** A piece of the pool on one block, in blocks from the entity. */
    private record Piece(float x0, float z0, float x1, float z1, float y) {
    }

    public static class State extends EntityRenderState {
        private final List<Piece> pool = new ArrayList<>();
        private List<WarpedPackage> box = List.of();
        private float poolX, poolZ, radius;
        private int frame;
        private boolean risen;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected AABB getBoundingBoxForCulling(RiftDelivery entity, float partialTick) {
        return super.getBoundingBoxForCulling(entity, partialTick).inflate(RiftDelivery.POOL_RADIUS * 2, 1,
            RiftDelivery.POOL_RADIUS * 2);
    }

    @Override
    protected float getShadowRadius(State state) {
        return state.risen ? 0.3f : 0;
    }

    @Override
    public void extractRenderState(RiftDelivery entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        Vec3 pool = entity.pool();
        state.radius = RiftDelivery.POOL_RADIUS * entity.poolOpen(partialTick);
        state.poolX = (float) (pool.x - entity.getX());
        state.poolZ = (float) (pool.z - entity.getZ());
        state.frame = (int) (state.ageInTicks / FRAME_TICKS) % FRAMES;
        state.pool.clear();
        if (state.radius > 0.05f)
            lay(entity.level(), entity.position(), pool, state);
        state.risen = entity.risen(partialTick) >= 1 && entity.taken(partialTick) == 0;
        state.box = box(entity, state, partialTick);
    }

    private static void lay(Level level, Vec3 origin, Vec3 pool, State state) {
        float r = state.radius;
        for (int x = Mth.floor(pool.x - r); x <= Mth.floor(pool.x + r); x++)
            for (int z = Mth.floor(pool.z - r); z <= Mth.floor(pool.z + r); z++) {
                double floor = floor(level, x, z, pool.y);
                if (Double.isNaN(floor))
                    continue;
                state.pool.add(new Piece((float) (Math.max(x, pool.x - r) - origin.x),
                    (float) (Math.max(z, pool.z - r) - origin.z), (float) (Math.min(x + 1, pool.x + r) - origin.x),
                    (float) (Math.min(z + 1, pool.z + r) - origin.z), (float) (floor - origin.y) + LYING_OVER));
            }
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
        double hop = HOP * 6.75 * risen * risen * left;
        Vec3 out = new Vec3(state.poolX * 0.35 * gone, Mth.lerp(gone, RiftDelivery.HEIGHT, SUNK) + hop + bob,
            state.poolZ * 0.35 * gone);
        Vec3 pos = out.lerp(entity.toPlayer(partialTick), taken * taken);
        float size = (1 - 0.95f * gone) * (1 - 0.8f * taken);
        return new WarpedPackage.Pose(pos.scale(16), state.ageInTicks + SPIN * gone, size, size,
            Math.min(1, 1.3f * gone));
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        if (!state.pool.isEmpty())
            collector.submitCustomGeometry(poseStack, POOL, (pose, buffer) -> state.pool.forEach(piece -> {
                corner(state, pose, buffer, piece.x0, piece.y, piece.z0);
                corner(state, pose, buffer, piece.x0, piece.y, piece.z1);
                corner(state, pose, buffer, piece.x1, piece.y, piece.z1);
                corner(state, pose, buffer, piece.x1, piece.y, piece.z0);
            }));
        state.box.forEach(face -> face.submit(poseStack, collector));
    }

    private static void corner(State state, PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z) {
        float u = (x - state.poolX) / state.radius / 2 + 0.5f, v = (z - state.poolZ) / state.radius / 2 + 0.5f;
        buffer.addVertex(pose, x, y, z).setColor(-1).setUv(u, (state.frame + v) / FRAMES)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
