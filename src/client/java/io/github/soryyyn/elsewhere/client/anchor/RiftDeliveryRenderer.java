package io.github.soryyyn.elsewhere.client.anchor;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.anchor.RiftDelivery;
import io.github.soryyyn.elsewhere.client.rift.RiftPackage;
import io.github.soryyyn.elsewhere.client.rift.RiftPassing;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** The rift on the floor ({@link PlayerRiftPool}) and the package that rises out of it. */
public class RiftDeliveryRenderer extends EntityRenderer<RiftDelivery, RiftDeliveryRenderer.State> {
    private static final SpriteId SWIRL =
        new SpriteId(TextureAtlas.LOCATION_BLOCKS, CreateElsewhere.asResource("block/gloam_rift_pool"));
    private static final RenderType POOL = RenderTypes.entityCutoutZOffset(TextureAtlas.LOCATION_BLOCKS);
    /** White, for colours of its own. */
    private static final RenderType LINES =
        RenderTypes.entityCutoutZOffset(CreateElsewhere.asResource("textures/block/gloam_rift_ripple.png"));
    /** How far a package turns on its way out, in degrees. */
    private static final float SPIN = 300;
    private static final float PIXEL = 1 / 16f;
    private static final RiftPassing.Pool PASSING = new RiftPassing.Pool(0.5f, RiftDelivery.POOL_RADIUS * 16);
    /** Blocks the pool can reach along each side. */
    private static final int FLOORS = 3;

    private final SpriteGetter sprites;

    public RiftDeliveryRenderer(EntityRendererProvider.Context context) {
        super(context);
        sprites = context.getSprites();
    }

    public static class State extends EntityRenderState implements PlayerRiftPool.Floor {
        /** The floor of the blocks round the entity, row by row. */
        private final float[] floors = new float[FLOORS * FLOORS];
        private int floorX, floorZ;
        private @Nullable RiftPackage box;
        private @Nullable RiftPassing passing;
        private @Nullable PlayerRiftPool pool;

        @Override
        public float at(float pixelsX, float pixelsZ) {
            int column = Mth.floor(x + pixelsX * PIXEL) - floorX, row = Mth.floor(z + pixelsZ * PIXEL) - floorZ;
            return column < 0 || row < 0 || column >= FLOORS || row >= FLOORS ? Float.NaN : floors[row * FLOORS + column];
        }

        @Override
        public float edgeAfter(float pixels, boolean alongX) {
            double middle = alongX ? x : z;
            return (float) ((Mth.floor(middle + pixels * PIXEL + 0.001) + 1 - middle) / PIXEL);
        }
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
        state.floorX = Mth.floor(entity.getX()) - 1;
        state.floorZ = Mth.floor(entity.getZ()) - 1;
        for (int i = 0; i < state.floors.length; i++)
            state.floors[i] = (float) (floor(entity.level(), state.floorX + i % FLOORS, state.floorZ + i / FLOORS,
                entity.getY()) - entity.getY());
        state.box = null;
        state.passing = null;
        float rising = entity.rising(partialTick);
        int half = Math.round(RiftDelivery.POOL_RADIUS / PIXEL * entity.poolOpen(partialTick));
        state.pool = half < 2 ? null : new PlayerRiftPool(half, rising, entity.getId(), state);
        if (rising <= 0 || entity.taken(partialTick) >= 1)
            return;
        RiftPackage.Pose pose = pose(entity, state, partialTick, rising);
        if (rising < RiftPassing.OUT_TICKS)
            state.passing = new RiftPassing(entity.box(), false, rising, pose, PASSING, Vec3.ZERO, state.lightCoords);
        else
            state.box = new RiftPackage(entity.box(), pose, 0, Vec3.ZERO, state.lightCoords);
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

    private static RiftPackage.Pose pose(RiftDelivery entity, State state, float partialTick, float rising) {
        float left = 1 - Math.min(1, rising / RiftPassing.OUT_TICKS), taken = entity.taken(partialTick);
        double bob = 0.04 * Mth.sin(state.ageInTicks / 60 * Mth.TWO_PI);
        Vec3 pos = new Vec3(0, RiftDelivery.HEIGHT + bob, 0)
            .lerp(entity.toPlayer(partialTick), taken * taken);
        float size = 1 - 0.8f * taken;
        return new RiftPackage.Pose(pos.scale(16), SPIN * left * left - state.ageInTicks, size, size);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        PlayerRiftPool pool = state.pool;
        if (pool != null) {
            TextureAtlasSprite swirl = sprites.get(SWIRL);
            collector.submitCustomGeometry(poseStack, POOL, (pose, buffer) -> pool.drawSwirl(pose, buffer, swirl));
            collector.submitCustomGeometry(poseStack, LINES, pool::drawLines);
        }
        if (state.box != null)
            state.box.submit(poseStack, collector);
        if (state.passing != null)
            state.passing.submit(poseStack, collector);
    }
}
