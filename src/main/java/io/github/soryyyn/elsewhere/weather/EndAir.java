package io.github.soryyyn.elsewhere.weather;

import io.github.soryyyn.elsewhere.weather.EndWeather.Kind;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** How the End's light and fog change with its weather. */
public final class EndAir {
    /** How far one sees without any fog, so that lamps and shapes stand out before it swallows them. */
    private static final float CLEAR = 8;
    /** How far one sees in the dust of a gust, its colour, and the light that is left. */
    private static final float IN_DUST = 55;
    private static final int DUST = 0x1B1923, DARK = 0x24232D;

    /** What the air of the End is like in a weather: its light, its fog and how far one sees. */
    private record Air(int light, int fog, float sight) {
    }

    private static final Map<Kind, Air> AIRS = Map.of(Kind.COMET_SHOWER, new Air(0x4B5A74, 0x161C33, 700), Kind.PRESSURE_WIND, new Air(0x3D3C49, 0x2A2A38, 150),
        Kind.BLACK_FROST, new Air(0x1F383C, 0x0E2427, 26));

    private EndAir() {
    }

    public static void addTo(EnvironmentAttributeSystem.Builder builder, Level level) {
        weather(builder, level, EnvironmentAttributes.AMBIENT_LIGHT_COLOR, Air::light);
        dust(builder, level, EnvironmentAttributes.AMBIENT_LIGHT_COLOR, DARK);
        weather(builder, level, EnvironmentAttributes.FOG_COLOR, Air::fog);
        dust(builder, level, EnvironmentAttributes.FOG_COLOR, DUST);
        builder.addPositionalLayer(EnvironmentAttributes.FOG_END_DISTANCE, (base, pos, biomes) -> {
            Air air = AIRS.get(EndWeather.kind(level));
            if (air == null || air.sight >= base)
                return base;
            float dusty = air.sight * (float) Math.pow(IN_DUST / air.sight, EndWeather.dust(level, pos, 0));
            return base * (float) Math.pow(dusty / base, EndWeather.strength(level, 0));
        });
        builder.addPositionalLayer(EnvironmentAttributes.FOG_START_DISTANCE, (base, pos, biomes) ->
            AIRS.containsKey(EndWeather.kind(level)) ? Mth.lerp(EndWeather.strength(level, 0), base, Math.min(base, CLEAR)) : base);
    }

    private static void weather(EnvironmentAttributeSystem.Builder builder, Level level, EnvironmentAttribute<Vector3fc> attribute, ToIntFunction<Air> colour) {
        builder.addPositionalLayer(attribute, (base, pos, biomes) -> {
            Air air = AIRS.get(EndWeather.kind(level));
            return air == null ? base : new Vector3f(base).lerp(rgb(colour.applyAsInt(air)), EndWeather.strength(level, 0));
        });
    }

    private static void dust(EnvironmentAttributeSystem.Builder builder, Level level, EnvironmentAttribute<Vector3fc> attribute, int colour) {
        builder.addPositionalLayer(attribute, (base, pos, biomes) -> {
            float dust = EndWeather.dust(level, pos, 0);
            return dust == 0 ? base : new Vector3f(base).lerp(rgb(colour), dust);
        });
    }

    private static Vector3fc rgb(int colour) {
        return new Vector3f((colour >> 16 & 255) / 255F, (colour >> 8 & 255) / 255F, (colour & 255) / 255F);
    }
}
