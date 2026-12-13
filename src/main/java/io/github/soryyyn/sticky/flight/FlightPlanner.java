package io.github.soryyyn.sticky.flight;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Plans the curves Wax Drones fly ({@link FlightPath}). A drone flies its own shape: it pops out of the port,
 * loops once around it while climbing and flies off, and comes in on a swoop. If a block is in the way of that, it
 * tries the shape higher up, curving the other way, without the loop or the swoop, and out of an open side of a port
 * with its top covered. If every one of those hits a block, it flies the one through the fewest: Wax Drones run
 * on wax, and melt through what is in their way (the client draws that).
 */
public final class FlightPlanner {
    /** How high and how far (flat) from the port the drone is when it goes out of sight. */
    public static final double HEIGHT = 10, MAX_REACH = 14;
    /** How high above a port's top the drone hovers before going in. */
    private static final double HOVER = 0.9;
    /** How many points a shape is drawn with. */
    private static final int SHAPE_POINTS = 24;
    /** How much higher than its own a shape is tried, if a block is in the way. */
    private static final double[] RAISE = {0, 3, 6, 10};

    private FlightPlanner() {
    }

    // ---- what a leg is flown as ----

    /** From {@code from} to {@code to} in sight all the way, for places closer than twice {@link #MAX_REACH}. */
    public static FlightPath meeting(Level level, Vec3 from, Vec3 to, int side, double vary, int flags, int follow) {
        boolean fromPort = (flags & FlightPath.FROM_PORT) != 0, intoPort = (flags & FlightPath.INTO_PORT) != 0;
        Vec3 heading = flat(to.subtract(from));
        Vec3 out = door(level, from, heading), in = door(level, to, heading.reverse());
        Pick pick = new Pick(level);
        for (double raise : RAISE)
            for (int way : new int[]{side, -side})
                for (boolean loop : fromPort ? new boolean[]{true, false} : new boolean[]{false})
                    for (boolean swoop : new boolean[]{true, false}) {
                        FlightPath path = FlightPath.through(arc(out, in, way, vary, raise, fromPort, loop, intoPort,
                            swoop), flags, follow);
                        if (pick.clear(path))
                            return path;
                    }
        return pick.best;
    }

    /** Off into the sky from {@code from}, where the drone goes out of sight. */
    public static FlightPath takeoff(Level level, Vec3 from, Vec3 heading, int side, double vary, int flags) {
        boolean fromPort = (flags & FlightPath.FROM_PORT) != 0;
        flags |= FlightPath.FADE_OUT;
        Vec3 out = door(level, from, heading);
        Pick pick = new Pick(level);
        for (double raise : RAISE)
            for (int way : new int[]{side, -side})
                for (boolean loop : fromPort ? new boolean[]{true, false} : new boolean[]{false}) {
                    FlightPath path = FlightPath.through(takeoffShape(out, heading, MAX_REACH * vary,
                        HEIGHT * vary + raise, way, vary, fromPort, loop, false), flags, -1);
                    if (pick.clear(path))
                        return path;
                }
        return pick.best;
    }

    /** In from the sky to {@code to} (or to the player {@code follow}). */
    public static FlightPath landing(Level level, Vec3 to, Vec3 heading, int side, double vary, int flags,
        int follow) {
        boolean intoPort = (flags & FlightPath.INTO_PORT) != 0;
        flags |= FlightPath.FADE_IN;
        Vec3 in = door(level, to, heading.reverse());
        Pick pick = new Pick(level);
        for (double raise : RAISE)
            for (int way : new int[]{side, -side})
                for (boolean swoop : new boolean[]{true, false}) {
                    FlightPath path = FlightPath.through(landingShape(in, heading, MAX_REACH * vary,
                        HEIGHT * vary + raise, way, vary, intoPort, swoop, false), flags, follow);
                    if (pick.clear(path))
                        return path;
                }
        return pick.best;
    }

    /** The drone's own shape from {@code from} to {@code to}, whatever is in the way. */
    private static FlightPath meetingShape(Vec3 from, Vec3 to, int side, int flags, int follow) {
        boolean fromPort = (flags & FlightPath.FROM_PORT) != 0;
        return FlightPath.through(arc(from, to, side, 1, 0, fromPort, fromPort, (flags & FlightPath.INTO_PORT) != 0,
            true), flags, follow);
    }

