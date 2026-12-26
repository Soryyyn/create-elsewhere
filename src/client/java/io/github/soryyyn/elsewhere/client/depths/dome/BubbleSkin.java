package io.github.soryyyn.elsewhere.client.depths.dome;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.soryyyn.elsewhere.depths.dome.Domes;
import io.github.soryyyn.elsewhere.depths.dome.Domes.Dome;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.DoubleStream;
import java.util.stream.Stream;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The walls that one dome adds to the bubble it shares with those it meets. A wide bubble has thousands: they are worked out once
 * for as long as the domes keep their size and their places to each other, and a frame only colours the corners it sees.
 */
public final class BubbleSkin {
    private static final int COLOUR = 0x8BDCF7, RIM = 0xB48CFF;
    private static final float FAINT = 0.05f, BRIGHT = 0.3f;
    /** Off the faces of the blocks beside it, which would flicker through. */
    private static final float INSIDE = 0.01f;
    /** How many blocks round the place where two meet the skin of one runs over into that of the other. */
    private static final float BLENDS = 3;
    /** Parts of a block that places are rounded to, so that domes that ride together count as standing still to each other. */
    private static final double STEPS = 4096;
    /** The same for how wide a dome is, so that one that grows does not get new walls every frame. One turn a minute adds one of them. */
    private static final double SIZES = 16;
    /** How many blocks wide the pieces are that are left out as a whole when they are out of view. */
    private static final int PIECE = 8;
    private static final LoadingCache<Shape, BubbleSkin> SKINS =
        CacheBuilder.newBuilder().expireAfterAccess(Duration.ofSeconds(1)).build(CacheLoader.from(BubbleSkin::new));

    /** A dome's radius, and those it meets as seen from its middle: of two that have the same wall, the first one draws it. */
    private record Shape(double radius, List<Dome> before, List<Dome> after) {
    }

    /** How much of the film round one dome shows at a corner, and where on that dome it is. */
    private record Film(float share, float pitch, float yaw) {
        private float at(float time) {
            return share * (0.5f + 0.5f * Mth.sin(pitch * 8 - time + 1.6f * Mth.sin(yaw * 3 + time * 0.6f)));
        }
    }

    private static final class Corner {
        private final float x, y, z, nx, ny, nz;
        private final Film[] films;
        private final Vector3f seen = new Vector3f(), normal = new Vector3f();
        private int colour, frame;

