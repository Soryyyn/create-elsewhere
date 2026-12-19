package io.github.soryyyn.elsewhere.end.world;

import net.minecraft.util.Mth;

/** Noise that follows the place and a seed alone. */
public final class PlaceNoise {
    private PlaceNoise() {
    }

    /** 0 to 1, smooth between whole numbers. */
    static double smooth(double x, double z, int seed) {
        int x0 = Mth.floor(x), z0 = Mth.floor(z);
        double dx = Mth.smoothstep((float) (x - x0)), dz = Mth.smoothstep((float) (z - z0));
        return Mth.lerp2(dx, dz, hash(x0, z0, seed), hash(x0 + 1, z0, seed), hash(x0, z0 + 1, seed),
            hash(x0 + 1, z0 + 1, seed));
    }

    /**
     * 0 to 1, the same in all of a cell. There is one point in each square between whole numbers, and a cell is all that is
     * nearest to one.
     */
    public static double nearest(double x, double z, int seed) {
        int x0 = Mth.floor(x), z0 = Mth.floor(z);
        double least = Double.MAX_VALUE, cell = 0;
        for (int cx = x0 - 1; cx <= x0 + 1; cx++)
            for (int cz = z0 - 1; cz <= z0 + 1; cz++) {
                double far = Math.hypot(cx + hash(cx, cz, seed) - x, cz + hash(cx, cz, seed + 1) - z);
                if (far < least) {
                    least = far;
                    cell = hash(cx, cz, seed + 2);
                }
            }
        return cell;
    }

    /** 0 to 1, by itself at each place. */
    static double hash(int x, int z, int seed) {
        int mixed = Mth.murmurHash3Mixer(x * 0x9E3779B1 ^ Mth.murmurHash3Mixer(z * 0x85EBCA6B ^ seed * 0xC2B2AE35));
        return (mixed & 0xFFFFFF) / (double) 0x1000000;
    }
}
