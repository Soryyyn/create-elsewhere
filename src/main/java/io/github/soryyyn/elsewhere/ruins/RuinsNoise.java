package io.github.soryyyn.elsewhere.ruins;

import net.minecraft.util.Mth;

/** Noise that is the same in every world: what grows in the Ruins and its colours follow the place alone. */
public final class RuinsNoise {
    private RuinsNoise() {
    }

    /** 0 to 1, smooth between whole numbers. */
    public static double smooth(double x, double z, int seed) {
        int x0 = Mth.floor(x), z0 = Mth.floor(z);
        double dx = Mth.smoothstep((float) (x - x0)), dz = Mth.smoothstep((float) (z - z0));
        return Mth.lerp2(dx, dz, hash(x0, z0, seed), hash(x0 + 1, z0, seed), hash(x0, z0 + 1, seed),
            hash(x0 + 1, z0 + 1, seed));
    }

    /** 0 to 1, by itself at each place. */
    public static double hash(int x, int z, int seed) {
        int mixed = Mth.murmurHash3Mixer(x * 0x9E3779B1 ^ Mth.murmurHash3Mixer(z * 0x85EBCA6B ^ seed * 0xC2B2AE35));
        return (mixed & 0xFFFFFF) / (double) 0x1000000;
    }
}