        private Corner(float x, float y, float z, float nx, float ny, float nz, Film[] films) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.nx = nx;
            this.ny = ny;
            this.nz = nz;
            this.films = films;
        }
    }

    /** A rectangle of a block's side, by its corners, with where they are on that side. */
    private record Wall(Corner a, Corner b, Corner c, Corner d, Direction side, float u, float v, float toU, float toV) {
    }

    private record Piece(AABB box, Wall[] walls) {
    }

    private final Shape shape;
    private final List<Piece> pieces;
    private int frame;

    /** That of {@code dome}, one of {@code all}. */
    public static BubbleSkin of(Dome dome, List<Dome> all) {
        List<Dome> before = new ArrayList<>(), after = new ArrayList<>();
        boolean passed = false;
        for (Dome other : all)
            if (other == dome)
                passed = true;
            else if (dome.meets(other)) {
                Vec3 far = other.middle().subtract(dome.middle());
                Vec3 at = new Vec3(rounded(far.x, STEPS), rounded(far.y, STEPS), rounded(far.z, STEPS));
                double radius = rounded(other.radius(), SIZES);
                (passed ? after : before).add(new Dome(at, at, radius, radius));
            }
        return SKINS.getUnchecked(new Shape(rounded(dome.radius(), SIZES), before, after));
    }

    private static double rounded(double value, double steps) {
        return Math.rint(value * steps) / steps;
    }

    private BubbleSkin(Shape shape) {
        this.shape = shape;
        pieces = new Builder(shape).build();
    }

    /**
     * Draws it round a dome at {@code middle}, seen from the pose's origin, or along {@code sight} where there is no perspective,
     * as in Ponder.
     *
     * @param inView whether a box round the dome's middle can be seen
     */
    public void draw(PoseStack.Pose pose, VertexConsumer buffer, Vec3 middle, float time, @Nullable Vector3f sight, Predicate<AABB> inView) {
        frame++;
        float x = (float) middle.x, y = (float) middle.y, z = (float) middle.z;
        Vector3f[] inwards = new Vector3f[Direction.values().length];
        for (Direction side : Direction.values())
            inwards[side.ordinal()] = pose.pose().transformDirection(side.step().mul(-INSIDE));
        for (Piece piece : pieces) {
            if (!inView.test(piece.box))
                continue;
            for (Wall wall : piece.walls) {
                Vector3f inward = inwards[wall.side.ordinal()];
                point(pose, buffer, wall.a, inward, wall.u, wall.v, x, y, z, time, sight);
                point(pose, buffer, wall.b, inward, wall.toU, wall.v, x, y, z, time, sight);
                point(pose, buffer, wall.c, inward, wall.toU, wall.toV, x, y, z, time, sight);
                point(pose, buffer, wall.d, inward, wall.u, wall.toV, x, y, z, time, sight);
            }
        }
    }

    private void point(PoseStack.Pose pose, VertexConsumer buffer, Corner corner, Vector3f inward, float u, float v, float x, float y, float z, float time,
        @Nullable Vector3f sight) {
        if (corner.frame != frame) {
            corner.frame = frame;
            colour(corner, x + corner.x, y + corner.y, z + corner.z, time, sight);
            pose.pose().transformPosition(x + corner.x, y + corner.y, z + corner.z, corner.seen);
            pose.transformNormal(corner.nx, corner.ny, corner.nz, corner.normal);
        }
        Vector3f seen = corner.seen, normal = corner.normal;
        buffer.addVertex(seen.x + inward.x, seen.y + inward.y, seen.z + inward.z, corner.colour, u, v, OverlayTexture.NO_OVERLAY, LightCoordsUtil.FULL_BRIGHT,
            normal.x, normal.y, normal.z);
    }

    private static void colour(Corner corner, float x, float y, float z, float time, @Nullable Vector3f sight) {
        float edge = 1 - (sight != null ? Math.abs(sight.x * corner.nx + sight.y * corner.ny + sight.z * corner.nz)
            : Math.abs(x * corner.nx + y * corner.ny + z * corner.nz) / Math.max(0.01f, Mth.sqrt(x * x + y * y + z * z)));
        float film = 0;
        for (Film one : corner.films)
            film += one.at(time);
        float shimmer = 0.5f + 2.5f * film * film * film * film;
        corner.colour = ARGB.color(FAINT * shimmer + BRIGHT * edge * edge * edge, ARGB.srgbLerp(edge, COLOUR, RIM));
    }

    /** Works the walls out, all seen from the dome's middle. */
    private static final class Builder {
        private final Shape shape;
        private final List<Dome> all;
        private final double[][] cuts;
        private final Long2ObjectMap<Corner> corners = new Long2ObjectOpenHashMap<>();
        private final Long2ObjectMap<List<Wall>> walls = new Long2ObjectOpenHashMap<>();

        private Builder(Shape shape) {
            this.shape = shape;
            Dome own = new Dome(Vec3.ZERO, Vec3.ZERO, shape.radius, shape.radius);
            all = Stream.of(shape.before, List.of(own), shape.after).flatMap(List::stream).toList();
            cuts = new double[][] {cuts(Direction.Axis.X), cuts(Direction.Axis.Y), cuts(Direction.Axis.Z)};
        }

        /** Where the blocks of the others divide those of this one, which only one that moves does, from 0 to 1. */
        private double[] cuts(Direction.Axis axis) {
            return DoubleStream.concat(DoubleStream.of(0, 1), all.stream().mapToDouble(other -> Mth.frac(other.middle().get(axis)))
                .filter(cut -> cut > 0.001 && cut < 0.999)).sorted().distinct().toArray();
        }

        private List<Piece> build() {
            int far = Domes.reach(shape.radius, 0, 0);
            for (int u = -far; u <= far; u++)
                for (int v = -far; v <= far; v++) {
                    int reach = Domes.reach(shape.radius, u, v);
                    if (reach < 0)
                        continue;
                    for (Direction side : Direction.values())
                        side(side, (reach + 0.5f) * side.getAxisDirection().getStep(), u - 0.5f, v - 0.5f);
                }
            return walls.values().stream().map(some -> new Piece(box(some), some.toArray(Wall[]::new))).toList();
        }

        private static AABB box(List<Wall> walls) {
            float x = Float.MAX_VALUE, y = x, z = x, toX = -x, toY = -x, toZ = -x;
            for (Wall wall : walls)
                for (Corner corner : List.of(wall.a, wall.c)) {
                    x = Math.min(x, corner.x);
                    y = Math.min(y, corner.y);
                    z = Math.min(z, corner.z);
                    toX = Math.max(toX, corner.x);
                    toY = Math.max(toY, corner.y);
                    toZ = Math.max(toZ, corner.z);
                }
            return new AABB(x, y, z, toX, toY, toZ).inflate(INSIDE);
        }

        private void side(Direction side, float out, float u, float v) {
            Direction.Axis axis = side.getAxis();
            if (!nearAnother(place(axis, out, u + 0.5f, v + 0.5f))) {
                wall(side, out, u, v, 0, 0, 1, 1);
                return;
            }
            float step = INSIDE * side.getAxisDirection().getStep();
            double[] across = cuts[axis == Direction.Axis.X ? 1 : 0], along = cuts[axis == Direction.Axis.Z ? 1 : 2];
            for (int i = 1; i < across.length; i++)
                for (int j = 1; j < along.length; j++) {
                    float a = (float) across[i - 1], b = (float) along[j - 1], toA = (float) across[i], toB = (float) along[j];
                    float midU = u + (a + toA) / 2, midV = v + (b + toB) / 2;
                    if (isOutside(place(axis, out + step, midU, midV), place(axis, out - step, midU, midV)))
                        wall(side, out, u, v, a, b, toA, toB);
                }
        }

        private boolean nearAnother(Vec3 at) {
            for (List<Dome> others : List.of(shape.before, shape.after))
                for (Dome other : others)
                    if (at.distanceTo(other.middle()) < other.radius() + BLENDS + 1)
                        return true;
            return false;
        }

        /** Whether the wall between two places is one of the whole bubble that is not drawn yet. */
        private boolean isOutside(Vec3 over, Vec3 under) {
            for (Dome other : shape.before)
                if (other.holds(over.x, over.y, over.z) || other.holds(under.x, under.y, under.z))
                    return false;
            for (Dome other : shape.after)
                if (other.holds(over.x, over.y, over.z))
                    return false;
            return true;
        }

        private static Vec3 place(Direction.Axis axis, float out, float u, float v) {
            return switch (axis) {
                case X -> new Vec3(out, u, v);
                case Y -> new Vec3(u, out, v);
                case Z -> new Vec3(u, v, out);
            };
        }

        private void wall(Direction side, float out, float u, float v, float a, float b, float toA, float toB) {
            Direction.Axis axis = side.getAxis();
            Vec3 from = place(axis, out, u + a, v + b);
            Wall wall = new Wall(corner(from), corner(place(axis, out, u + toA, v + b)), corner(place(axis, out, u + toA, v + toB)),
                corner(place(axis, out, u + a, v + toB)), side, a, b, toA, toB);
            walls.computeIfAbsent(BlockPos.asLong(Mth.floor(from.x / PIECE), Mth.floor(from.y / PIECE), Mth.floor(from.z / PIECE)), key -> new ArrayList<>()).add(wall);
        }

        private Corner corner(Vec3 at) {
            long key = (long) Math.rint(at.x * 1024) & 0x1FFFFF | ((long) Math.rint(at.y * 1024) & 0x1FFFFF) << 21 | ((long) Math.rint(at.z * 1024) & 0x1FFFFF) << 42;
            Corner known = corners.get(key);
            if (known == null)
                corners.put(key, known = skin(at));
            return known;
        }

        private Corner skin(Vec3 at) {
            List<Film> films = new ArrayList<>(1);
            float nx = 0, ny = 0, nz = 0, whole = 0;
            for (Dome other : all) {
                float dx = (float) (at.x - other.middle().x), dy = (float) (at.y - other.middle().y), dz = (float) (at.z - other.middle().z);
                float far = Mth.sqrt(dx * dx + dy * dy + dz * dz), counts = 1 - Math.max(0, far - (float) other.radius()) / BLENDS;
                if (counts <= 0)
                    continue;
                counts *= counts;
                nx += counts * dx / far;
                ny += counts * dy / far;
                nz += counts * dz / far;
                films.add(new Film(counts, (float) Math.acos(Mth.clamp(dy / far, -1, 1)), (float) Mth.atan2(dz / far, dx / far)));
                whole += counts;
            }
            float length = Math.max(0.01f, Mth.sqrt(nx * nx + ny * ny + nz * nz)), sum = whole;
            return new Corner((float) at.x, (float) at.y, (float) at.z, nx / length, ny / length, nz / length,
                films.stream().map(film -> new Film(film.share / sum, film.pitch, film.yaw)).toArray(Film[]::new));
        }
    }
}
