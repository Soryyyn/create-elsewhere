package io.github.soryyyn.elsewhere.flight;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The curve a Gloam Drone flies, the same on server and client: a smooth curve through a few points, flown from a
 * game time for a number of ticks. The server moves the drone along it every tick and the client draws it there between
 * ticks, so the flight looks smooth whatever the packets do. The server plans the points ({@link FlightPlanner});
 * they are synced with the drone, once.
 * <p>
 * The drone flies at {@link #SPEED} all the way, only speeding up as it leaves and slowing down as it arrives. A curve
 * that ends at a player follows them: it bends towards where they are now, and the drone hovers in front of them at the
 * end.
 */
public final class FlightPath {
    /**
     * The drone leaves its port at the start: hidden while the pad lifts it to the hatch ({@link #LAUNCH_HIDDEN}), then
     * the spring pops it up out of the hatch ({@link #LAUNCH_POP}) and it hangs there a moment ({@link #LAUNCH_HANG})
     * before it flies. The curve starts where the pop ends, {@link #POP_HEIGHT} above the hatch.
     */
    public static final int FROM_PORT = 1;
    /** The drone drops into its own port's hatch at the end, onto the pad. */
    public static final int INTO_PORT = 2;
    /** The drone comes into sight in the sky at the start: it grows. */
    public static final int FADE_IN = 4;
    /** The drone goes out of sight in the sky at the end: it shrinks. */
    public static final int FADE_OUT = 8;
    /** The drone flies to or from another dimension: a portal swirl where it goes out of or comes into sight. */
    public static final int OTHER_WORLD = 16;
    /** To or from the Nether: a trail of small flames. */
    public static final int FIRE = 32;
    /** To or from the End: a trail of purple sparkles. */
    public static final int GRAVITY = 64;
    /** Where in the flags the coat ({@link DroneCoat}) of the world the drone flies from is, and of the one it flies to. */
    private static final int COAT_FROM = 7, COAT_TO = 9, COAT_BITS = 3;
    /** The drone waits in front of the player it brought something to, for them to take it: all the curve long. */
    public static final int WAITING = 1 << 11;
    /** Where in the flags the place of a drone is, among the drones flying to or waiting for the same player. */
    private static final int SLOT = 12, SLOT_BITS = 7;
    /** The drone brings a stack to another port: it hovers over the hatch at the end and drops the stack in. */
    public static final int AT_PORT = 1 << 19;
    /** How far apart drones waiting for the same player hover, side by side. */
    private static final double SLOT_SPACING = 1.0;

    /** How fast a drone flies, in blocks a tick. */
    public static final double SPEED = 0.28;
    /** How long a drone hovers in front of a player to hand them something, in ticks. */
    private static final int PLAYER_HOVER_TICKS = 16;
    /** How long a drone hovers over another port's hatch to drop a stack in, in ticks. */
    private static final int PORT_HOVER_TICKS = 10;
    /**
     * Out of a port, in ticks: hidden in the port while the pad lifts it, popping up out of the hatch, hanging over it.
     * The port's renderer shows the pad and the hatch on the same clock.
     */
    public static final int LAUNCH_HIDDEN = 10, LAUNCH_POP = 4, LAUNCH_HANG = 6;
    public static final int LAUNCH_TICKS = LAUNCH_HIDDEN + LAUNCH_POP + LAUNCH_HANG;
    /** How high the spring pops a drone out of its port, in blocks, from where its feet are on the pad. */
    public static final double POP_HEIGHT = 1.4;
    /** How many ticks a drone takes to shrink away in the sky (or into a portal), and to grow back into sight. */
    private static final float SKY_SCALE_TICKS = 8;
    /** How many ticks a drone takes to change coat on each side of a portal. */
    private static final float COAT_TICKS = 18;
    /** The handles of the easing curve sizes change by, as in CSS cubic-bezier(EASE_IN, 0, EASE_OUT, 1). */
    private static final float EASE_IN = 0.75f, EASE_OUT = 0.25f;
    /** Steps of the curve between two of its points, to measure it. */
    private static final int STEPS = 8;

    /** No path: a drone that hasn't been given one. */
    public static final FlightPath NONE = new FlightPath(List.of(), 0, 1, 0, -1);

    public static final StreamCodec<ByteBuf, FlightPath> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public FlightPath decode(ByteBuf buf) {
            int count = ByteBufCodecs.VAR_INT.decode(buf);
            List<Vec3> points = new ArrayList<>(count);
            if (count > 0) {
                Vec3 first = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
                points.add(first);
                for (int i = 1; i < count; i++)
                    points.add(first.add(buf.readFloat(), buf.readFloat(), buf.readFloat()));
            }
            long start = buf.readLong();
            int duration = ByteBufCodecs.VAR_INT.decode(buf);
            int flags = ByteBufCodecs.VAR_INT.decode(buf);
            int follow = ByteBufCodecs.VAR_INT.decode(buf) - 1;
            return new FlightPath(points, start, duration, flags, follow);
        }

        @Override
        public void encode(ByteBuf buf, FlightPath path) {
            List<Vec3> points = path.points;
            ByteBufCodecs.VAR_INT.encode(buf, points.size());
            if (!points.isEmpty()) {
                // the rest as offsets from the first: floats are exact enough for that anywhere in the world
                Vec3 first = points.getFirst();
                buf.writeDouble(first.x).writeDouble(first.y).writeDouble(first.z);
                for (int i = 1; i < points.size(); i++) {
                    Vec3 offset = points.get(i).subtract(first);
                    buf.writeFloat((float) offset.x).writeFloat((float) offset.y).writeFloat((float) offset.z);
                }
            }
            buf.writeLong(path.start);
            ByteBufCodecs.VAR_INT.encode(buf, path.duration);
            ByteBufCodecs.VAR_INT.encode(buf, path.flags);
            ByteBufCodecs.VAR_INT.encode(buf, path.follow + 1);
        }
    };

    /** How a drone's path is synced with it. */
    public static final EntityDataSerializer<FlightPath> SERIALIZER = EntityDataSerializer.forValueType(STREAM_CODEC);

    private final List<Vec3> points;
    private final long start;
    private final int duration;
    private final int flags;
    private final int follow;
    private Vec3 @Nullable [] samples;
    /** How far along the curve each sample is, from 0 to 1. */
    private double @Nullable [] travelled;
    private double length;

    /**
     * @param points   the points the curve goes through, from where the drone starts to where it ends
     * @param start    the level's game time the curve starts at
     * @param duration in ticks
     * @param flags    {@link #FROM_PORT}, {@link #INTO_PORT}, {@link #AT_PORT}, {@link #FADE_IN}, {@link #FADE_OUT},
     *                 {@link #OTHER_WORLD}, {@link #FIRE}, {@link #GRAVITY}, and the coats ({@link #coats})
     * @param follow   the entity id of the player the curve ends at, or -1
     */
    public FlightPath(List<Vec3> points, long start, int duration, int flags, int follow) {
        this.points = List.copyOf(points);
        this.start = start;
        this.duration = Math.max(1, duration);
        this.flags = flags;
        this.follow = follow;
    }

    /** Through {@code points}, not yet timed. */
    public static FlightPath through(List<Vec3> points, int flags, int follow) {
        return new FlightPath(points, 0, 1, flags, follow);
    }

    /** The same curve, flown from {@code start} for {@code duration} ticks. */
    public FlightPath timed(long start, int duration) {
        return new FlightPath(points, start, duration, flags, follow);
    }

    /**
     * A drone waiting in front of the player {@code follow} (slot {@code slot} of the drones waiting for them) from
     * {@code start} for {@code duration} ticks. {@code at} is only where it started waiting: it stays with the player.
     */
    public static FlightPath waiting(Vec3 at, long start, int duration, int flags, int slot, int follow) {
        return new FlightPath(List.of(at), start, duration, flags | WAITING | slotFlags(slot), follow);
    }

    /** The flags of the place {@code slot} in front of a player: a curve to them ends there, a waiting drone hovers there. */
    public static int slotFlags(int slot) {
        return Math.min(Math.max(0, slot), SLOT_BITS) << SLOT;
    }

    /** Where among the drones waiting for the same player this one hovers: 0 in the middle, then right, left... */
    public int slot() {
        return flags >> SLOT & SLOT_BITS;
    }

    /** The same curve with other flags. */
    public FlightPath withFlags(int flags) {
        return new FlightPath(points, start, duration, flags, follow);
    }

    public boolean isEmpty() {
        return points.isEmpty();
    }

    public List<Vec3> points() {
        return points;
    }

    public long start() {
        return start;
    }

    public int duration() {
        return duration;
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

    /** The way the drone starts off, flat. */
    public Vec3 startHeading() {
        Vec3[] samples = samples();
        for (int i = 1; i < samples.length; i++) {
            Vec3 flat = samples[i].subtract(samples[0]).multiply(1, 0, 1);
            if (flat.lengthSqr() > 0.01)
                return flat.normalize();
        }
        return new Vec3(0, 0, 1);
    }

    // ---- timing ----

    /** How far along the curve the drone is at {@code gameTime} (plus {@code partial} of a tick), 0 to 1. */
    public float progress(long gameTime, float partial) {
        return Mth.clamp((gameTime - start + partial) / duration, 0, 1);
    }

    /** How many ticks the drone takes for this curve at {@link #SPEED}: speeding up, slowing down and hovering too. */
    public int naturalTicks() {
        double flying = length() / SPEED + (speedUpTicks() + slowDownTicks()) / 2.0;
        return (int) Math.ceil(flying) + hoverTicks() + (has(FROM_PORT) ? LAUNCH_TICKS : 0);
    }

    private int speedUpTicks() {
        if (has(FADE_IN))
            return 0;
        return has(FROM_PORT) ? 10 : 6;
    }

    private int slowDownTicks() {
        if (has(FADE_OUT))
            return 0;
        return has(INTO_PORT) ? 12 : 16;
    }

    private boolean hoversAtPlayer() {
        return follow >= 0;
    }

    /** How long the drone hovers at the end: in front of the player, or over the hatch of the port it brings to. */
    private int hoverTicks() {
        return hoversAtPlayer() ? PLAYER_HOVER_TICKS : has(AT_PORT) ? PORT_HOVER_TICKS : 0;
    }

    /**
     * Part of the time the drone hovers at the end, in front of the player or over a port's hatch (all of it while
     * waiting).
     */
    private double hoverShare() {
        if (has(WAITING))
            return 1;
        return Math.min(0.35, hoverTicks() / (double) duration);
    }

    /** Part of the time the drone leaves its port at the start: lifted, popped up, hanging (see {@link #FROM_PORT}). */
    private double launchShare() {
        return has(FROM_PORT) ? Math.min(0.45, LAUNCH_TICKS / (double) duration) : 0;
    }

    /** How many ticks into its launch the drone is at {@code t} (only while it leaves its port). */
    private double launchTick(float t) {
        double share = launchShare();
        return share <= 0 ? LAUNCH_TICKS : t / share * LAUNCH_TICKS;
    }

    /** Whether the drone is still in its port at {@code t}, on the pad going up: the port draws it then. */
    public boolean hidden(float t) {
        return has(FROM_PORT) && launchTick(t) < LAUNCH_HIDDEN;
    }

    /** Whether the drone hovers in front of the player it brings something to at {@code t}, or is about to. */
    public boolean nearlyHovering(float t) {
        return hoversAtPlayer() && t > 1 - hoverShare() - 0.1;
    }

    /** Whether the drone hovers at {@code t}, in front of the player or over a port's hatch (not flying there any more). */
    public boolean hovering(float t) {
        double hover = hoverShare();
        return hover > 0 && t >= 1 - hover;
    }

    /** How far the drone bobs up or down at {@code t} while it hovers in front of the player. */
    public double bob(float t) {
        double ticks = (t - (1 - hoverShare())) * duration;
        return 0.06 * Math.sin(ticks * 0.45);
    }

    // ---- where the drone is ----

    /** Where the drone is at {@code t} of the time, in {@code level} (to find the player it flies to). */
    public Vec3 at(Level level, float t) {
        return at(level, t, Float.NaN);
    }

    /**
     * As {@link #at(Level, float)}, ending in front of the player as if they faced {@code facing} (degrees; NaN: where
     * they look now).
     */
    public Vec3 at(Level level, float t, float facing) {
        if (points.isEmpty())
            return Vec3.ZERO;
        Vec3 end = end(level, facing);
        if (hovering(t))
            return end.add(0, bob(t), 0);
        double launch = launchShare();
        if (launch > 0 && t < launch)
            return launchAt(launchTick(t));
        double hover = hoverShare();
        double flying = (t - launch) / (1 - launch - hover);
        double distance = distance(Mth.clamp(flying, 0, 1));
        Vec3 pos = along(distance);
        if (follow >= 0) {
            // bend the last stretch towards where the player is now: the rest keeps clear of what's built
            Vec3 moved = end.subtract(points.getLast());
            double stretch = Math.max(4, moved.length() * 1.5);
            double left = (1 - distance) * length();
            pos = pos.add(moved.scale(smooth(Mth.clamp(1 - left / stretch, 0, 1))));
        }
        return pos;
    }

    /**
     * Where the drone is {@code tick} ticks into leaving its port: on the pad at the hatch, then popped up by the spring
     * (quick at first, slowing to the top, a little past it and back), then hanging there with a slight bob that ends
     * where the curve starts.
     */
    private Vec3 launchAt(double tick) {
        Vec3 top = points.getFirst();
        if (tick < LAUNCH_HIDDEN)
            return top.add(0, -POP_HEIGHT, 0);
        double pop = Math.min(1, (tick - LAUNCH_HIDDEN) / LAUNCH_POP);
        // out fast, then a small overshoot as the spring lets go
        double up = 1 - Math.pow(1 - pop, 3) + 0.12 * Math.sin(Math.PI * pop);
        double hang = Math.max(0, tick - LAUNCH_HIDDEN - LAUNCH_POP);
        return top.add(0, -POP_HEIGHT * (1 - up) + 0.04 * Math.sin(Math.PI * Math.min(1, hang / LAUNCH_HANG)), 0);
    }

    /** The end of the curve: its last point, or the spot in front of the player it follows. */
    public Vec3 end(Level level) {
        return end(level, Float.NaN);
    }

    /** As {@link #end(Level)}, for the player facing {@code facing} (degrees; NaN: where they look now). */
    public Vec3 end(Level level, float facing) {
        if (follow >= 0) {
            Entity player = level.getEntity(follow);
            if (player != null)
                return hoverPoint(player, slot(), Float.isNaN(facing) ? player.getYRot() : facing);
        }
        return points.isEmpty() ? Vec3.ZERO : points.getLast();
    }

    /**
     * Where a drone hovers to hand a player something: in front of their face, a little below their eyes; closer, or
     * above their head, if a block is in the way.
     */
    public static Vec3 hoverPoint(Entity player) {
        return hoverPoint(player, 0);
    }

    /**
     * Where the drone in {@code slot} of those waiting for a player hovers: the first in front of them, the others side
     * by side next to it, right, left, further right...; stacked above their head where there's no room.
     */
    public static Vec3 hoverPoint(Entity player, int slot) {
        return hoverPoint(player, slot, player.getYRot());
    }

    /** As {@link #hoverPoint(Entity, int)}, for the player facing {@code facing} (degrees) instead of where they look. */
    public static Vec3 hoverPoint(Entity player, int slot, float facing) {
        float yaw = facing * Mth.DEG_TO_RAD;
        Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 across = new Vec3(-ahead.z, 0, ahead.x).scale((slot + 1) / 2 * SLOT_SPACING * (slot % 2 == 1 ? 1 : -1));
        Vec3 face = player.getEyePosition().add(0, -0.5, 0);
        Level level = player.level();
        for (double distance : new double[]{2.1, 1.6, 1.2}) {
            Vec3 spot = face.add(ahead.scale(distance)).add(across);
            if (FlightSpace.clear(level, spot) && clearLine(level, face, spot))
                return spot;
        }
        Vec3 above = player.position().add(0, player.getBbHeight() + 0.3 + slot * 0.6, 0);
        return FlightSpace.clear(level, above) ? above : face.add(ahead.scale(1.2)).add(across);
    }

    private static boolean clearLine(Level level, Vec3 from, Vec3 to) {
        int steps = (int) Math.ceil(from.distanceTo(to) / 0.3);
        for (int i = 1; i <= steps; i++)
            if (!FlightSpace.clear(level, from.lerp(to, i / (double) steps)))
                return false;
        return true;
    }

    /** How far along the curve (0 to 1) the drone is at {@code t} of its flying time: speeding up, steady, slowing. */
    private double distance(double t) {
        double flyingTicks = duration * (1 - launchShare() - hoverShare());
        double up = Math.min(0.4, speedUpTicks() / flyingTicks);
        double down = Math.min(0.4, slowDownTicks() / flyingTicks);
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

    /** The point {@code distance} (0 to 1) of the way along the curve. */
    public Vec3 along(double distance) {
        Vec3[] samples = samples();
        if (samples.length == 1)
            return samples[0];
        double[] travelled = travelled();
        int low = 0, high = samples.length - 1;
        while (high - low > 1) {
            int mid = (low + high) >>> 1;
            if (travelled[mid] <= distance)
                low = mid;
            else
                high = mid;
        }
        double span = travelled[high] - travelled[low];
        double within = span <= 1.0E-9 ? 0 : (distance - travelled[low]) / span;
        return samples[low].lerp(samples[high], Mth.clamp(within, 0, 1));
    }

    /** How long the curve is, in blocks. */
    public double length() {
        travelled();
        return length;
    }

    /** Points close together along the curve, from start to end: {@link #STEPS} between two of its points. */
    public Vec3[] samples() {
        if (samples != null)
            return samples;
        if (points.size() < 2)
            return samples = new Vec3[]{points.isEmpty() ? Vec3.ZERO : points.getFirst()};
        int n = points.size();
        Vec3[] out = new Vec3[(n - 1) * STEPS + 1];
        for (int i = 0; i < n - 1; i++) {
            Vec3 p1 = points.get(i), p2 = points.get(i + 1);
            Vec3 p0 = i > 0 ? points.get(i - 1) : p1.scale(2).subtract(p2);
            Vec3 p3 = i + 2 < n ? points.get(i + 2) : p2.scale(2).subtract(p1);
            for (int step = 0; step < STEPS; step++)
                out[i * STEPS + step] = catmullRom(p0, p1, p2, p3, step / (double) STEPS);
        }
        out[out.length - 1] = points.getLast();
        return samples = out;
    }

    private double[] travelled() {
        if (travelled != null)
            return travelled;
        Vec3[] samples = samples();
        double[] steps = new double[samples.length];
        for (int i = 1; i < samples.length; i++)
            steps[i] = steps[i - 1] + samples[i].distanceTo(samples[i - 1]);
        length = steps[samples.length - 1];
        for (int i = 1; i < samples.length; i++)
            steps[i] = length > 1.0E-6 ? steps[i] / length : i / (double) (samples.length - 1);
        return travelled = steps;
    }

    /** A centripetal Catmull-Rom curve from {@code p1} to {@code p2}: smooth, without loops or overshoots. */
    private static Vec3 catmullRom(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double u) {
        double t1 = knot(p0, p1), t2 = t1 + knot(p1, p2), t3 = t2 + knot(p2, p3);
        double t = t1 + (t2 - t1) * u;
        Vec3 a1 = mix(p0, p1, 0, t1, t), a2 = mix(p1, p2, t1, t2, t), a3 = mix(p2, p3, t2, t3, t);
        Vec3 b1 = mix(a1, a2, 0, t2, t), b2 = mix(a2, a3, t1, t3, t);
        return mix(b1, b2, t1, t2, t);
    }

    private static double knot(Vec3 a, Vec3 b) {
        return Math.max(1.0E-3, Math.sqrt(a.distanceTo(b)));
    }

    private static Vec3 mix(Vec3 a, Vec3 b, double ta, double tb, double t) {
        double span = tb - ta;
        return a.scale((tb - t) / span).add(b.scale((t - ta) / span));
    }

    // ---- how it looks ----

    /** Whether Gloam still drips off the drone at {@code t}: just lifted out of the Gloam in its port. */
    public boolean dripping(float t) {
        return has(FROM_PORT) && launchTick(t) < LAUNCH_TICKS + 20;
    }

    /**
     * How big the drone is drawn at {@code t}: nothing while it is still in its port (the port draws it), and it
     * shrinks away in the sky.
     */
    public float scale(float t) {
        if (hidden(t))
            return 0;
        float scale = 1;
        if (has(FADE_OUT))
            scale = Math.min(scale, ease((1 - t) * duration / SKY_SCALE_TICKS));
        if (has(FADE_IN))
            scale = Math.min(scale, ease(t * duration / SKY_SCALE_TICKS));
        return Mth.clamp(scale, 0, 1);
    }

    /** The flags for a flight from {@code from} to {@code to}: the coats a drone wears in each. */
    public static int coats(ResourceKey<Level> from, ResourceKey<Level> to) {
        return DroneCoat.of(from).ordinal() << COAT_FROM | DroneCoat.of(to).ordinal() << COAT_TO;
    }

    /** The coat the drone wears in the world it flies from. */
    public DroneCoat fromCoat() {
        return DroneCoat.byIndex(flags >> COAT_FROM & COAT_BITS);
    }

    /** The coat the drone wears in the world it flies to. */
    public DroneCoat toCoat() {
        return DroneCoat.byIndex(flags >> COAT_TO & COAT_BITS);
    }

    /**
     * How far the drone has changed from its {@link #fromCoat} to its {@link #toCoat} at {@code t}, 0 to 1: half way
     * by the time it shrinks into a portal, the rest after it has grown out of the one on the other side.
     */
    public float coatShift(float t) {
        if (!has(OTHER_WORLD))
            return 0;
        if (has(FADE_OUT))
            return 0.5f * ease(1 - ((1 - t) * duration - SKY_SCALE_TICKS) / COAT_TICKS);
        if (has(FADE_IN))
            return 0.5f + 0.5f * ease((t * duration - SKY_SCALE_TICKS) / COAT_TICKS);
        return 0;
    }

    /**
     * Whether a portal swirls around the drone at {@code t}: where it leaves for or comes from another world. A leg
     * that fades out into a portal comes from this world, even if it fades in at its start (a drone that went out of
     * sight and turns back): no swirl there.
     */
    public boolean portal(float t) {
        return has(OTHER_WORLD) && (has(FADE_IN) && !has(FADE_OUT) && t * duration < 14
            || has(FADE_OUT) && (1 - t) * duration < 14);
    }

    /**
     * Eased in and out hard, like CSS cubic-bezier(0.75, 0, 0.25, 1): slow from 0, quick through the middle, slow
     * into 1.
     */
    static float ease(float x) {
        x = Mth.clamp(x, 0, 1);
        // the curve's x only grows with u: find the u where it is x, then its y there
        float lo = 0, hi = 1, u = x;
        for (int i = 0; i < 18; i++) {
            u = (lo + hi) / 2;
            if (bezier(u, EASE_IN, EASE_OUT) < x)
                lo = u;
            else
                hi = u;
        }
        return bezier(u, 0, 1);
    }

    /** A cubic bezier from 0 to 1 with handles {@code a} and {@code b}, at {@code u}. */
    private static float bezier(float u, float a, float b) {
        float v = 1 - u;
        return 3 * v * v * u * a + 3 * v * u * u * b + u * u * u;
    }

    private static double smooth(double x) {
        return x * x * (3 - 2 * x);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof FlightPath path && points.equals(path.points) && start == path.start
            && duration == path.duration && flags == path.flags && follow == path.follow;
    }

    @Override
    public int hashCode() {
        return Objects.hash(points, start, duration, flags, follow);
    }
}
