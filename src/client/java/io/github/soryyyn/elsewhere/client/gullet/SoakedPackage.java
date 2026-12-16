package io.github.soryyyn.elsewhere.client.gullet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zurrtum.create.client.AllPartialModels;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.content.logistics.box.PackageItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * A package over a gullet, as it is or soaked with Gloam: from the bottom up its pixels flare up and turn as dark as the
 * pool, with a violet rim.
 *
 * @param soaked how much of it is dark, 0 to 1
 * @param middle where the pose is measured from, in blocks
 */
public record SoakedPackage(ItemStack stack, Pose pose, float soaked, Vec3 middle, int light) {
    /** Of a hovering package, next to one lying in the world. */
    static final float SIZE = 0.72f;

    /**
     * Where a package is.
     *
     * @param pos    its middle, in pixels from the middle of the pool's block or the floor
     * @param turn   in degrees
     * @param width  1 is hovering
     * @param height 1 is hovering
     */
    public record Pose(Vec3 pos, float turn, float width, float height) {
    }

    public void submit(PoseStack poseStack, SubmitNodeCollector collector) {
        float wide = PackageItem.getWidth(stack), tall = PackageItem.getHeight(stack);
        for (BakedQuad quad : quads()) {
            BakedQuad.MaterialInfo material = quad.materialInfo();
            RenderType type = soaked <= 0 ? material.itemRenderType()
                : GloamRenderTypes.SOAKED_PACKAGE.apply(material.sprite().atlasLocation());
            collector.submitCustomGeometry(poseStack, type, (at, buffer) -> draw(quad, wide, tall, at, buffer));
        }
    }

    private List<BakedQuad> quads() {
        PartialModel model = AllPartialModels.PACKAGES.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        List<BakedQuad> quads = new ArrayList<>();
        if (model == null)
            return quads;
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.get().collectParts(RandomSource.create(0), parts);
        for (BlockStateModelPart part : parts) {
            quads.addAll(part.getQuads(null));
            for (Direction side : Direction.values())
                quads.addAll(part.getQuads(side));
        }
        return quads;
    }

    private void draw(BakedQuad quad, float wide, float tall, PoseStack.Pose at, VertexConsumer buffer) {
        Vector3f flat = quad.direction().getUnitVec3().toVector3f();
        Vector3f normal = new Vector3f(flat).rotateY(pose.turn * Mth.DEG_TO_RAD);
        int pixels = OverlayTexture.pack(Math.round(wide * 16), Math.round(tall * 16));
        for (int n = 0; n < BakedQuad.VERTEX_COUNT; n++) {
            Vector3f corner = new Vector3f(quad.position(n));
            Vector3f pos = new Vector3f(corner).sub(0.5f, tall / 2, 0.5f)
                .mul(SIZE * pose.width, SIZE * pose.height, SIZE * pose.width).rotateY(pose.turn * Mth.DEG_TO_RAD)
                .add(pose.pos.scale(1 / 16.0).add(middle).toVector3f());
            // half a pixel inside: on the surface the shader could not tell which pixel a point belongs to
            Vector3f inside = new Vector3f(corner).sub(0.5f, 0, 0.5f).sub(new Vector3f(flat).div(32))
                .div(wide, tall, wide).add(0.5f, 0, 0.5f);
            int colour = soaked <= 0 ? -1 : ARGB.colorFromFloat(Math.min(1, soaked), Mth.clamp(inside.x, 0, 1),
                Mth.clamp(inside.y, 0, 1), Mth.clamp(inside.z, 0, 1));
            long uv = quad.packedUV(n);
            buffer.addVertex(at, pos).setColor(colour).setUv(UVPair.unpackU(uv), UVPair.unpackV(uv))
                .setOverlay(soaked <= 0 ? OverlayTexture.NO_OVERLAY : pixels).setLight(light)
                .setNormal(at, normal.x, normal.y, normal.z);
        }
    }
}