    /** The drone's own shape into the sky, whatever is in the way. */
    private static FlightPath takeoffShape(Vec3 from, Vec3 heading, int side, int flags) {
        boolean fromPort = (flags & FlightPath.FROM_PORT) != 0;
        return FlightPath.through(takeoffShape(from, heading, MAX_REACH, HEIGHT, side, 1, fromPort, fromPort, false),
            flags | FlightPath.FADE_OUT, -1);
    }

    /** The drone's own shape in from the sky, whatever is in the way. */
    private static FlightPath landingShape(Vec3 to, Vec3 heading, int side, int flags, int follow) {
        return FlightPath.through(landingShape(to, heading, MAX_REACH, HEIGHT, side, 1,
            (flags & FlightPath.INTO_PORT) != 0, true, false), flags | FlightPath.FADE_IN, follow);
    }

    /**
     * How long a drone from a port at {@code from} to a port at {@code to} in the same world takes to be seen taking
     * off and landing, in the open: no flight between them is shorter.
     */
    public static int seenTicks(Vec3 from, Vec3 to) {
        Vec3 heading = flat(to.subtract(from));
        int flags = FlightPath.FROM_PORT | FlightPath.INTO_PORT;
        if (to.subtract(from).horizontalDistance() <= 2 * MAX_REACH)
            return meetingShape(from, to, 1, flags, -1).naturalTicks();
        return takeoffShape(from, heading, 1, FlightPath.FROM_PORT).naturalTicks()
            + landingShape(to, heading, 1, FlightPath.INTO_PORT, -1).naturalTicks();
    }

    // ---- shapes ----

    /**
     * Up from {@code from} and down to {@code to} in one arc, {@code raise} higher than the drone's own: a takeoff and a
     * landing that meet halfway. Out of a port (with a loop around it, if {@code loop}), into one from just above it.
     * {@code vary} (about 0.85 to 1.15) is the drone's own: how high it flies, the higher the narrower its swoop.
     */
    private static List<Vec3> arc(Vec3 from, Vec3 to, int side, double vary, double raise, boolean fromPort,
        boolean loop, boolean intoPort, boolean swoop) {
        Vec3 heading = flat(to.subtract(from));
        double distance = to.subtract(from).horizontalDistance();
        double height = Mth.clamp(distance * 0.35, 3, HEIGHT) * vary + raise;
        List<Vec3> points = new ArrayList<>(takeoffShape(from, heading, distance / 2, height, side, vary, fromPort,
            loop, true));
        double meetY = points.getLast().y;
        double hover = intoPort ? HOVER : 0;
        List<Vec3> landing = landingShape(to, heading, distance / 2, meetY - to.y - hover, side, vary, intoPort,
            swoop, true);
        points.addAll(landing.subList(1, landing.size()));
        return points;
    }

    /**
     * Rises out of the port at {@code from}, loops once around it while climbing (if {@code loops}) and flies off
     * along {@code heading}, ending {@code reach} away and {@code height} higher: still climbing, off into the sky, or
     * flat and flying on, at the top of an arc ({@code crest}).
     */
    private static List<Vec3> takeoffShape(Vec3 from, Vec3 heading, double reach, double height, int side,
        double vary, boolean fromPort, boolean loops, boolean crest) {
        List<Vec3> points = new ArrayList<>(SHAPE_POINTS + 1);
        double lift = fromPort ? 0.8 : 0.4;
        double loop = loops ? Math.min(1.3, 0.4 + reach * 0.12) * vary : 0;
        double facing = Mth.atan2(heading.z, heading.x) + Math.PI;
        for (int i = 0; i <= SHAPE_POINTS; i++) {
            double u = i / (double) SHAPE_POINTS;
            double climb = clamp((u - 0.15) / 0.85);
            double rise = lift * Math.sin(Math.PI / 2 * clamp(u / 0.15))
                + height * (crest ? smooth(climb) : Math.pow(climb, 1.3));
            double turn = smooth(clamp((u - 0.05) / 0.5));
            double radius = loop * Math.sin(Math.PI * turn);
            double angle = facing + 2 * Math.PI * turn * side;
            double on = clamp((u - 0.3) / 0.7);
            double away = reach * (crest ? Math.pow(on, 1.8) : Math.pow(smooth(on), 1.4));
            points.add(from.add(heading.scale(away)).add(Math.cos(angle) * radius, rise, Math.sin(angle) * radius));
        }
        return points;
    }

