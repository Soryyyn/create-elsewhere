package io.github.soryyyn.sticky.coil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Where a Coil Shaft's cable runs: it leaves each shaft end straight out along the shaft, then bends on the way between
 * them (a cubic curve). Drawn, it also sags a little under its own goo; how far it bends and how tight it curves are
 * measured without the sag, so a straight run counts as straight.
 */
public record CoilShaftCable(Vec3 start, Vec3 out1, Vec3 out2, Vec3 end) {
    /** The longest cable, in blocks along it. */
    public static final double MAX_LENGTH = 8;
    /** How many blocks of cable one Coil Shaft item makes. */
    public static final double BLOCKS_PER_ITEM = 2;
    /** A curve tighter than this (its radius, in blocks) kinks: the cable tears as soon as it turns. */
    public static final double MIN_RADIUS = 1;
    /** The most it can bend in all, in degrees: more and it tears as soon as it turns. */
    public static final float MAX_BEND = 90;
    /** Degrees past each step that still count as that step, for ends a hair off. */
    private static final float GRACE = 5;
    private static final int SAMPLES = 64;

    /** The cable as drawn, sagging, from the end face {@code faceA} of the shaft at a to the face {@code faceB} at b. */
    public static CoilShaftCable between(BlockPos a, Direction faceA, BlockPos b, Direction faceB) {
        return curve(a, faceA, b, faceB, true);
    }

    /** The same cable without its sag: what its bend and length are measured on. */
    public static CoilShaftCable path(BlockPos a, Direction faceA, BlockPos b, Direction faceB) {
        return curve(a, faceA, b, faceB, false);
    }

    private static CoilShaftCable curve(BlockPos a, Direction faceA, BlockPos b, Direction faceB, boolean sags) {
        Vec3 start = Vec3.atCenterOf(a).add(unit(faceA).scale(0.5));
        Vec3 end = Vec3.atCenterOf(b).add(unit(faceB).scale(0.5));
        double apart = start.distanceTo(end);
        double reach = Mth.clamp(apart / 3, 0.5, 3);
        Vec3 sag = sags ? new Vec3(0, -Math.min(0.6, apart * 0.06), 0) : Vec3.ZERO;
        return new CoilShaftCable(start, start.add(unit(faceA).scale(reach)).add(sag),
            end.add(unit(faceB).scale(reach)).add(sag), end);
    }

    private static Vec3 unit(Direction direction) {
        return Vec3.atLowerCornerOf(direction.getUnitVec3i());
    }

    /** The point a fraction t (0 to 1) along the cable. */
    public Vec3 at(double t) {
        double u = 1 - t;
        return start.scale(u * u * u).add(out1.scale(3 * u * u * t)).add(out2.scale(3 * u * t * t))
            .add(end.scale(t * t * t));
    }

    /** Its length along the curve, in blocks. */
    public double length() {
        double length = 0;
        Vec3 last = start;
        for (int i = 1; i <= SAMPLES; i++) {
            Vec3 next = at(i / (double) SAMPLES);
            length += next.distanceTo(last);
            last = next;
        }
        return length;
    }

    /** How far it bends in all along its length, in degrees (an S-bend counts both of its bends). */
    public float bend() {
        double bend = 0;
        Vec3 before = at(1.0 / SAMPLES).subtract(start).normalize();
        for (int i = 1; i < SAMPLES; i++) {
            Vec3 next = at((i + 1) / (double) SAMPLES).subtract(at(i / (double) SAMPLES)).normalize();
            bend += Math.acos(Mth.clamp(before.dot(next), -1, 1));
            before = next;
        }
        return (float) Math.toDegrees(bend);
    }

    /** The radius of its tightest curve, in blocks (very large when straight). */
    public double tightestRadius() {
        double tightest = Double.MAX_VALUE;
        Vec3 last = start;
        Vec3 before = at(1.0 / SAMPLES).subtract(start);
        for (int i = 1; i < SAMPLES; i++) {
            Vec3 point = at(i / (double) SAMPLES);
            Vec3 next = at((i + 1) / (double) SAMPLES).subtract(point);
            double turn = Math.acos(Mth.clamp(before.normalize().dot(next.normalize()), -1, 1));
            double step = (before.length() + next.length()) / 2;
            if (turn > 1e-4)
                tightest = Math.min(tightest, step / turn);
            before = next;
            last = point;
        }
        return tightest;
    }

    /** How many Coil Shaft items a cable this long takes: one per 2 blocks, started ones counted. */
    public static int items(double length) {
        return Math.max(1, Mth.ceil(length / BLOCKS_PER_ITEM - 1e-6));
    }

    /** The first block in its way, if any, besides the two shafts it joins. */
    public @Nullable BlockPos blockedAt(BlockGetter level, BlockPos a, BlockPos b) {
        int samples = Math.max(8, Mth.ceil(length() * 4));
        for (int i = 1; i < samples; i++) {
            Vec3 point = at(i / (double) samples);
            BlockPos cell = BlockPos.containing(point);
            if (cell.equals(a) || cell.equals(b))
                continue;
            if (!level.getBlockState(cell).getCollisionShape(level, cell).isEmpty())
                return cell;
        }
        return null;
    }

    /**
     * How a cable between these ends would fare: its length, bend and tightest curve, and the fastest it turns before
     * it tears (0: it tears as soon as it turns).
     */
    public record Fit(double length, float bend, double radius, int maxRpm) {
        public static Fit of(BlockPos a, Direction faceA, BlockPos b, Direction faceB) {
            CoilShaftCable path = path(a, faceA, b, faceB);
            float bend = path.bend();
            double radius = path.tightestRadius();
            int maxRpm;
            if (radius < MIN_RADIUS || bend > MAX_BEND + GRACE)
                maxRpm = 0;
            else if (bend <= 30 + GRACE)
                maxRpm = 256;
            else if (bend <= 60 + GRACE)
                maxRpm = 128;
            else
                maxRpm = 64;
            return new Fit(path.length(), bend, radius, maxRpm);
        }

        public boolean tooLong() {
            return length > MAX_LENGTH + 1e-6;
        }

        public boolean kinked() {
            return radius < MIN_RADIUS;
        }

        public boolean tears() {
            return maxRpm == 0;
        }

        public int items() {
            return CoilShaftCable.items(length);
        }

        /** Whether turning this fast tears it. */
        public boolean tearsAt(float rpm) {
            return Math.abs(rpm) > maxRpm;
        }
    }

    /**
     * How fast the far shaft turns for each RPM of the near one, along their axes: shafts side by side or in line turn
     * the same way, and round a bend the cable carries the turning on as a shaft would.
     */
    public static float ratio(Direction faceA, Direction faceB) {
        if (faceA.getAxis() == faceB.getAxis())
            return 1;
        return -faceA.getAxisDirection().getStep() * faceB.getAxisDirection().getStep();
    }
}
