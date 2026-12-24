package io.github.soryyyn.elsewhere.depths.pressure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * The frost on a vacuum line or pump, from none (0) to iced over (4): the more pressure it moves, the thicker. It grows
 * and melts one level at a time, a second each.
 */
public final class Frost {
    public static final int THICKEST = 4;
    public static final IntegerProperty LEVEL = IntegerProperty.create("frost", 0, THICKEST);
    /** Ticks a level takes to grow or melt. */
    public static final int STEP = 20;
    /** The atm a minute each level needs: a pump alone reaches them at up to 51, at 64, at 128 and at 256 RPM. */
    private static final float[] NEEDS = {0, 0.1F, 8, 16, 32};
    /** A level only melts below this part of what it needs, so a flow that wavers leaves the frost alone. */
    private static final float KEEPS = 0.7F;

    private Frost() {
    }

    /** The level a step later, while so many atm a minute go through. */
    public static int next(int level, float perMinute) {
        if (level < THICKEST && perMinute >= NEEDS[level + 1])
            return level + 1;
        return level > 0 && perMinute < NEEDS[level] * KEEPS ? level - 1 : level;
    }

    /** Snow and cold mist that sink off it, more the thicker the frost. */
    public static void drift(BlockState state, Level level, BlockPos pos, RandomSource random) {
        int frost = state.getValue(LEVEL);
        if (random.nextInt(12) < frost)
            level.addParticle(ParticleTypes.SNOWFLAKE, pos.getX() + 0.25 + random.nextDouble() * 0.5, pos.getY() + 0.2,
                pos.getZ() + 0.25 + random.nextDouble() * 0.5, 0, -0.01, 0);
        if (random.nextInt(24) < frost) {
            // The game's cloud goes through blocks, and is black inside one
            boolean floor = !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty();
            level.addParticle(ParticleTypes.CLOUD, pos.getX() + 0.35 + random.nextDouble() * 0.3, pos.getY() + 0.3,
                pos.getZ() + 0.35 + random.nextDouble() * 0.3, 0, floor ? -0.004 : -0.04, 0);
        }
    }
}
