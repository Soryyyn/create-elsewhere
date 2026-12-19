package io.github.soryyyn.elsewhere.end.world;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.elsewhere.end.EndLand;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Columns of stone next to each other, higher towards their middle. Some have risen out of their place and float
 * over the light that lifts them. */
public class StepsFeature extends DrawnFeature {
    public static final MapCodec<StepsFeature> CODEC = MapCodec.unit(StepsFeature::new);
    /** How wide a column is. */
    private static final double WIDE = 2.6;

    public StepsFeature() {
        super(4);
    }

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    void draw(Blueprint plan, EndLand land) {
        RandomSource random = plan.random;
        int radius = 5 + random.nextInt(7), seed = random.nextInt();
        double high = radius * (0.7 + random.nextDouble() * 0.9);
        for (int x = -radius; x <= radius; x++)
            for (int z = -radius; z <= radius; z++) {
                double column = PlaceNoise.nearest(x / WIDE, z / WIDE, seed);
                double in = 1 - Math.hypot(x, z) / (radius + 0.5) + (column - 0.5) * 0.35;
                int top = Mth.ceil(in * high);
                if (top < 1)
                    continue;
                boolean floats = top > 3 && column * 10 % 1 < 0.14;
                int risen = floats ? 3 + (int) (column * 100 % 4) : 0, from = floats ? top / 2 : 1;
                if (floats)
                    plan.paint(x, 1, z, x, from - 1, z,
                        (px, py, pz) -> (py < from - 1 ? plan.set.pillar() : plan.set.bloom()).defaultBlockState());
                plan.paint(x, from + risen, z, x, top + risen, z, (px, py, pz) -> (py < top + risen || column * 1000 % 1 < 0.5
                    ? plan.set.pillar() : plan.set.turf()).defaultBlockState());
                plan.rootColumn(x, z, 6);
            }
    }
}
