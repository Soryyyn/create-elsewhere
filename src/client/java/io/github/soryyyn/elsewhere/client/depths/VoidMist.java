package io.github.soryyyn.elsewhere.client.depths;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.Depth;
import io.github.soryyyn.elsewhere.depths.DepthLight;
import io.github.soryyyn.elsewhere.lost.Domes;
import java.util.Comparator;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * The banks of mist over the depths. For each pixel the shader adds up the mist between the eye and what is there, so blocks sink into
 * it bit by bit. It is drawn over all that is solid, before all that is see-through, in three steps: a map of its hills, the mist with
 * fewer pixels than the screen has, and that stretched over the screen.
 */
public final class VoidMist {
    /** Mist is soft: more lines than this don't show, but cost a lot on large screens. */
    private static final float LINES = 720;
    /** One pixel a block, as wide as the shaders' HILLS. */
    private static final int HILLS = 512;

    private static final Identifier SHADER = CreateElsewhere.asResource("core/void_mist");
    private static final Identifier SCREEN = Identifier.withDefaultNamespace("core/screenquad");
    private static final RenderPipeline HILLS_PIPELINE = RenderPipelines.register(RenderPipeline.builder()
        .withBindGroupLayout(BindGroupLayouts.GLOBALS).withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        .withLocation(CreateElsewhere.asResource("pipeline/void_mist_hills")).withVertexShader(SCREEN)
        .withFragmentShader(CreateElsewhere.asResource("core/void_mist_hills"))
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withColorTargetState(new ColorTargetState(Optional.empty(), GpuFormat.RG16_FLOAT, ColorTargetState.WRITE_ALL)).build());
    private static final RenderPipeline PIPELINE = RenderPipelines.register(RenderPipeline.builder()
        .withBindGroupLayout(BindGroupLayouts.GLOBALS).withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS).withBindGroupLayout(BindGroupLayouts.FOG)
        .withBindGroupLayout(BindGroupLayouts.IN_SAMPLER).withBindGroupLayout(sampler("HillsSampler"))
        .withLocation(CreateElsewhere.asResource("pipeline/void_mist")).withVertexShader(SHADER).withFragmentShader(SHADER)
        .withShaderDefine("FEET_Y", (float) DepthLight.FEET).withShaderDefine("LIGHTLESS_Y", (float) Depth.LIGHTLESS.top)
        .withShaderDefine("HORIZON_Y", (float) Depth.EVENT_HORIZON.top)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, true))
        .withColorTargetState(new ColorTargetState(Optional.empty(), GpuFormat.RGBA16_FLOAT, ColorTargetState.WRITE_ALL)).build());
    private static final RenderPipeline OVER_PIPELINE = RenderPipelines.register(RenderPipeline.builder()
        .withBindGroupLayout(BindGroupLayouts.IN_SAMPLER).withBindGroupLayout(sampler("MistSampler"))
        .withBindGroupLayout(sampler("MistDepthSampler"))
        .withLocation(CreateElsewhere.asResource("pipeline/void_mist_over")).withVertexShader(SCREEN)
        .withFragmentShader(CreateElsewhere.asResource("core/void_mist_over"))
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, true))
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)).build());

    /** A copy of the screen's depth: a pass can't read the one it writes to. */
    private static RenderTarget depth;
    private static RenderTarget hills;
    /** How far a Pressure Wind has carried the mist, in blocks, now and a tick ago. */
    private static double blownX, blownZ, blownXBefore, blownZBefore;
    private static RenderTarget mist;

    private VoidMist() {
    }

    private static BindGroupLayout sampler(String name) {
        return BindGroupLayout.builder().withUniform(name, UniformType.COMBINED_IMAGE_SAMPLER).build();
    }

    /** Registers the shaders: called once, before they load. */
    /** A Pressure Wind carries the mist along: a block a tick in a gust. Called every tick. */
    public static void blow(Vec3 wind) {
        blownXBefore = blownX;
        blownZBefore = blownZ;
        blownX = (blownX + wind.x) % 65536;
        blownZ = (blownZ + wind.z) % 65536;
        if (Math.abs(blownX - blownXBefore) > 1000 || Math.abs(blownZ - blownZBefore) > 1000) {
            blownXBefore = blownX;
            blownZBefore = blownZ;
        }
    }

    public static void init() {
    }

    public static boolean isHere() {
        ClientLevel level = Minecraft.getInstance().level;
        boolean here = level != null && level.dimension() == Level.END;
        if (!here && depth != null) {
            depth.destroyBuffers();
            hills.destroyBuffers();
            mist.destroyBuffers();
            depth = hills = mist = null;
        }
        return here;
    }

    /** Only between two passes. */
    public static void draw(RenderTarget main, LevelRenderState state) {
        int covers = Math.max(1, Math.round(main.height / LINES));
        int width = Mth.positiveCeilDiv(main.width, covers), height = Mth.positiveCeilDiv(main.height, covers);
        if (depth == null) {
            depth = new TextureTarget("Void mist, what is there", main.width, main.height, null, GpuFormat.D32_FLOAT);
            hills = new TextureTarget("Void mist, hills", HILLS, HILLS, GpuFormat.RG16_FLOAT, null);
            mist = new TextureTarget("Void mist", width, height, GpuFormat.RGBA16_FLOAT, GpuFormat.D32_FLOAT);
        }
        if (depth.width != main.width || depth.height != main.height)
            depth.resize(main.width, main.height);
        if (mist.width != width || mist.height != height)
            mist.resize(width, height);
        depth.copyDepthFrom(main);

        Vec3 camera = state.cameraRenderState.pos;
        Vector4f settings = new Vector4f(RenderSystem.getDevice().getDeviceInfo().isZZeroToOne() ? 1 : 0, -1,
            (float) main.height / height, (float) main.width / width);
        Vector3f bubble = new Vector3f();
        Domes.in(Minecraft.getInstance().level).stream().filter(dome -> dome.law() == null && dome.radius() > 0.5)
            .min(Comparator.comparingDouble(dome -> dome.middle().distanceToSqr(camera))).ifPresent(dome -> {
                float partial = state.worldPartialTicks;
                bubble.set(dome.before().lerp(dome.middle(), partial).subtract(camera).toVector3f());
                settings.y = (float) Mth.lerp(partial, dome.radiusBefore(), dome.radius());
            });

        Matrix4f blown = new Matrix4f().m30((float) Mth.lerp(state.worldPartialTicks, blownXBefore, blownX))
            .m31((float) Mth.lerp(state.worldPartialTicks, blownZBefore, blownZ));
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        GpuSampler exact = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        try (RenderPass pass = encoder.createRenderPass(() -> "Void mist, hills", hills.getColorTextureView(), Optional.of(new Vector4f()))) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(HILLS_PIPELINE));
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(), new Vector4f(), new Vector3f(), blown));
            pass.draw(3, 1, 0, 0);
        }
        try (RenderPass pass = encoder.createRenderPass(() -> "Void mist", mist.getColorTextureView(), Optional.of(new Vector4f()),
            mist.getDepthTextureView(), OptionalDouble.of(0))) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE));
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", RenderSystem.getDynamicUniforms().writeTransform(
                new Matrix4f(state.cameraRenderState.viewRotationMatrix), settings, bubble, blown));
            pass.setUniform("InSampler", depth.getDepthTextureView(), exact);
            pass.setUniform("HillsSampler", hills.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.draw(3, 1, 0, 0);
        }
        try (RenderPass pass = encoder.createRenderPass(() -> "Void mist, over the screen", main.getColorTextureView(), Optional.empty(),
            main.getDepthTextureView(), OptionalDouble.empty())) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(OVER_PIPELINE));
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("InSampler", depth.getDepthTextureView(), exact);
            pass.setUniform("MistSampler", mist.getColorTextureView(), exact);
            pass.setUniform("MistDepthSampler", mist.getDepthTextureView(), exact);
            pass.draw(3, 1, 0, 0);
        }
    }
}
