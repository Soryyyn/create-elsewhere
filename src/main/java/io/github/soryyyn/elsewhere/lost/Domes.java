package io.github.soryyyn.elsewhere.lost;

import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import java.util.Collection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The bubbles that Void Domes keep the void out of. */
public final class Domes {
    private static final Fields<Dome> FIELDS = new Fields<>();

    public record Dome(Vec3 before, Vec3 middle, double radiusBefore, double radius, @Nullable Place place, @Nullable Law law) {
        public boolean holds(double x, double y, double z) {
            return Math.abs(Math.round(y - middle.y)) <= reach(radius, (int) Math.round(x - middle.x), (int) Math.round(z - middle.z));
        }
    }

    private Domes() {
    }

    static void tell(Level level, Object machine, Vec3 middle, double radius, String name) {
        Place place = Place.of(level, name);
        Law law = Law.of(name);
        Dome last = FIELDS.last(level, machine);
        FIELDS.tell(level, machine, last == null ? new Dome(middle, middle, radius, radius, place, law)
            : new Dome(last.middle, middle, last.radius, radius, place, law));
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
