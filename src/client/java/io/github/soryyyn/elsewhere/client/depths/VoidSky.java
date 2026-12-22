package io.github.soryyyn.elsewhere.client.depths;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.weather.EndWeather;
import io.github.soryyyn.elsewhere.depths.weather.EndWeather.Kind;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** The stars under the End. The Lightless hides them, and the Event Horizon shows them again, all round the black hole. */
public final class VoidSky {
    public static final RenderPipeline PIPELINE = RenderPipelines.register(RenderPipeline.builder()
        .withBindGroupLayout(BindGroupLayouts.GLOBALS).withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS).withBindGroupLayout(BindGroupLayouts.FOG)
        .withLocation(CreateElsewhere.asResource("pipeline/void_sky"))
        .withVertexShader(CreateElsewhere.asResource("core/void_sky"))
        .withFragmentShader(CreateElsewhere.asResource("core/void_sky"))
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR).withPrimitiveTopology(PrimitiveTopology.QUADS)
        .build());
    private static double cameraY;
    /** In a weather the two arms of the whirl in the Event Horizon take on its colours, this much. */
    private static final float WHIRL = 0.7f;
    private static final Map<Kind, Matrix4f> ARMS = Map.of(
        Kind.COMET_SHOWER, arms(0.30f, 0.45f, 0.85f, 0.25f, 0.15f, 0.62f),
        Kind.PRESSURE_WIND, arms(0.48f, 0.42f, 0.38f, 0.24f, 0.23f, 0.36f),
        Kind.BLACK_FROST, arms(0.20f, 0.55f, 0.62f, 0.10f, 0.25f, 0.42f));

    private VoidSky() {
    }

    /** Registers the shader: called once, before they load. */
    public static void init() {
    }

    public static void extract(double y) {
        cameraY = y;
    }

    public static GpuBufferSlice transforms() {
        ClientLevel level = Minecraft.getInstance().level;
        Matrix4f arms = level == null ? null : ARMS.get(EndWeather.kind(level));
        Matrix4f weather = arms == null ? new Matrix4f().zero() : new Matrix4f(arms).m33(WHIRL * EndWeather.strength(level, 0));
        return RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), new Vector4f(
            down(80, -60), down(-116, -128), down(-326, -354), VoidMist.closeness()), new Vector3f(), weather);
    }

    /** The colours of both arms, in the first two columns; the shader reads how much of them from the last. */
    private static Matrix4f arms(float r, float g, float b, float otherR, float otherG, float otherB) {
        return new Matrix4f(r, g, b, 0, otherR, otherG, otherB, 0, 0, 0, 0, 0, 0, 0, 0, 0);
    }

    private static float down(double from, double to) {
        return Mth.clamp((float) ((from - cameraY) / (from - to)), 0, 1);
    }
}
