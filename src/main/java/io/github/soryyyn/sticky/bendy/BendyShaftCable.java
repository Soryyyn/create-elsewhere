package io.github.soryyyn.sticky.bendy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Where a Bendy Shaft's cable runs: it leaves each shaft end straight out along the shaft, then bends on the way between
 * them (a cubic curve). Drawn, it also sags a little under its own goo; how far it bends is measured without the sag,
 * so a straight run counts as straight. How far it may bend grows with its length: it is the bend per block of cable
 * that counts, so a long cable may turn round where a short one tears at a right angle.
 */
public record BendyShaftCable(Vec3 start, Vec3 out1, Vec3 out2, Vec3 end) {
    /** The longest cable, in blocks along it. */
    public static final double MAX_LENGTH = 8;
    /** How many blocks of cable one Bendy Shaft item makes. */
    public static final double BLOCKS_PER_ITEM = 2;
    /** Bent up to this many degrees per block of cable, it turns at any speed. */
    public static final float FREE_PER_BLOCK = 10;
    /** Up to this many per block it turns at up to 128 RPM. */
    public static final float FAST_PER_BLOCK = 20;
    /** Up to this many per block it turns at up to 64 RPM; bent tighter it tears as soon as it turns. */
    public static final float MAX_PER_BLOCK = 30;
    /** Degrees per block past each step that still count as that step, for ends a hair off. */
    private static final float GRACE = 1;
    private static final int SAMPLES = 64;

    /** The cable as drawn, sagging, from the end face {@code faceA} of the shaft at a to the face {@code faceB} at b. */
    public static BendyShaftCable between(BlockPos a, Direction faceA, BlockPos b, Direction faceB) {
        return curve(a, faceA, b, faceB, true);
    }

    /** The same cable without its sag: what its bend and length are measured on. */
    public static BendyShaftCable path(BlockPos a, Direction faceA, BlockPos b, Direction faceB) {
        return curve(a, faceA, b, faceB, false);
    }

    private static BendyShaftCable curve(BlockPos a, Direction faceA, BlockPos b, Direction faceB, boolean sags) {
        Vec3 start = Vec3.atCenterOf(a).add(unit(faceA).scale(0.5));
        Vec3 end = Vec3.atCenterOf(b).add(unit(faceB).scale(0.5));
        double apart = start.distanceTo(end);
        double reach = Mth.clamp(apart / 3, 0.5, 3);
        Vec3 sag = sags ? new Vec3(0, -Math.min(0.6, apart * 0.06), 0) : Vec3.ZERO;
        return new BendyShaftCable(start, start.add(unit(faceA).scale(reach)).add(sag),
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

    /** How many Bendy Shaft items a cable this long takes: one per 2 blocks, started ones counted. */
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
     * How a cable between these ends would fare: its length, how far it bends in all and per block of its length, and
     * the fastest it turns before it tears (0: it tears as soon as it turns).
     */
    public record Fit(double length, float bend, float bendPerBlock, int maxRpm) {
        public static Fit of(BlockPos a, Direction faceA, BlockPos b, Direction faceB) {
            BendyShaftCable path = path(a, faceA, b, faceB);
            double length = path.length();
            float bend = path.bend();
            float perBlock = length > 1e-6 ? (float) (bend / length) : 0;
            int maxRpm;
            if (perBlock <= FREE_PER_BLOCK + GRACE)
                maxRpm = 256;
            else if (perBlock <= FAST_PER_BLOCK + GRACE)
                maxRpm = 128;
            else if (perBlock <= MAX_PER_BLOCK + GRACE)
                maxRpm = 64;
            else
                maxRpm = 0;
            return new Fit(length, bend, perBlock, maxRpm);
        }

        public boolean tooLong() {
            return length > MAX_LENGTH + 1e-6;
        }

        public boolean tears() {
            return maxRpm == 0;
        }

        public int items() {
            return BendyShaftCable.items(length);
        }

        /** Its length to a tenth of a block, for messages. */
        public String lengthText() {
            return String.format(java.util.Locale.ROOT, "%.1f", length);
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
