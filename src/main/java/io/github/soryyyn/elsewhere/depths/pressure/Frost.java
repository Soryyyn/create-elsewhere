package io.github.soryyyn.elsewhere.depths.pressure;

import io.github.soryyyn.elsewhere.depths.DepthsParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The frost on a vacuum line and on what sits in one, from none (0) to iced over (4): the stronger the vacuum in it, the thicker, whether
 * that moves or not. It grows and melts one level at a time.
 */
public final class Frost {
    public static final int THICKEST = 4;
    public static final IntegerProperty LEVEL = IntegerProperty.create("frost", 0, THICKEST);
    /** Ticks a level takes to grow. */
    public static final int STEP = 20;
    /** How many times as long it takes to melt, so a line keeps most of it while the canister at its end is swapped. */
    private static final int MELTS = 3;
    /** A block sheds a flake about every so many looks of the game at it, for each level of frost. */
    private static final int FLAKES = 20;
    /** How far off the block a flake starts. */
    private static final double CLEAR = 0.05;

    private Frost() {
    }

    /** The level that vacuum of that strength gets to: 1 and 2 leave it bare, and from there on every two are a level. */
    public static int of(int strength) {
        return (strength - 1) / 2;
    }

    /** Every {@link #STEP}: lets the frost there grow or melt towards what vacuum of that strength gets to. */
    static void settle(Level level, BlockPos pos, int strength) {
        BlockState state = level.getBlockState(pos);
        int frost = state.getValue(LEVEL), most = of(strength), next = frost;
        if (frost < most)
            next++;
        else if (frost > most && level.getGameTime() / STEP % MELTS == 0)
            next--;
        if (next != frost)
            level.setBlock(pos, state.setValue(LEVEL, next), Block.UPDATE_CLIENTS);
    }

    /** Snow that sinks off it, more the thicker the frost. */
    public static void drift(BlockState state, Level level, BlockPos pos, RandomSource random) {
        drift(state, level, pos, Direction.from2DDataValue(random.nextInt(4)), state.getValue(LEVEL), random);
    }

    /** The same off one side of it, for so much frost. */
    public static void drift(BlockState state, Level level, BlockPos pos, Direction side, int frost, RandomSource random) {
        if (random.nextInt(FLAKES) < frost)
            snow(state, level, pos, side, random);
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
