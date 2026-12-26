package io.github.soryyyn.elsewhere.depths.dome;

import com.zurrtum.create.api.behaviour.movement.MovementBehaviour;
import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The bubbles that Void Domes keep the void out of, on each side by itself. A dome tells of its bubble again every tick: that of
 * one that is broken, unloaded or carried off is forgotten on its own.
 */
public final class Domes {
    private static final int FORGOTTEN_AFTER = 5;
    /** Two bubbles of whole blocks lie side by side when their middles are this much farther apart than both reach. */
    private static final double TOUCHES = 1.01;
    private static final Map<Level, Map<Object, Told>> LEVELS = Collections.synchronizedMap(new WeakHashMap<>());

    private record Told(Dome dome, long at) {
    }

    public record Dome(Vec3 before, Vec3 middle, double radiusBefore, double radius) {
        public boolean holds(double x, double y, double z) {
            long u = Math.round(x - middle.x), v = Math.round(y - middle.y), w = Math.round(z - middle.z);
            return radius > 0 && u * u + v * v + w * w <= (radius + 0.5) * (radius + 0.5);
        }

        /** Whether the two touch or lie in each other, and so are one bubble. */
        public boolean meets(Dome other) {
            double far = radius + other.radius + TOUCHES;
            return middle.distanceToSqr(other.middle) <= far * far;
        }

        /** Where it is between two ticks. It grows in whole ticks, which its blocks do not show. */
        public Dome between(float partialTicks) {
            Vec3 now = before.lerp(middle, partialTicks);
            return new Dome(now, now, radius, radius);
        }

        /** As it is between two ticks, seen from there. */
        public Dome from(Vec3 eye, float partialTicks) {
            Vec3 now = before.lerp(middle, partialTicks).subtract(eye);
            double wide = Mth.lerp(partialTicks, radiusBefore, radius);
            return new Dome(now, now, wide, wide);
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

    /** The bubble round that place and all that are one with it, or none. */
    public static List<Dome> around(Level level, Vec3 at) {
        List<Dome> left = new ArrayList<>(in(level)), joined = new ArrayList<>();
        left.removeIf(dome -> dome.holds(at.x, at.y, at.z) && joined.add(dome));
        for (int i = 0; i < joined.size(); i++) {
            Dome one = joined.get(i);
            left.removeIf(dome -> dome.meets(one) && joined.add(dome));
        }
        return joined;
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
