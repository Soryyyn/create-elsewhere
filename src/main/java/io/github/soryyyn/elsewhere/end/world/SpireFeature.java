package io.github.soryyyn.elsewhere.end.world;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.elsewhere.end.EndLand;
import io.github.soryyyn.elsewhere.registry.EndBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;

/** A spike of stone that leans and ends in a point, with smaller ones round its foot. Glowing drops rise off its tip,
 * and Gloamthorns stand on it. */
public class SpireFeature extends DrawnFeature {
    public static final MapCodec<SpireFeature> CODEC = MapCodec.unit(SpireFeature::new);

    public SpireFeature() {
        super(5);
    }

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    void draw(Blueprint plan, EndLand land) {
        RandomSource random = plan.random;
        int high = random.nextInt(4) == 0 ? 22 + random.nextInt(13) : 9 + random.nextInt(9);
        spike(plan, 0, 0, high, 0.1 + random.nextDouble() * 0.22);
        for (int small = random.nextInt(4); small > 0; small--) {
            double turn = random.nextDouble() * Mth.TWO_PI, far = 2.5 + high / 8.0 + random.nextDouble() * 2;
            spike(plan, (int) Math.round(Math.cos(turn) * far), (int) Math.round(Math.sin(turn) * far), 3 + random.nextInt(5), 0.1);
        }
        List<BlockPos> ledges = plan.tops(plan.set.stone());
        for (int thorns = 1 + random.nextInt(2 + high / 10); thorns > 0 && !ledges.isEmpty(); thorns--) {
            BlockPos ledge = ledges.remove(random.nextInt(ledges.size()));
            plan.set(ledge.getX(), ledge.getY() + 1, ledge.getZ(), EndBlocks.GLOAMTHORN);
        }
    }

    /** It leans towards x, more the higher up. */
    private static void spike(Blueprint plan, int footX, int footZ, int high, double lean) {
        RandomSource random = plan.random;
        double wide = 0.9 + high / 8.0;
        int seed = random.nextInt();
        for (int y = 1; y <= high; y++) {
            double up = (double) y / high, radius = wide * Math.pow(1 - up, 0.85) + 0.35;
            ball(plan, plan.set.stone(), footX + lean * high * up * up, y, footZ, radius, 0, seed);
        }
        int foot = (int) Math.ceil(wide);
        for (int x = -foot; x <= foot; x++)
            for (int z = -foot; z <= foot; z++)
                if (Math.hypot(x, z) <= wide)
                    plan.rootColumn(footX + x, footZ + z, 8);
        double y = high + 2;
        for (double drop = Math.min(1.6, high / 12.0); drop > 0.3; drop *= 0.62) {
            y += drop + 1;
            ball(plan, plan.set.bloom(), footX + lean * high * Mth.square(y / high), y, footZ, drop, (int) drop, seed);
            y += drop + 1 + random.nextInt(2);
        }
    }

    /** A slice of one, or all of it if it is some blocks high. */
    private static void ball(Blueprint plan, Block block, double midX, double midY, int midZ, double radius, int high,
        int seed) {
        int x0 = Mth.floor(midX - radius - 1), x1 = Mth.ceil(midX + radius + 1), y0 = (int) Math.round(midY), out = Mth.ceil(radius + 1);
        plan.paint(x0, y0 - high, midZ - out, x1, y0 + high, midZ + out, (x, y, z) -> {
            double ragged = (PlaceNoise.hash(x * 31 + y, z, seed) - 0.5) * 0.5;
            return Mth.length(x - midX, y - y0, z - midZ) <= radius + ragged ? block.defaultBlockState() : null;
        });
    }
}
