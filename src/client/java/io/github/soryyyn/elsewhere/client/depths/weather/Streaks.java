package io.github.soryyyn.elsewhere.client.depths.weather;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import java.util.List;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.util.ARGB;
import org.joml.Vector3f;

/** Long thin lights that always face the eye. Everything is seen from the camera. */
final class Streaks {
    /** Like the game's lightning, but one light never hides another that is behind it. */
    static final RenderType LIGHT = light();

    private Streaks() {
    }

    /** Registers the shaders: called once, before they load. */
    static void init() {
    }

    private static RenderType light() {
        RenderPipeline.Builder plain = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(CreateElsewhere.asResource("pipeline/streaks")).withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING));
        RenderPipeline.Builder sorted = RenderPipeline.builder()
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS).withBindGroupLayout(BindGroupLayouts.FOG).withShaderDefine("OIT_ADDITIVE");
        for (RenderPipeline.Builder builder : List.of(plain, sorted))
            builder.withVertexShader("core/rendertype_lightning").withFragmentShader("core/rendertype_lightning").withCull(false)
                .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR).withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false));
        return RenderType.create("create_elsewhere_streaks", RenderSetup.builder(RenderPipelines.register(plain.build()))
            .setOitPipelines(RenderPipelines.register(OitPipelineSet.builder(CreateElsewhere.ID + "/streaks", sorted).build())).createRenderSetup());
    }

    /** From its head back along its way, where it ends in nothing. */
    static void tail(PoseStack.Pose pose, VertexConsumer buffer, Vector3f head, Vector3f way, float length, float width, int colour, float alpha) {
        Vector3f across = new Vector3f(way).cross(head);
        if (across.lengthSquared() < 1.0E-6F)
            return;
        across.normalize(width / 2);
        Vector3f end = new Vector3f(way).normalize(-length).add(head);
        int bright = ARGB.color(alpha, colour), gone = ARGB.color(0, colour);
        vertex(pose, buffer, head.x - across.x, head.y - across.y, head.z - across.z, bright);
        vertex(pose, buffer, head.x + across.x, head.y + across.y, head.z + across.z, bright);
        vertex(pose, buffer, end.x, end.y, end.z, gone);
        vertex(pose, buffer, end.x, end.y, end.z, gone);
    }

    /** A soft round light: four corners that fade out from the middle. */
    static void glow(PoseStack.Pose pose, VertexConsumer buffer, Vector3f middle, float radius, int colour, float alpha) {
        Vector3f side = new Vector3f(middle).cross(0, 1, 0);
        if (side.lengthSquared() < 1.0E-6F)
            side.set(1, 0, 0);
        side.normalize(radius);
        Vector3f up = new Vector3f(side).cross(middle).normalize(radius);
        int bright = ARGB.color(alpha, colour), gone = ARGB.color(0, colour);
        int corners = 12;
        for (int i = 0; i < corners; i++) {
            float a = (float) (Math.TAU * i / corners), b = (float) (Math.TAU * (i + 1) / corners);
            vertex(pose, buffer, middle.x, middle.y, middle.z, bright);
            vertex(pose, buffer, middle.x, middle.y, middle.z, bright);
            rim(pose, buffer, middle, side, up, a, gone);
            rim(pose, buffer, middle, side, up, b, gone);
        }
    }

    private static void rim(PoseStack.Pose pose, VertexConsumer buffer, Vector3f middle, Vector3f side, Vector3f up, float turned, int colour) {
        float c = (float) Math.cos(turned), s = (float) Math.sin(turned);
        vertex(pose, buffer, middle.x + side.x * c + up.x * s, middle.y + side.y * c + up.y * s, middle.z + side.z * c + up.z * s, colour);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, int colour) {
        buffer.addVertex(pose, x, y, z).setColor(colour);
    }
}
