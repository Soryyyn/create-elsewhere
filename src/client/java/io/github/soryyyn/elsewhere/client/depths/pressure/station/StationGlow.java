package io.github.soryyyn.elsewhere.client.depths.pressure.station;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.GlobalPos;
import net.minecraft.util.Mth;

/** How bright the windows of the stations are that send or get a train right now. */
final class StationGlow {
    private static final float RISES = 1 / 8F, FALLS = 1 / 6F;
    private static final Map<GlobalPos, Glow> GLOWS = new ConcurrentHashMap<>();

    private StationGlow() {
    }

    /** @param busy the stations at work */
    static void tick(Set<GlobalPos> busy) {
        busy.forEach(station -> GLOWS.putIfAbsent(station, new Glow(0, 0)));
        GLOWS.replaceAll((station, glow) -> new Glow(glow.now, Mth.clamp(glow.now + (busy.contains(station) ? RISES : -FALLS), 0, 1)));
        GLOWS.values().removeIf(glow -> glow.before == 0 && glow.now == 0);
    }

    static float of(GlobalPos station, float partial) {
        Glow glow = GLOWS.get(station);
        return glow == null ? 0 : Mth.lerp(partial, glow.before, glow.now);
    }

    static void clear() {
        GLOWS.clear();
    }

    private record Glow(float before, float now) {
    }
}
