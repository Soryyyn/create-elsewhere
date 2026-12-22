package io.github.soryyyn.elsewhere.depths.world;

import net.minecraft.util.Mth;

/** Noise that follows the place and a seed alone, from 0 to 1. */
final class Place {
    private Place() {
    }

    static double hash(int x, int y, int z, int seed) {
        int mixed = Mth.murmurHash3Mixer(x * 0x9E3779B1 ^ Mth.murmurHash3Mixer(y * 0x85EBCA6B ^ Mth.murmurHash3Mixer(z * 0xC2B2AE35 ^ seed)));
        return (mixed & 0xFFFFFF) / (double) 0x1000000;
    }

    static double smooth(double x, double y, double z, int seed) {
        int x0 = Mth.floor(x), y0 = Mth.floor(y), z0 = Mth.floor(z);
        double dx = Mth.smoothstep((float) (x - x0)), dy = Mth.smoothstep((float) (y - y0)), dz = Mth.smoothstep((float) (z - z0));
        return Mth.lerp3(dx, dy, dz, hash(x0, y0, z0, seed), hash(x0 + 1, y0, z0, seed), hash(x0, y0 + 1, z0, seed),
            hash(x0 + 1, y0 + 1, z0, seed), hash(x0, y0, z0 + 1, seed), hash(x0 + 1, y0, z0 + 1, seed),
            hash(x0, y0 + 1, z0 + 1, seed), hash(x0 + 1, y0 + 1, z0 + 1, seed));
    }
}
