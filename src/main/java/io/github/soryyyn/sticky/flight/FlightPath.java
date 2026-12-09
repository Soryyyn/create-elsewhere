package io.github.soryyyn.sticky.flight;

import java.util.Objects;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The curve a Mechanical Bee flies in one takeoff or landing, the same on server and client: the server moves the bee
 * along it every tick and the client draws it there between ticks, so the flight looks smooth whatever the packets do.
 * <p>
 * A takeoff rises out of the hive, loops once around it while climbing and flies off along {@link #heading} into the
 * sky. A landing comes in from the sky on a curve to one side, slows down and settles into the hive (or hovers in
 * front of the player it brings something to). The bee flies at {@link #SPEED} all the way, only speeding up as it
 * leaves and slowing down as it arrives.
 */
public final class FlightPath {
    /** A takeoff out of a hive: the bee pops out of it first. */
    public static final int FROM_HIVE = 1;
    /** A landing into a hive: the bee goes in at the end. */
    public static final int INTO_HIVE = 2;
    /** The bee goes out of sight in the sky (a takeoff) or comes into sight there (a landing): it shrinks or grows. */
    public static final int VANISH = 4;
    /** The bee flies to or from another dimension: a portal swirl where it vanishes or appears. */
    public static final int OTHER_WORLD = 8;
    /** Fire Resistant Wings carry it: a trail of small flames. */
    public static final int FIRE = 16;
    /** Low Gravity Wings carry it: a trail of purple sparkles. */
    public static final int GRAVITY = 32;

    /** How fast a bee flies, in blocks a tick. */
    public static final double SPEED = 0.28;
    /** How high and how far (flat) from the hive the bee is when it goes out of sight. */
    public static final double HEIGHT = 10, MAX_REACH = 14;
    /** How high above a hive's top the bee hovers before going in. */
    private static final double HOVER = 0.9;
    /** How long a bee hovers in front of a player to hand them something, in ticks. */
    private static final int PLAYER_HOVER_TICKS = 16;
    private static final int SAMPLES = 64;

    private final boolean landing;
    private final Vec3 anchor;
    private final Vec3 heading;
    private final double reach;
    private final double height;
    private final long start;
    private final int duration;
    private final int side;
    private final int flags;
    private final int follow;
    /** How far along the curve each of {@link #SAMPLES} steps of its shape is, from 0 to 1. */
    private double @Nullable [] travelled;
    private double length;

    /**
     * @param landing  a landing, not a takeoff
     * @param anchor   where a takeoff starts, or a landing ends (unless it follows a player)
     * @param heading  the way the bee flies, flat and of length 1
     * @param reach    how far away (flat) the bee is at the far end: where it disappears or appears in the sky
     * @param height   how much higher than the anchor the far end is
     * @param start    the level's game time the curve starts at
     * @param duration in ticks
     * @param side     1 or -1: the way the bee curves
     * @param flags    {@link #FROM_HIVE}, {@link #INTO_HIVE}, {@link #VANISH}, {@link #OTHER_WORLD}, {@link #FIRE},
     *                 {@link #GRAVITY}
     * @param follow   the entity id of the player a landing ends at, or -1
     */
    public FlightPath(boolean landing, Vec3 anchor, Vec3 heading, double reach, double height, long start,
        int duration, int side, int flags, int follow) {
        this.landing = landing;
        this.anchor = anchor;
        this.heading = heading;
        this.reach = reach;
        this.height = height;
        this.start = start;
        this.duration = Math.max(1, duration);
        this.side = side;
        this.flags = flags;
        this.follow = follow;
    }

    /** A takeoff from {@code from}, not yet timed. */
    public static FlightPath takeoff(Vec3 from, Vec3 heading, double reach, double height, int side, int flags) {
        return new FlightPath(false, from, heading, reach, height, 0, 1, side, flags, -1);
    }

    /** A landing at {@code to} (or at the player {@code follow}, if not -1), not yet timed. */
    public static FlightPath landing(Vec3 to, Vec3 heading, double reach, double height, int side, int flags,
        int follow) {
        return new FlightPath(true, to, heading, reach, height, 0, 1, side, flags, follow);
    }

    /**
     * A takeoff from {@code from} and a landing at {@code to} that meet halfway in the sky, so the bee is seen all the
     * way: for places closer than twice {@link #MAX_REACH}.
     */
    public static FlightPath[] meeting(Vec3 from, Vec3 to, Vec3 heading, int side, int takeoffFlags,
        int landingFlags, int follow) {
        double distance = to.subtract(from).horizontalDistance();
        double height = Mth.clamp(distance * 0.35, 3, HEIGHT);
        FlightPath takeoff = takeoff(from, heading, distance / 2, height, side, takeoffFlags);
        double meetY = from.y + takeoff.offset(1).y;
        double hover = landing(to, heading, distance / 2, 0, side, landingFlags, follow).offset(0).y;
        return new FlightPath[]{takeoff,
            landing(to, heading, distance / 2, meetY - to.y - hover, side, landingFlags, follow)};
    }

    /** A takeoff or landing that goes out of sight in the sky. */
    public static FlightPath far(boolean landing, Vec3 anchor, Vec3 heading, int side, int flags, int follow) {
        return new FlightPath(landing, anchor, heading, MAX_REACH, HEIGHT, 0, 1, side, flags | VANISH,
            landing ? follow : -1);
    }

    /**
     * How long a bee from a hive at {@code from} to a hive at {@code to} in the same world takes to be seen taking
     * off and landing at {@link #SPEED}: no flight between them is shorter.
     */
    public static int seenTicks(Vec3 from, Vec3 to) {
        Vec3 flat = to.subtract(from).multiply(1, 0, 1);
        Vec3 heading = flat.lengthSqr() > 1.0E-6 ? flat.normalize() : new Vec3(1, 0, 0);
        if (flat.length() <= 2 * MAX_REACH) {
            FlightPath[] legs = meeting(from, to, heading, 1, FROM_HIVE, INTO_HIVE, -1);
            return legs[0].naturalTicks() + legs[1].naturalTicks();
        }
        return far(false, from, heading, 1, FROM_HIVE, -1).naturalTicks()
            + far(true, to, heading, 1, INTO_HIVE, -1).naturalTicks();
    }

    /** The same curve, flown from {@code start} for {@code duration} ticks. */
    public FlightPath timed(long start, int duration) {
        return new FlightPath(landing, anchor, heading, reach, height, start, duration, side, flags, follow);
    }

    public boolean landing() {
        return landing;
    }

    public Vec3 anchor() {
        return anchor;
    }

    public Vec3 heading() {
        return heading;
    }

    public double reach() {
        return reach;
    }

    public double height() {
        return height;
    }

    public long start() {
        return start;
    }

    public int duration() {
        return duration;
    }

    public int side() {
        return side;
    }

    public int flags() {
        return flags;
    }

    public int follow() {
        return follow;
    }

    public boolean has(int flag) {
        return (flags & flag) != 0;
    }

    // ---- timing ----

    /** How far along the curve the bee is at {@code gameTime} (plus {@code partial} of a tick), 0 to 1. */
    public float progress(long gameTime, float partial) {
        return Mth.clamp((gameTime - start + partial) / duration, 0, 1);
    }

    /** How many ticks the bee takes for this curve at {@link #SPEED}: speeding up, slowing down and hovering too. */
    public int naturalTicks() {
        double flying = length() / SPEED / (1 - speedUp() / 2 - slowDown() / 2);
        return (int) Math.ceil(flying) + (hoversAtPlayer() ? PLAYER_HOVER_TICKS : 0);
    }

    /** Part of the flying time the bee speeds up for, at the start. */
    private double speedUp() {
        if (landing)
            return 0;
        return has(FROM_HIVE) ? 0.2 : 0.12;
    }

    /** Part of the flying time the bee slows down for, at the end. */
    private double slowDown() {
        if (!landing)
            return 0;
        return has(INTO_HIVE) ? 0.22 : 0.3;
    }

    private boolean hoversAtPlayer() {
        return landing && follow >= 0;
    }

    /** Part of the time the bee hovers in front of the player, at the end. */
    private double hoverShare() {
        return hoversAtPlayer() ? Math.min(0.35, PLAYER_HOVER_TICKS / (double) duration) : 0;
    }

    // ---- where the bee is ----

    /** Where the bee is at {@code t} of the time, in {@code level} (to find the player it lands at). */
    public Vec3 at(Level level, float t) {
        Vec3 end = end(level);
        double hover = hoverShare();
        if (hover > 0 && t >= 1 - hover) {
            double ticks = (t - (1 - hover)) * duration;
            return end.add(0, 0.06 * Math.sin(ticks * 0.45), 0);
        }
        double flying = hover > 0 ? t / (1 - hover) : t;
        return end.add(offset(along(distance(Mth.clamp(flying, 0, 1)))));
    }

    /** The fixed end of the curve: the anchor, or the spot in front of the player it follows. */
    public Vec3 end(Level level) {
        if (follow >= 0) {
            Entity player = level.getEntity(follow);
            if (player != null)
                return hoverPoint(player);
        }
        return anchor;
    }

    /** Where a bee hovers to hand a player something: in front of their face, a little below their eyes. */
    public static Vec3 hoverPoint(Entity player) {
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        return player.getEyePosition().add(ahead.scale(2.1)).add(0, -0.5, 0);
    }

    /** How far along the curve (0 to 1) the bee is at {@code t} of its flying time: speeding up, steady, slowing. */
    private double distance(double t) {
        double up = speedUp(), down = slowDown();
        double total = 1 - up / 2 - down / 2;
        double done;
        if (t < up)
            done = t * t / (2 * up);
        else if (t <= 1 - down)
            done = up / 2 + (t - up);
        else {
            double left = 1 - t;
            done = total - left * left / (2 * down);
        }
        return Mth.clamp(done / total, 0, 1);
    }

    /** The shape's parameter at {@code distance} (0 to 1) along the curve. */
    private double along(double distance) {
        double[] travelled = travelled();
        int low = 0, high = SAMPLES;
        while (high - low > 1) {
            int mid = (low + high) >>> 1;
            if (travelled[mid] <= distance)
                low = mid;
            else
                high = mid;
        }
        double span = travelled[high] - travelled[low];
        double within = span <= 1.0E-9 ? 0 : (distance - travelled[low]) / span;
        return (low + Mth.clamp(within, 0, 1)) / SAMPLES;
    }

    /** How long the curve is, in blocks. */
    public double length() {
        travelled();
        return length;
    }

    private double[] travelled() {
        if (travelled != null)
            return travelled;
        double[] steps = new double[SAMPLES + 1];
        Vec3 last = offset(0);
        for (int i = 1; i <= SAMPLES; i++) {
            Vec3 here = offset(i / (double) SAMPLES);
            steps[i] = steps[i - 1] + here.distanceTo(last);
            last = here;
        }
        length = steps[SAMPLES];
        for (int i = 1; i <= SAMPLES; i++)
            steps[i] = length > 1.0E-6 ? steps[i] / length : i / (double) SAMPLES;
        return travelled = steps;
    }

    /** The shape of the curve from its fixed end, at {@code u} from 0 (a takeoff's start) to 1 (a landing's end). */
    private Vec3 offset(double u) {
        Vec3 sideways = new Vec3(-heading.z, 0, heading.x).scale(side);
        if (!landing) {
            double lift = has(FROM_HIVE) ? 0.8 : 0.4;
            double rise = lift * Math.sin(Math.PI / 2 * clamp(u / 0.15))
                + height * Math.pow(clamp((u - 0.15) / 0.85), 1.3);
            // one loop out and back around the hive while climbing, then off along the heading
            double turn = smooth(clamp((u - 0.05) / 0.5));
            double radius = Math.min(1.3, 0.4 + reach * 0.12) * Math.sin(Math.PI * turn);
            double angle = Mth.atan2(heading.z, heading.x) + Math.PI + 2 * Math.PI * turn * side;
            double away = reach * Math.pow(smooth(clamp((u - 0.3) / 0.7)), 1.4);
            return heading.scale(away).add(Math.cos(angle) * radius, rise, Math.sin(angle) * radius);
        }
        double left = 1 - u;
        double far = reach * Math.pow(smooth(clamp((left - 0.25) / 0.75)), 1.4);
        double rise = height * Math.pow(clamp((left - 0.2) / 0.8), 1.3);
        if (has(INTO_HIVE))
            rise += HOVER * smooth(clamp(left / 0.3));
        double swoop = Math.min(3.5, reach * 0.35) * Math.sin(Math.PI * clamp((left - 0.1) / 0.9));
        return heading.scale(-far).add(sideways.scale(swoop)).add(0, rise, 0);
    }

    /** How big the bee is drawn at {@code t}: it pops out of the hive, goes into it, and shrinks away in the sky. */
    public float scale(float t) {
        float scale = 1;
        if (!landing && has(FROM_HIVE))
            scale = Math.min(scale, popIn(t * duration / 5f));
        if (!landing && has(VANISH))
            scale = Math.min(scale, (1 - t) * duration / 8f);
        if (landing && has(VANISH))
            scale = Math.min(scale, t * duration / 8f);
        if (landing && has(INTO_HIVE))
            scale = Math.min(scale, (1 - t) * duration / 4f);
        return Mth.clamp(scale, 0, 1);
    }

    /** Grows past full size a little and back: 0 at 0, 1 from 1 on. */
    private static float popIn(float x) {
        if (x >= 1)
            return 1;
        float c = 1.7f;
        float u = x - 1;
        return Math.max(0, 1 + (c + 1) * u * u * u + c * u * u);
    }

    private static double clamp(double x) {
        return Mth.clamp(x, 0, 1);
    }

    private static double smooth(double x) {
        return x * x * (3 - 2 * x);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof FlightPath path && landing == path.landing && anchor.equals(path.anchor)
            && heading.equals(path.heading) && reach == path.reach && height == path.height && start == path.start
            && duration == path.duration && side == path.side && flags == path.flags && follow == path.follow;
    }

    @Override
    public int hashCode() {
        return Objects.hash(landing, anchor, heading, reach, height, start, duration, side, flags, follow);
    }
}
