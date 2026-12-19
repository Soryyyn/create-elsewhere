package io.github.soryyyn.elsewhere.client.end;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

/** What an Upwell's current is drawn with: the shaders are in {@code shaders/core}, their stars in {@code include}. */
public final class UpwellRenderTypes {
    /** The braid of light on an Upwell. */
    static final RenderType UPWELL = type("upwell");
    /** The hole in the sky above an Upwell, and the cogwheels of light round it. */
    static final RenderType TEAR = type("upwell_tear");

    private UpwellRenderTypes() {
    }

    private static RenderType type(String name) {
        RenderPipeline pipeline = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(CreateElsewhere.asResource("pipeline/" + name))
            .withVertexShader(CreateElsewhere.asResource("core/upwell"))
            .withFragmentShader(CreateElsewhere.asResource("core/" + name)).withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY).withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(DepthStencilState.DEFAULT).withColorTargetState(ColorTargetState.DEFAULT).build());
        return RenderType.create("create_elsewhere_" + name, RenderSetup.builder(pipeline).createRenderSetup());
    }

    /** Registers the shaders: called once, before they load. */
    public static void init() {
    }
}
