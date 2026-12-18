package io.github.soryyyn.elsewhere.client.ruins;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

/** What the Ruins are drawn with: the shaders are in {@code shaders/core}, the stars they share in {@code include}. */
public final class RuinsRenderTypes {
    /** Voidglass. The colour of a corner says on which sides the window ends. */
    static final RenderType VOIDGLASS = type("voidglass", true);
    /** The braid of light on an Upwell. */
    static final RenderType UPWELL = type("upwell", false);
    /** The hole in the sky above an Upwell, and the cogwheels of light round it. */
    static final RenderType TEAR = type("upwell_tear", false);

    static final RenderPipeline SKY = RenderPipelines.register(RenderPipeline.builder()
        .withBindGroupLayout(BindGroupLayouts.GLOBALS).withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        .withLocation(CreateElsewhere.asResource("pipeline/ruins_sky"))
        .withVertexShader(CreateElsewhere.asResource("core/ruins_sky"))
        .withFragmentShader(CreateElsewhere.asResource("core/ruins_sky"))
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR).withPrimitiveTopology(PrimitiveTopology.QUADS)
        .build());

    private RuinsRenderTypes() {
    }

    private static RenderType type(String name, boolean cull) {
        RenderPipeline pipeline = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(CreateElsewhere.asResource("pipeline/" + name))
            .withVertexShader(CreateElsewhere.asResource("core/void_window"))
            .withFragmentShader(CreateElsewhere.asResource("core/" + name)).withCull(cull)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY).withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(DepthStencilState.DEFAULT).withColorTargetState(ColorTargetState.DEFAULT).build());
        return RenderType.create("create_elsewhere_" + name, RenderSetup.builder(pipeline).createRenderSetup());
    }

    /** Registers the shaders: called once, before they load. */
    static void init() {
    }
}
