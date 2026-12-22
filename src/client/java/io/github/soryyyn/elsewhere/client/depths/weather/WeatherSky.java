package io.github.soryyyn.elsewhere.client.depths.weather;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.DepthLight;
import io.github.soryyyn.elsewhere.depths.weather.EndWeather;
import io.github.soryyyn.elsewhere.depths.weather.EndWeather.Kind;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** The sky of the End while a weather is there. It lies over the End's own and over the stars of the void. */
public final class WeatherSky {
    public static final RenderPipeline PIPELINE = RenderPipelines.register(RenderPipeline.builder()
        .withBindGroupLayout(BindGroupLayouts.GLOBALS).withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS).withBindGroupLayout(BindGroupLayouts.FOG)
        .withLocation(CreateElsewhere.asResource("pipeline/weather_sky"))
        .withVertexShader(CreateElsewhere.asResource("core/void_sky"))
        .withFragmentShader(CreateElsewhere.asResource("core/weather_sky"))
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR).withPrimitiveTopology(PrimitiveTopology.QUADS)
        .build());
    private static final Vector4f KINDS = new Vector4f();
    private static Vector3f way = new Vector3f();
    private static Vec2 dark = Vec2.ZERO;

    private WeatherSky() {
    }

    /** Registers the shader: called once, before they load. */
    public static void init() {
    }

    public static void extract(Level level, Vec3 eye, float partialTicks) {
        float shows = DepthLight.inWeather(eye.y);
        KINDS.set(shows * EndWeather.strength(level, Kind.COMET_SHOWER, partialTicks), shows * EndWeather.strength(level, Kind.PRESSURE_WIND, partialTicks),
            shows * EndWeather.strength(level, Kind.BLACK_FROST, partialTicks), 0);
        Vec3 to = KINDS.y > 0 ? EndWeather.windward(level) : EndWeather.fall(level);
        way = to.toVector3f();
        dark = EndWeather.dark(level, eye, partialTicks);
    }

    public static boolean isThere() {
        return KINDS.x + KINDS.y + KINDS.z > 0;
    }

    public static GpuBufferSlice transforms() {
        return RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), KINDS, way, new Matrix4f().m00(dark.x).m01(dark.y));
    }
}
