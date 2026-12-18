package io.github.soryyyn.elsewhere.client.gullet;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import java.util.function.Function;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/** What a gullet draws with: its own shaders are in {@code shaders/core}. */
public final class GloamRenderTypes {
    private static final Identifier PACKAGE_SHADER = CreateElsewhere.asResource("core/gloam_package");
    private static final Identifier GLOW_SHADER = CreateElsewhere.asResource("core/gloam_glow");

    private static final RenderPipeline PACKAGE = RenderPipelines.register(
        RenderPipeline.builder(RenderPipelines.MATRICES_FOG_LIGHT_DIR_SNIPPET)
            .withLocation(CreateElsewhere.asResource("pipeline/gloam_package"))
            .withVertexShader(PACKAGE_SHADER).withFragmentShader(PACKAGE_SHADER)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER2)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY).withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(DepthStencilState.DEFAULT).withColorTargetState(ColorTargetState.DEFAULT).build());

    private static final DepthStencilState BEHIND_OTHERS = new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false);
    private static final RenderPipeline GLOW = RenderPipelines.register(
        RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(CreateElsewhere.asResource("pipeline/gloam_glow"))
            .withVertexShader(GLOW_SHADER).withFragmentShader(GLOW_SHADER).withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY).withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(BEHIND_OTHERS).withColorTargetState(new ColorTargetState(BlendFunction.ADDITIVE))
            .build());
    private static final OitPipelineSet OIT_GLOW = RenderPipelines.register(
        OitPipelineSet.builder(CreateElsewhere.ID + "/gloam_glow", RenderPipeline.builder()
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS).withBindGroupLayout(BindGroupLayouts.FOG)
            .withVertexShader(GLOW_SHADER).withFragmentShader(GLOW_SHADER).withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY).withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(BEHIND_OTHERS).withShaderDefine("OIT_ADDITIVE")).build());

    /** A package soaked with Gloam, by the atlas its texture is in. */
    static final Function<Identifier, RenderType> SOAKED_PACKAGE = Util.memoize(atlas -> RenderType.create(
        "create_elsewhere_gloam_package",
        RenderSetup.builder(PACKAGE).withTexture("Sampler0", atlas).useLightmap().createRenderSetup()));
    /** Light that fades out from the middle, where u and v are 0, to where they are 1 apart from it. */
    public static final RenderType LIGHT = RenderType.create("create_elsewhere_gloam_glow",
        RenderSetup.builder(GLOW).setOitPipelines(OIT_GLOW).sortOnUpload().createRenderSetup());
    /** White, for colours of its own. */
    public static final RenderType PLAIN =
        RenderTypes.entityCutout(CreateElsewhere.asResource("textures/block/gloam_gullet_ripple.png"));

    private GloamRenderTypes() {
    }

    /** Registers the shaders: called once, before they load. */
    static void init() {
    }
}
