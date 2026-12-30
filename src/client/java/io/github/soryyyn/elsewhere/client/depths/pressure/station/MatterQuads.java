package io.github.soryyyn.elsewhere.client.depths.pressure.station;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

/** Squares of the moving Unstable Matter, or of one plain colour, that shine by themselves. */
final class MatterQuads {
    static final RenderType SHINES = RenderTypes.entityTranslucentEmissive(TextureAtlas.LOCATION_BLOCKS), LIT = RenderTypes.entityTranslucent(TextureAtlas.LOCATION_BLOCKS);
    /** There are that many pictures of it that go together. */
    private static final int PICTURES = 8;

    private MatterQuads() {
    }

    static TextureAtlasSprite matter(int picture) {
        int one = Math.floorMod(picture, PICTURES);
        return sprite(CreateElsewhere.asResource("block/unstable_matter_still" + (one == 0 ? "" : "_" + one)));
    }

    static TextureAtlasSprite plain() {
        return sprite(Identifier.withDefaultNamespace("block/white_concrete"));
    }

    private static TextureAtlasSprite sprite(Identifier id) {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).getSprite(id);
    }

    /** From one corner along two of its edges. It shows the part of the picture between those two corners, each from 0 to 1. */
    static void quad(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite sprite, Vec3 corner, Vec3 across, Vec3 down, float u, float v, float toU, float toV, int colour, int light) {
        Vec3 normal = down.cross(across).normalize();
        vertex(pose, buffer, corner, sprite.getU(u), sprite.getV(v), normal, colour, light);
        vertex(pose, buffer, corner.add(down), sprite.getU(u), sprite.getV(toV), normal, colour, light);
        vertex(pose, buffer, corner.add(down).add(across), sprite.getU(toU), sprite.getV(toV), normal, colour, light);
        vertex(pose, buffer, corner.add(across), sprite.getU(toU), sprite.getV(v), normal, colour, light);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vec3 at, float u, float v, Vec3 normal, int colour, int light) {
        buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light < 0 ? LightCoordsUtil.FULL_BRIGHT : light).setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }
}
