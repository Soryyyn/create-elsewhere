package io.github.soryyyn.elsewhere.depths.pressure;

import io.github.soryyyn.elsewhere.depths.DepthsParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The frost on a vacuum line or pump, from none (0) to iced over (4): the more pressure it moves, the thicker. It grows
 * and melts one level at a time, a second each.
 */
public final class Frost {
    public static final int THICKEST = 4;
    public static final IntegerProperty LEVEL = IntegerProperty.create("frost", 0, THICKEST);
    /** Ticks a level takes to grow or melt. */
    public static final int STEP = 20;
    /** The VU a minute each level needs: a pump alone reaches them at up to 51, at 64, at 128 and at 256 RPM. */
    private static final float[] NEEDS = {0, 0.1F, 8, 16, 32};
    /** A level only melts below this part of what it needs, so a flow that wavers leaves the frost alone. */
    private static final float KEEPS = 0.7F;
    /** A block sheds a flake about every so many looks of the game at it, for each level of frost. */
    private static final int FLAKES = 8;
    /** How far off the block a flake starts. */
    private static final double CLEAR = 0.05;

    private Frost() {
    }

    /** The level a step later, while so many VU a minute go through. */
    public static int next(int level, float perMinute) {
        if (level < THICKEST && perMinute >= NEEDS[level + 1])
            return level + 1;
        return level > 0 && perMinute < NEEDS[level] * KEEPS ? level - 1 : level;
    }

    /** Snow and cold mist that sink off it, more the thicker the frost. */
    public static void drift(BlockState state, Level level, BlockPos pos, RandomSource random) {
        drift(state, level, pos, Direction.from2DDataValue(random.nextInt(4)), state.getValue(LEVEL), random);
    }

    /** The same off one side of it, for so much frost. */
    public static void drift(BlockState state, Level level, BlockPos pos, Direction side, int frost, RandomSource random) {
        if (random.nextInt(FLAKES) < frost)
            snow(state, level, pos, side, random);
        if (random.nextInt(24) < frost) {
            // The game's cloud goes through blocks, and is black inside one
            boolean floor = !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty();
            level.addParticle(ParticleTypes.CLOUD, pos.getX() + 0.35 + random.nextDouble() * 0.3, pos.getY() + 0.3,
                pos.getZ() + 0.35 + random.nextDouble() * 0.3, 0, floor ? -0.004 : -0.04, 0);
        }
    }

    /** A flake that comes off that side of it. */
    private static void snow(BlockState state, Level level, BlockPos pos, Direction side, RandomSource random) {
        AABB shape = state.getShape(level, pos).bounds();
        Vec3 off = new Vec3(Mth.lerp(random.nextDouble(), shape.minX, shape.maxX), Mth.lerp(random.nextDouble(), shape.minY, shape.maxY),
            Mth.lerp(random.nextDouble(), shape.minZ, shape.maxZ));
        double face = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? shape.max(side.getAxis()) + CLEAR : shape.min(side.getAxis()) - CLEAR;
        Vec3 at = Vec3.atLowerCornerOf(pos).add(off.with(side.getAxis(), face));
        BlockPos beside = BlockPos.containing(at);
        if (!level.getBlockState(beside).isCollisionShapeFullBlock(level, beside))
            level.addParticle(DepthsParticles.SNOW, at.x, at.y, at.z, 0, 0, 0);
    }
}
