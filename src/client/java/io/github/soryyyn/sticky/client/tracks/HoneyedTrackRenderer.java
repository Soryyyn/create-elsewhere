package io.github.soryyyn.sticky.client.tracks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.AllFluids;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import io.github.soryyyn.sticky.tracks.HoneyedTracks;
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
 * Draws the coat of honey on honeyed track: a few puddles of Create's honey (drawn like the fluid in its tanks) on top
 * of the ties, always the same ones for the same block. Each puddle is two thin, crossed slabs, so it looks round in
 * pixels.
 */
public final class HoneyedTrackRenderer {
    private static final int RANGE = 64;
    /** On top of the ties, under the top of the rails (0.28). */
    private static final float HEIGHT = 0.19f;
    private static final float THICK = 1 / 32f;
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
                    poseStack.pushPose();
                    poseStack.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
                    puddles(context, poseStack, level, models, pos);
                    poseStack.popPose();
                }
            }
    }

    /** Five puddles, one in each of five slots over the block, shifted and sized a little at random. */
    private static void puddles(LevelRenderContext context, PoseStack poseStack, ClientLevel level,
        FluidStateModelSet models, BlockPos pos) {
        RandomSource random = RandomSource.create(pos.asLong());
        int light = LightCoordsUtil.getLightCoords(level, pos.above());
        int[][] slots = {{4, 4}, {11, 4}, {8, 8}, {4, 12}, {12, 12}};
        for (int i = 0; i < slots.length; i++) {
            int cx = slots[i][0] + random.nextInt(3) - 1;
            int cz = slots[i][1] + random.nextInt(3) - 1;
            int w = 3 + random.nextInt(2);
            int h = 2 + random.nextInt(2);
            float y = HEIGHT + i * 0.002f;
            slab(context, poseStack, level, models, pos, cx - w, cz - h + 1, cx + w, cz + h - 1, y, light);
            slab(context, poseStack, level, models, pos, cx - w + 1, cz - h, cx + w - 1, cz + h, y + 0.001f, light);
        }
    }

    private static void slab(LevelRenderContext context, PoseStack poseStack, ClientLevel level,
        FluidStateModelSet models, BlockPos pos, int x0, int z0, int x1, int z1, float y, int light) {
        float xMin = Math.clamp(x0, 0, 16) * PIXEL;
        float zMin = Math.clamp(z0, 0, 16) * PIXEL;
        float xMax = Math.clamp(x1, 0, 16) * PIXEL;
        float zMax = Math.clamp(z1, 0, 16) * PIXEL;
        if (xMax <= xMin || zMax <= zMin)
            return;
        FluidRenderHelper.extractFluidRenderState(level, pos, models, AllFluids.HONEY, DataComponentPatch.EMPTY, xMin,
            y, zMin, xMax, y + THICK, zMax, light, false, false).submit(poseStack, context.submitNodeCollector());
    }
}
