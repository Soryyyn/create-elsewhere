package io.github.soryyyn.elsewhere.client.depths.weather;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.soryyyn.elsewhere.depths.weather.FrozenMobs;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * The ice a mob stands in while a Black Frost holds it: a block of ice a little bigger than the mob, square with the world, the
 * ice drawn as big as on a block. It grows up from the feet.
 */
public final class IceAround {
    private static final RenderType ICE = RenderTypes.entityTranslucentCull(TextureAtlas.LOCATION_BLOCKS);
    private static final Identifier SPRITE = Identifier.withDefaultNamespace("block/ice");
    private static final RenderStateDataKey<Float> GROWN = RenderStateDataKey.create(() -> "create_elsewhere ice");
    /** So much bigger than the mob on every side, about two pixels of a block: the mob's model reaches a little out of its box. */
    public static final float ROOM = 0.12f;

    private IceAround() {
    }

    public static void extract(Entity entity, EntityRenderState state, float partialTicks) {
        float grown = FrozenMobs.ice(entity, partialTicks);
        if (grown <= 0)
            return;
        ((FabricRenderState) state).setData(GROWN, grown);
        // partialTicks runs on through every tick, also while ClientLevelFrostMixin holds the age: the mob would tremble
        if (FrozenMobs.isFrozen(entity))
            state.ageInTicks = entity.tickCount + 1;
    }

    public static float grown(EntityRenderState state) {
        return ((FabricRenderState) state).getDataOrDefault(GROWN, 0f);
    }

    /** Where the pose stands at the mob's feet. */
    public static void submit(EntityRenderState state, PoseStack poses, SubmitNodeCollector collector) {
        float grown = grown(state);
        if (grown <= 0)
            return;
        TextureAtlasSprite ice = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).getSprite(SPRITE);
        float half = state.boundingBoxWidth / 2 + ROOM, high = (state.boundingBoxHeight + ROOM) * grown;
        collector.submitCustomGeometry(poses, ICE, (pose, buffer) -> box(pose, buffer, ice, state.lightCoords, half, high));
    }

    /** Only its outer faces, each cut into pieces no bigger than a block, every piece with as much of the ice as it is big. */
    private static void box(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite ice, int light, float half, float high) {
        for (float y = 0; y < high; y++) {
            float top = Math.min(y + 1, high);
            for (float a = -half; a < half; a++) {
                float b = Math.min(a + 1, half), across = b - a, up = top - y;
                quad(pose, buffer, ice, light, across, up, 0, 0, -1, b, y, -half, a, y, -half, a, top, -half, b, top, -half);
                quad(pose, buffer, ice, light, across, up, 0, 0, 1, a, y, half, b, y, half, b, top, half, a, top, half);
                quad(pose, buffer, ice, light, across, up, -1, 0, 0, -half, y, a, -half, y, b, -half, top, b, -half, top, a);
                quad(pose, buffer, ice, light, across, up, 1, 0, 0, half, y, b, half, y, a, half, top, a, half, top, b);
            }
        }
        for (float a = -half; a < half; a++)
            for (float c = -half; c < half; c++) {
                float b = Math.min(a + 1, half), d = Math.min(c + 1, half);
                quad(pose, buffer, ice, light, b - a, d - c, 0, 1, 0, a, high, c, a, high, d, b, high, d, b, high, c);
                quad(pose, buffer, ice, light, b - a, d - c, 0, -1, 0, a, 0, d, a, 0, c, b, 0, c, b, 0, d);
            }
    }

    /** Four corners, counted the other way round from the clock as seen from outside: bottom left first. Of the picture only so much, from its bottom left, as the piece is big. */
    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite ice, int light, float across, float up, float nx, float ny, float nz,
        float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3) {
        float right = Mth.lerp(across, ice.getU0(), ice.getU1()), top = Mth.lerp(up, ice.getV1(), ice.getV0());
        corner(pose, buffer, light, nx, ny, nz, x0, y0, z0, ice.getU0(), ice.getV1());
        corner(pose, buffer, light, nx, ny, nz, x1, y1, z1, right, ice.getV1());
        corner(pose, buffer, light, nx, ny, nz, x2, y2, z2, right, top);
        corner(pose, buffer, light, nx, ny, nz, x3, y3, z3, ice.getU0(), top);
    }

    private static void corner(PoseStack.Pose pose, VertexConsumer buffer, int light, float nx, float ny, float nz, float x, float y, float z, float u, float v) {
        buffer.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
