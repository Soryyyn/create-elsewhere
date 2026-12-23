package io.github.soryyyn.elsewhere.client.unstablematter;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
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
import net.minecraft.resources.Identifier;

/** What the Void Dome draws its light and its bubble with: the shader is in {@code shaders/core}. */
public final class UnstableMatterRenderTypes {
    private static final Identifier GLOW_SHADER = CreateElsewhere.asResource("core/unstable_matter_glow");

    private static final DepthStencilState BEHIND_OTHERS = new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false);
    /** Light that fades out from the middle, where u and v are 0, to where they are 1 apart from it. */
    public static final RenderType LIGHT = light("unstable_matter_glow");
    /** Light on the faces of blocks, where u and v go from 0 to 1: one shade for each pixel, brighter along the edges. */
    public static final RenderType BLOCKS_OF_LIGHT = light("blocks_of_light", "BLOCKS");

    private UnstableMatterRenderTypes() {
    }

    private static RenderType light(String name, String... defines) {
        RenderPipeline.Builder plain = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(CreateElsewhere.asResource("pipeline/" + name)).withColorTargetState(new ColorTargetState(BlendFunction.ADDITIVE));
        RenderPipeline.Builder sorted = RenderPipeline.builder()
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS).withBindGroupLayout(BindGroupLayouts.FOG).withShaderDefine("OIT_ADDITIVE");
        for (RenderPipeline.Builder builder : List.of(plain, sorted)) {
            builder.withVertexShader(GLOW_SHADER).withFragmentShader(GLOW_SHADER).withCull(false)
                .withVertexBinding(0, DefaultVertexFormat.ENTITY).withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withDepthStencilState(BEHIND_OTHERS);
            for (String define : defines)
                builder.withShaderDefine(define);
        }
        return RenderType.create("create_elsewhere_" + name, RenderSetup.builder(RenderPipelines.register(plain.build()))
            .setOitPipelines(RenderPipelines.register(OitPipelineSet.builder(CreateElsewhere.ID + "/" + name, sorted).build()))
            .sortOnUpload().createRenderSetup());
    }

    /** Registers the shaders: called once, before they load. */
    public static void init() {
    }
}
