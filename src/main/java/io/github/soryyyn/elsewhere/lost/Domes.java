package io.github.soryyyn.elsewhere.lost;

import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import java.util.Collection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The bubbles that Void Domes keep the void out of. One that was bitten is smaller for a while. */
public final class Domes {
    private static final Fields<Dome> FIELDS = new Fields<>();
    private static final double BITE = 2, HEALS = 0.012;

    /** @param wound how much smaller it is than its machine would make it */
    public record Dome(Vec3 before, Vec3 middle, double radiusBefore, double radius, @Nullable Place place, @Nullable Law law, double wound) {
        public boolean holds(double x, double y, double z) {
            return Math.abs(Math.round(y - middle.y)) <= reach(radius, (int) Math.round(x - middle.x), (int) Math.round(z - middle.z));
        }

        double gap(Vec3 at) {
            return at.distanceTo(middle) - radius;
        }
    }

    private Domes() {
    }

    static void tell(Level level, Object machine, Vec3 middle, double radius, String name) {
        Place place = Place.of(level, name);
        Law law = Law.of(name);
        Dome last = FIELDS.last(level, machine);
        double wound = last == null ? 0 : Math.max(0, last.wound - HEALS), left = Math.max(0, radius - wound);
        FIELDS.tell(level, machine, last == null ? new Dome(middle, middle, left, left, place, law, 0)
            : new Dome(last.middle, middle, last.radius, left, place, law, wound));
    }

    /** Takes a piece off the bubble closest to the spot. It grows back slowly. */
    public static void bite(Level level, Vec3 at) {
        FIELDS.change(level, dome -> dome.gap(at), dome -> new Dome(dome.before, dome.middle, dome.radiusBefore, dome.radius, dome.place,
            dome.law, Math.min(dome.wound + BITE, dome.wound + dome.radius)));
    }

    /** How far it is from the spot to the closest bubble, less than 0 in one. */
    public static double gap(Level level, Vec3 at) {
        return in(level).stream().mapToDouble(dome -> dome.gap(at)).min().orElse(Double.MAX_VALUE);
    }

    public static Collection<Dome> in(Level level) {
        return FIELDS.in(level);
    }

    /** Bubbles are made of whole blocks. How many there are above the middle of that column of one, or -1 if it has none there. */
    public static int reach(double radius, int u, int v) {
        double left = radius <= 0 ? -1 : (radius + 0.5) * (radius + 0.5) - u * u - v * v;
        return left < 0 ? -1 : (int) Math.sqrt(left);
    }

    public static boolean shelters(Entity entity) {
        Vec3 at = entity.getBoundingBox().getCenter();
        return in(entity.level()).stream().anyMatch(dome -> dome.law == null && dome.holds(at.x, at.y, at.z));
    }

    /** The first bubble with that law round the spot. Where two bubbles overlap, both their laws hold. */
    public static @Nullable Dome under(Law law, Level level, Vec3 at) {
        for (Dome dome : in(level))
            if (dome.law == law && dome.holds(at.x, at.y, at.z))
                return dome;
        return null;
    }

    public static final class Movement extends LostMachineMovement {
        public Movement() {
            super("Radius");
        }

        @Override
        void work(MovementContext context, BlockPos at, Direction facing, float radius) {
            String name = context.blockEntityData == null ? "" : context.blockEntityData.getStringOr("Place", "");
            tell(context.world, key(context), context.position, radius, name);
        }
    }
}