    /**
     * Comes in from {@code reach} away along {@code heading} and {@code height} higher, on a swoop to one side (if
     * {@code swoops}), slows down and settles at {@code to} (from just above it, into a port). It starts dropping in
     * from the sky, or flat and flying on from the top of an arc ({@code crest}).
     */
    private static List<Vec3> landingShape(Vec3 to, Vec3 heading, double reach, double height, int side,
        double vary, boolean intoPort, boolean swoops, boolean crest) {
        List<Vec3> points = new ArrayList<>(SHAPE_POINTS + 1);
        Vec3 sideways = new Vec3(-heading.z, 0, heading.x).scale(side);
        for (int i = 0; i <= SHAPE_POINTS; i++) {
            double left = 1 - i / (double) SHAPE_POINTS;
            double on = clamp((left - 0.25) / 0.75), drop = clamp((left - 0.2) / 0.8);
            double far = reach * (crest ? Math.pow(on, 1.8) : Math.pow(smooth(on), 1.4));
            double rise = height * (crest ? smooth(drop) : Math.pow(drop, 1.3));
            if (intoPort)
                rise += HOVER * smooth(clamp(left / 0.3));
            double bend = clamp((left - 0.1) / 0.9);
            double swoop = swoops ? Math.min(3.5, reach * 0.35) * (2 - vary)
                * Math.sin(Math.PI * (crest ? smooth(bend) : bend)) : 0;
            points.add(to.add(heading.scale(-far)).add(sideways.scale(swoop)).add(0, rise, 0));
        }
        return points;
    }

    // ---- what is in the way ----

    /** How many points along {@code path} a whole drone doesn't fit at, counting up to {@code enough} at most. */
    private static int blocked(Level level, FlightPath path, int enough) {
        int blocked = 0;
        for (Vec3 sample : path.samples())
            if (!FlightSpace.clear(level, sample) && ++blocked >= enough)
                break;
        return blocked;
    }

    /** The first of the shapes tried that is clear, or else the one through the fewest blocks. */
    private static final class Pick {
        private final Level level;
        private FlightPath best = FlightPath.NONE;
        private int blocked = Integer.MAX_VALUE;

        Pick(Level level) {
            this.level = level;
        }

        /** Whether {@code path} is clear; keeps it if it is the best so far. */
        boolean clear(FlightPath path) {
            int count = blocked(level, path, blocked);
            if (count < blocked) {
                blocked = count;
                best = path;
            }
            return count == 0;
        }
    }

    /**
     * Where a drone gets out of (or into) the block {@code at} is on top of: {@code at} itself if it's open, else the
     * middle of an open side of that block, the one facing {@code toward} first; {@code at} again if every side is
     * closed (the drone melts through).
     */
    private static Vec3 door(Level level, Vec3 at, Vec3 toward) {
        if (FlightSpace.clear(level, at))
            return at;
        BlockPos block = BlockPos.containing(at.x, at.y - 0.5, at.z);
        List<Direction> sides = new ArrayList<>(List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH,
            Direction.WEST));
        sides.sort(Comparator.comparingDouble(side -> -(side.getStepX() * toward.x + side.getStepZ() * toward.z)));
        for (Direction side : sides) {
            BlockPos next = block.relative(side);
            Vec3 door = FlightSpace.middle(next).subtract(side.getStepX() * 0.25, 0, side.getStepZ() * 0.25);
            if (FlightSpace.open(level, next) && FlightSpace.clear(level, door))
                return door;
        }
        return at;
    }

    // ---- small helpers ----

    /** {@code v} flat and of length 1, or a default way if it has no flat length. */
    public static Vec3 flat(Vec3 v) {
        Vec3 flat = v.multiply(1, 0, 1);
        return flat.lengthSqr() > 1.0E-6 ? flat.normalize() : new Vec3(1, 0, 0);
    }

    private static double clamp(double x) {
        return Mth.clamp(x, 0, 1);
    }

    private static double smooth(double x) {
        return x * x * (3 - 2 * x);
    }
}
