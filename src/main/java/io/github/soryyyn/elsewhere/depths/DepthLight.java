package io.github.soryyyn.elsewhere.depths;

import io.github.soryyyn.elsewhere.depths.weather.EndWeather;
import io.github.soryyyn.elsewhere.depths.weather.EndWeather.Kind;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** How the End's light and fog change on the way down. A biome would change them within a few blocks. */
public final class DepthLight {
    /** The height of the first bank of mist, round the feet of the islands. One more lies over the Lightless and one over the Event Horizon. */
    public static final int FEET = 23;
    /** How far one sees without any fog, so that lamps and shapes stand out before it swallows them. */
    private static final float CLEAR = 16;

    /** How far one sees in the dust of a gust, its colour, and the light that is left. */
    private static final float IN_DUST = 55;
    private static final int DUST = 0x1B1923, DARK = 0x24232D;

    private static final float[] DOWN = {44, 4, -110, -150, -318, -380};
    private static final int[] LIGHT = {-1, 0x36505F, 0x20333F, 0x170E28, 0x120B20, 0x3A1730};
    private static final int[] FOG = {-1, 0x0F2339, 0x0A1729, 0x10071F, 0x0A0515, 0x180614};
    private static final float[] SIGHT = {1024, 170, 130, 110, 110, 200};
    /** In the Lightless one sees less far and farther again, as slowly as something asleep breathes. */
    private static final float BREATH = 0.25f, BREATH_MILLIS = 11000;

    /** Below where a weather reaches, the air keeps this much of its colour: down in the void one still sees what weather it is above. */
    private static final float DEEP = 0.4f;

    /** What the air of the End is like in a weather: its light, its fog and how far one sees. */
    private record Air(int light, int fog, float sight) {
    }

    private static final Map<Kind, Air> AIRS = Map.of(Kind.COMET_SHOWER, new Air(0x4B5A74, 0x161C33, 700), Kind.PRESSURE_WIND, new Air(0x3D3C49, 0x2A2A38, 150),
        Kind.BLACK_FROST, new Air(0x1F383C, 0x0E2427, 26));

    private DepthLight() {
    }

    public static void addTo(EnvironmentAttributeSystem.Builder builder, Level level) {
        colours(builder, level, EnvironmentAttributes.AMBIENT_LIGHT_COLOR, LIGHT);
        colours(builder, level, EnvironmentAttributes.FOG_COLOR, FOG);
        builder.addPositionalLayer(EnvironmentAttributes.FOG_END_DISTANCE, (base, pos, biomes) -> {
            double y = pos.y;
            if (y >= DOWN[0])
                return base;
            float step = step(y);
            int i = (int) step;
            float sight = i + 1 >= SIGHT.length ? SIGHT[SIGHT.length - 1] : Mth.lerp(step - i, SIGHT[i], SIGHT[i + 1]);
            return sight * breath(y);
        });
        builder.addPositionalLayer(EnvironmentAttributes.FOG_START_DISTANCE, (base, pos, biomes) -> {
            return Mth.lerp(Mth.clamp((float) (DOWN[0] - pos.y) / DOWN[0], 0, 1), base, CLEAR);
        });
        weather(builder, level, EnvironmentAttributes.AMBIENT_LIGHT_COLOR, Air::light);
        dust(builder, level, EnvironmentAttributes.AMBIENT_LIGHT_COLOR, DARK);
        weather(builder, level, EnvironmentAttributes.FOG_COLOR, Air::fog);
        dust(builder, level, EnvironmentAttributes.FOG_COLOR, DUST);
        builder.addPositionalLayer(EnvironmentAttributes.FOG_END_DISTANCE, (base, pos, biomes) -> {
            Air air = AIRS.get(EndWeather.kind(level));
            if (air == null || air.sight >= base)
                return base;
            float dusty = air.sight * (float) Math.pow(IN_DUST / air.sight, inDust(level, pos));
            return base * (float) Math.pow(dusty / base, strength(level, pos.y));
        });
        builder.addPositionalLayer(EnvironmentAttributes.FOG_START_DISTANCE, (base, pos, biomes) -> {
            return AIRS.containsKey(EndWeather.kind(level)) ? Mth.lerp(strength(level, pos.y), base, Math.min(base, CLEAR / 2)) : base;
        });
        builder.addPositionalLayer(EnvironmentAttributes.MUSIC_VOLUME, (base, pos, biomes) -> base * Mth.clamp((float) pos.y / DOWN[0], 0, 1));
    }

    private static void weather(EnvironmentAttributeSystem.Builder builder, Level level, EnvironmentAttribute<Vector3fc> attribute, ToIntFunction<Air> colour) {
        builder.addPositionalLayer(attribute, (base, pos, biomes) -> {
            Air air = AIRS.get(EndWeather.kind(level));
            return air == null ? base : new Vector3f(base).lerp(rgb(colour.applyAsInt(air), base), Mth.lerp(inWeather(pos.y), DEEP, 1) * EndWeather.strength(level, 0));
        });
    }

    private static void dust(EnvironmentAttributeSystem.Builder builder, Level level, EnvironmentAttribute<Vector3fc> attribute, int colour) {
        builder.addPositionalLayer(attribute, (base, pos, biomes) -> {
            float dust = inDust(level, pos);
            return dust == 0 ? base : new Vector3f(base).lerp(rgb(colour, base), dust);
        });
    }

    /** There is no dust under the islands. */
    private static float inDust(Level level, Vec3 pos) {
        return pos.y < DOWN[0] ? 0 : EndWeather.dust(level, pos, 0);
    }

    private static float strength(Level level, double y) {
        return inWeather(y) * EndWeather.strength(level, 0);
    }

    /** The weather reaches down to where the Lightless begins, less and less: from 1 to 0. */
    public static float inWeather(double y) {
        return Mth.clamp((float) (y - Depth.LIGHTLESS.top) / -Depth.LIGHTLESS.top, 0, 1);
    }

    private static float breath(double y) {
        if (Depth.at(y) != Depth.LIGHTLESS)
            return 1;
        float out = 0.5f + 0.5f * Mth.sin(Util.getMillis() % (long) BREATH_MILLIS / BREATH_MILLIS * Mth.TWO_PI);
        return 1 - BREATH * out;
    }

    private static void colours(EnvironmentAttributeSystem.Builder builder, Level level, EnvironmentAttribute<Vector3fc> attribute, int[] colours) {
        builder.addPositionalLayer(attribute, (base, pos, biomes) -> {
            double y = pos.y;
            if (y >= DOWN[0])
                return base;
            float step = step(y);
            int i = (int) step;
            if (i + 1 >= colours.length)
                return rgb(colours[colours.length - 1], base);
            return new Vector3f(rgb(colours[i], base)).lerp(rgb(colours[i + 1], base), step - i);
        });
    }

    /** Which of {@link #DOWN} it is past, and how far it is to the next. */
    private static float step(double y) {
        for (int i = 1; i < DOWN.length; i++)
            if (y > DOWN[i])
                return i - 1 + (float) ((DOWN[i - 1] - y) / (DOWN[i - 1] - DOWN[i]));
        return DOWN.length - 1;
    }

    private static Vector3fc rgb(int colour, Vector3fc base) {
        return colour < 0 ? base : new Vector3f((colour >> 16 & 255) / 255F, (colour >> 8 & 255) / 255F, (colour & 255) / 255F);
    }
}
