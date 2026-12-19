package io.github.soryyyn.elsewhere.end.world;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.elsewhere.end.EndLand;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.feature.Feature;

/** What is left of smaller buildings: a broken wall, or a row of broken pillars. */
public class SmallRuinFeature extends DrawnFeature {
    public static final MapCodec<SmallRuinFeature> CODEC = MapCodec.unit(SmallRuinFeature::new);
    /** About how wide the pieces are that break off. */
    private static final int SHARD = 4;

    public SmallRuinFeature() {
        super(4);
    }

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    void draw(Blueprint plan, EndLand land) {
        if (plan.random.nextBoolean())
            wall(plan);
        else
            pillars(plan);
    }

    /** Two to five in a row: each broken somewhere, its drums rising off it. */
    private static void pillars(Blueprint plan) {
        RandomSource random = plan.random;
        int count = 2 + random.nextInt(4);
        for (int i = 0; i < count; i++) {
            int x = (i - count / 2) * 4, z = random.nextInt(3) - 1, stands = 2 + random.nextInt(8);
            plan.rootColumn(x, z, 5);
            plan.set(x, 1, z, plan.set.chiseled());
            for (int y = 2; y <= stands; y++)
                plan.set(x, y, z, plan.set.pillar());
            int y = stands + 1;
            for (int drum = random.nextInt(3); drum > 0; drum--) {
                y += 1 + random.nextInt(2);
                for (int high = 1 + random.nextInt(2); high > 0; high--)
                    plan.set(x, y++, z, plan.set.pillar());
            }
        }
    }

    private static void wall(Blueprint plan) {
        RandomSource random = plan.random;
        int half = 4 + random.nextInt(4), high = 6 + random.nextInt(4), stands = 2 + random.nextInt(3);
        double slope = (random.nextDouble() - 0.5) * 0.9;
        plan.paint(-half, 1, 0, half, high, 1, (x, y, z) -> {
            double aside = Math.abs(Math.floorMod(x + half, 5) - 2);
            if (y >= 2 && aside < 1.5 && y < 5.5 - aside * aside)
                return null;
            if (z == 1)
                return aside == 2 ? plan.set.pillar().defaultBlockState() : null;
            return y == high || y == 1 ? plan.set.stone().defaultBlockState() : plan.bricks();
        });
        for (int x = -half; x <= half; x++)
            plan.rootColumn(x, 0, 4);
        plan.fallUp((x, z) -> stands + 1.5 + slope * x, 0.15, SHARD);
    }
}
