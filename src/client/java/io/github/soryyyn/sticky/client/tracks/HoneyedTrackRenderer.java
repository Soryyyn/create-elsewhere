package io.github.soryyyn.sticky.client.tracks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.AllFluids;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import io.github.soryyyn.sticky.tracks.HoneyedTracks;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.FluidStateModelSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the coat of honey on honeyed track: patches of Create's honey (drawn like the fluid in its tanks) along the tops
 * of the rails, a little wider than them, with drips hanging down their sides. Always the same for the same block.
 */
public final class HoneyedTrackRenderer {
    private static final int RANGE = 64;
    private static final float PIXEL = 1 / 16f;

    private HoneyedTrackRenderer() {
    }

    public static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(HoneyedTrackRenderer::submit);
    }

    private static void submit(LevelRenderContext context) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null)
            return;
        Vec3 camera = context.levelState().cameraRenderState.pos;
        BlockPos center = BlockPos.containing(camera);
        FluidStateModelSet models = Minecraft.getInstance().getModelManager().getFluidStateModelSet();
        PoseStack poseStack = context.poseStack();
        int chunks = RANGE >> 4;
        for (int dx = -chunks; dx <= chunks; dx++)
            for (int dz = -chunks; dz <= chunks; dz++) {
                int chunkX = (center.getX() >> 4) + dx;
                int chunkZ = (center.getZ() >> 4) + dz;
                if (!level.hasChunk(chunkX, chunkZ))
                    continue;
                for (BlockPos pos : HoneyedTracks.in(level.getChunk(chunkX, chunkZ))) {
                    if (!pos.closerThan(center, RANGE) || !HoneyedTracks.honeyed(level, pos))
                        continue;
                    List<HoneyedTrackRails.Way> ways = HoneyedTrackRails.of(level.getBlockState(pos));
                    if (ways.isEmpty())
                        continue;
                    Coat coat = new Coat(context, level, models, pos, LightCoordsUtil.getLightCoords(level, pos.above()));
                    RandomSource random = RandomSource.create(pos.asLong());
                    for (HoneyedTrackRails.Way way : ways) {
                        poseStack.pushPose();
                        poseStack.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
                        poseStack.mulPose(way.frame());
                        coat.rail(poseStack, way, -HoneyedTrackRails.GAUGE, random);
                        coat.rail(poseStack, way, HoneyedTrackRails.GAUGE, random);
                        poseStack.popPose();
                    }
                }
            }
    }

    private record Coat(LevelRenderContext context, ClientLevel level, FluidStateModelSet models, BlockPos pos,
                        int light) {
        /**
         * Patches along the rail centred on x: each one a slab as wide as the rail's top with rounded ends (a wider,
         * shorter slab under it hangs a little over each edge), some with a drip down one side.
         */
        void rail(PoseStack poseStack, HoneyedTrackRails.Way way, float x, RandomSource random) {
            float half = HoneyedTrackRails.CAP / 2;
            float top = way.top();
            float end = way.half();
            float z = -end + random.nextInt(3) * PIXEL;
            while (z < end) {
                float length = (3 + random.nextInt(5)) * PIXEL;
                float z1 = Math.min(z + length, end);
                float lift = random.nextInt(2) * 0.002f;
                box(poseStack, x - half, top - 0.01f, z, x + half, top + 0.75f * PIXEL + lift, z1, false);
                if (z1 - z > 2 * PIXEL)
                    box(poseStack, x - half - 0.35f * PIXEL, top - 0.01f, z + PIXEL, x + half + 0.35f * PIXEL,
                        top + 0.5f * PIXEL + lift, z1 - PIXEL, false);
                if (random.nextFloat() < 0.6f) {
                    // a drip down the outside or the inside of the rail's top
                    float side = random.nextBoolean() ? 1 : -1;
                    float edge = x + side * (half + 0.1f * PIXEL);
                    float at = z + random.nextFloat() * (z1 - z - PIXEL);
                    float drop = (2 + random.nextInt(3)) * PIXEL;
                    box(poseStack, Math.min(edge, edge + side * PIXEL * 0.6f), top - drop, at,
                        Math.max(edge, edge + side * PIXEL * 0.6f), top + 0.4f * PIXEL, at + PIXEL, true);
                }
                z = z1 + (1 + random.nextInt(4)) * PIXEL;
            }
        }

        void box(PoseStack poseStack, float x0, float y0, float z0, float x1, float y1, float z1, boolean bottom) {
            if (x1 <= x0 || z1 <= z0)
                return;
            FluidRenderHelper.extractFluidRenderState(level, pos, models, AllFluids.HONEY, DataComponentPatch.EMPTY, x0,
                y0, z0, x1, y1, z1, light, bottom, false).submit(poseStack, context.submitNodeCollector());
        }
    }
}
