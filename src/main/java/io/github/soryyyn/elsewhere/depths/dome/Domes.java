package io.github.soryyyn.elsewhere.depths.dome;

import com.zurrtum.create.api.behaviour.movement.MovementBehaviour;
import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The bubbles that Void Domes keep the void out of, on each side by itself. A dome tells of its bubble again every tick: that of
 * one that is broken, unloaded or carried off is forgotten on its own.
 */
public final class Domes {
    private static final int FORGOTTEN_AFTER = 5;
    private static final Map<Level, Map<Object, Told>> LEVELS = Collections.synchronizedMap(new WeakHashMap<>());

    private record Told(Dome dome, long at) {
    }

    public record Dome(Vec3 before, Vec3 middle, double radiusBefore, double radius) {
        public boolean holds(double x, double y, double z) {
            return Math.abs(Math.round(y - middle.y)) <= reach(radius, (int) Math.round(x - middle.x), (int) Math.round(z - middle.z));
        }
    }

    private Domes() {
    }

    static void tell(Level level, Object machine, Vec3 middle, double radius) {
        LEVELS.computeIfAbsent(level, key -> new ConcurrentHashMap<>()).compute(machine, (key, last) -> new Told(last == null
            ? new Dome(middle, middle, radius, radius) : new Dome(last.dome.middle, middle, last.dome.radius, radius), level.getGameTime()));
    }

    public static Collection<Dome> in(Level level) {
        Map<Object, Told> told = LEVELS.get(level);
        if (told == null || told.isEmpty())
            return List.of();
        long now = level.getGameTime();
        told.values().removeIf(dome -> Math.abs(now - dome.at) > FORGOTTEN_AFTER);
        return told.values().stream().map(Told::dome).toList();
    }

    /** Bubbles are made of whole blocks. How many there are above the middle of that column of one, or -1 if it has none there. */
    public static int reach(double radius, int u, int v) {
        double left = radius <= 0 ? -1 : (radius + 0.5) * (radius + 0.5) - u * u - v * v;
        return left < 0 ? -1 : (int) Math.sqrt(left);
    }

    public static boolean shelters(Entity entity) {
        Vec3 at = entity.getBoundingBox().getCenter();
        return in(entity.level()).stream().anyMatch(dome -> dome.holds(at.x, at.y, at.z));
    }

    /** On a contraption no shaft drives a dome, so its bubble stays as wide as it was when it set off. */
    public static final class Movement extends MovementBehaviour {
        private static final String RADIUS = "Radius";

        @Override
        public void startMoving(MovementContext context) {
            if (context.blockEntityData != null)
                context.data.putFloat(RADIUS, context.blockEntityData.getFloatOr(RADIUS, 0));
        }

        @Override
        public void tick(MovementContext context) {
            float radius = context.data.getFloatOr(RADIUS, 0);
            if (context.position != null && radius > 0)
                tell(context.world, List.of(context.contraption.entity.getId(), context.localPos), context.position, radius);
        }
    }
}
