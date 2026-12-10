package io.github.soryyyn.sticky.coil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Where a Coil Shaft's cable hangs: it leaves each shaft end straight out along the shaft, then bends and sags a little
 * on the way between them (a cubic curve). Used to place it, check for blocks in the way, and draw it.
 */
public record CoilShaftCable(Vec3 start, Vec3 out1, Vec3 out2, Vec3 end) {
    /** The farthest apart two shaft ends can be, in blocks. */
    public static final double MAX_LENGTH = 16;
    /** How many blocks of cable one Coil Shaft item makes. */
    public static final double BLOCKS_PER_ITEM = 4;

    /** The cable from the end face {@code faceA} of the shaft at a to the end face {@code faceB} of the shaft at b. */
    public static CoilShaftCable between(BlockPos a, Direction faceA, BlockPos b, Direction faceB) {
        Vec3 start = Vec3.atCenterOf(a).add(unit(faceA).scale(0.5));
        Vec3 end = Vec3.atCenterOf(b).add(unit(faceB).scale(0.5));
        double apart = start.distanceTo(end);
        double reach = Mth.clamp(apart / 3, 0.5, 3);
        Vec3 sag = new Vec3(0, -Math.min(1.5, apart * 0.1), 0);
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
        for (int i = 1; i <= 32; i++) {
            Vec3 next = at(i / 32.0);
            length += next.distanceTo(last);
            last = next;
        }
        return length;
    }

    /** How many Coil Shaft items it takes: one per 4 blocks, started ones counted. */
    public int items() {
        return Math.max(1, Mth.ceil(length() / BLOCKS_PER_ITEM - 1e-6));
    }

    /** Whether its ends are close enough. */
    public boolean inReach() {
        return start.distanceTo(end) <= MAX_LENGTH;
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
     * How fast the far shaft turns for each RPM of the near one, along their axes: the cable carries its twist round
     * any bend, so looking along the cable both ends turn the same way.
     */
    public static float ratio(Direction faceA, Direction faceB) {
        return -faceA.getAxisDirection().getStep() * faceB.getAxisDirection().getStep();
    }
}
