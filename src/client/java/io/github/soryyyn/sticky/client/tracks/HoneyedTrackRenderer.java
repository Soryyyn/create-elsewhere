package io.github.soryyyn.sticky.client.tracks;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.soryyyn.sticky.tracks.HoneyedTracks;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import java.util.List;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

/** Draws the film of honey on the rails of honeyed track near the camera (see {@link HoneyCoat}). */
public final class HoneyedTrackRenderer {
    private static final int RANGE = 64;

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
                    List<BlockStateModelPart> film = HoneyCoat.of(level, pos, level.getBlockState(pos));
                    if (film.isEmpty())
                        continue;
                    poseStack.pushPose();
                    poseStack.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
                    context.submitNodeCollector().submitBlockModel(poseStack, RenderTypes.translucentMovingBlock(),
                        film, BlockModelRenderState.EMPTY_TINTS, LightCoordsUtil.getLightCoords(level, pos),
                        OverlayTexture.NO_OVERLAY, 0);
                    poseStack.popPose();
                }
            }
    }
}
