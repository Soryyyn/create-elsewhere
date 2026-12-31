package io.github.soryyyn.elsewhere.client.pressure.station;

import io.github.soryyyn.elsewhere.pressure.station.UnstableStationBlockEntity;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.GlobalPos;
import net.minecraft.util.Mth;

/** How bright the windows of the stations are that send or get a train right now. */
final class StationGlow {
    private static final float RISES = 1 / 8F, FALLS = 1 / 6F;
    private static final Map<GlobalPos, Glow> GLOWS = new ConcurrentHashMap<>();
    /** Those in Ponder scenes: many of them stand at the same place, and each is thrown away with its scene. */
    private static final Map<UnstableStationBlockEntity, Glow> PONDERED = new WeakHashMap<>();

    private StationGlow() {
    }

    /** @param busy the stations at work */
    static void tick(Set<GlobalPos> busy) {
        busy.forEach(station -> GLOWS.putIfAbsent(station, new Glow(0, 0)));
        GLOWS.replaceAll((station, glow) -> glow.next(busy.contains(station)));
        GLOWS.values().removeIf(glow -> glow.before == 0 && glow.now == 0);
    }

    /** A tick of one in a Ponder scene. */
    static void ponder(UnstableStationBlockEntity station, boolean busy) {
        PONDERED.compute(station, (any, glow) -> (glow == null ? new Glow(0, 0) : glow).next(busy));
    }

    static float of(UnstableStationBlockEntity station, float partial) {
        Glow glow = station.isVirtual() ? PONDERED.get(station) : GLOWS.get(GlobalPos.of(station.getLevel().dimension(), station.getBlockPos()));
        return glow == null ? 0 : Mth.lerp(partial, glow.before, glow.now);
    }

    static void clear() {
        GLOWS.clear();
    }

    private record Glow(float before, float now) {
        Glow next(boolean busy) {
            return new Glow(now, Mth.clamp(now + (busy ? RISES : -FALLS), 0, 1));
        }
    }
}
