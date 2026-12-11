package io.github.soryyyn.sticky.grease;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.sticky.registry.StickyParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Wax grease on a machine: it needs a quarter less stress until it has turned {@link #FULL} times. Fast machines eat
 * through it quicker, a stopped one keeps it. Applied with a Grease Syringe, by hand or by a Mechanical Arm.
 */
public final class Grease {
    /** Turns a fresh coat lasts. */
    public static final float FULL = 30_000;
    /** What a greased machine's stress is multiplied by. */
    public static final float STRESS_FACTOR = 0.75f;
    /** Below this much left (of a fresh coat) a Mechanical Arm greases a machine again; by hand, any worn one. */
    public static final float REGREASE_BELOW = 0.25f;
    /** The faces a glint can show on: the sides and the top (the bottom is rarely seen). */
    private static final Direction[] GLINT_FACES = {Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST,
        Direction.WEST};

    private Grease() {
    }

    public static float left(KineticBlockEntity machine) {
        return ((GreasedMachine) machine).create_sticky$grease();
    }

    public static boolean greased(KineticBlockEntity machine) {
        return left(machine) > 0;
    }

    /** How much of a fresh coat is left, 0..1. */
    public static float fraction(KineticBlockEntity machine) {
        return Math.clamp(left(machine) / FULL, 0, 1);
    }

    /** Only machines that use stress take grease (not shafts, cogs or generators). */
    public static boolean greasable(KineticBlockEntity machine) {
        return machine.calculateStressApplied() > 0;
    }

    /** Not worn at all since its last coat (a new one would be wasted). */
    public static boolean fresh(KineticBlockEntity machine) {
        return left(machine) >= FULL;
    }

    public static boolean wantsGrease(KineticBlockEntity machine) {
        return greasable(machine) && fraction(machine) < REGREASE_BELOW;
    }

    public static float stressFactor(KineticBlockEntity machine) {
        return greased(machine) ? STRESS_FACTOR : 1;
    }

    /** A fresh coat (server side): the network's stress drops right away. */
    public static void apply(KineticBlockEntity machine) {
        set(machine, FULL);
        if (machine.getLevel() instanceof ServerLevel level)
            coat(level, machine.getBlockPos());
    }

    /** A fresh coat twinkles all over: a few glints on every face that shows. */
    private static void coat(ServerLevel level, BlockPos pos) {
        RandomSource random = level.getRandom();
        for (Direction face : GLINT_FACES) {
            if (hidden(level, pos, face))
                continue;
            for (int i = 3 + random.nextInt(3); i > 0; i--) {
                Vec3 at = onFace(level, pos, face, random);
                level.sendParticles(StickyParticleTypes.GREASE_GLINT, at.x, at.y, at.z, 1, 0, 0, 0, 0);
            }
        }
    }

    /**
     * Where a glint shows on a greased machine: a random spot on one of its faces, on the machine's own shape (a
     * millstone's top is lower than a block's), or null if that face is against a solid block.
     */
    public static @Nullable Vec3 glintSpot(Level level, BlockPos pos, RandomSource random) {
        Direction face = GLINT_FACES[random.nextInt(GLINT_FACES.length)];
        return hidden(level, pos, face) ? null : onFace(level, pos, face, random);
    }

    private static boolean hidden(Level level, BlockPos pos, Direction face) {
        return level.getBlockState(pos.relative(face)).isSolidRender();
    }

    /**
     * A random spot just off {@code face} of the machine's shape: out by more than half a glint, so the whole star
     * shows instead of half of it sinking into the machine.
     */
    private static Vec3 onFace(Level level, BlockPos pos, Direction face, RandomSource random) {
        VoxelShape shape = level.getBlockState(pos).getShape(level, pos);
        AABB box = shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds();
        double x = spread(box.minX, box.maxX, random);
        double y = spread(box.minY, box.maxY, random);
        double z = spread(box.minZ, box.maxZ, random);
        double out = 0.12 + random.nextDouble() * 0.12;
        switch (face) {
            case UP -> y = box.maxY + out;
            case DOWN -> y = box.minY - out;
            case NORTH -> z = box.minZ - out;
            case SOUTH -> z = box.maxZ + out;
            case WEST -> x = box.minX - out;
            case EAST -> x = box.maxX + out;
        }
        return new Vec3(pos.getX() + x, pos.getY() + y, pos.getZ() + z);
    }

    /** Somewhere between {@code min} and {@code max}, kept off the edges. */
    private static double spread(double min, double max, RandomSource random) {
        double margin = Math.min(0.08, (max - min) / 4);
        return min + margin + random.nextDouble() * (max - min - 2 * margin);
    }

    private static void set(KineticBlockEntity machine, float turns) {
        ((GreasedMachine) machine).create_sticky$setGrease(turns);
        Level level = machine.getLevel();
        if (level == null || level.isClientSide())
            return;
        if (machine.hasNetwork())
            machine.getOrCreateNetwork().updateStress();
        machine.sendData();
        machine.setChanged();
    }

    /** Every tick, on both sides: wear the grease by the turns made; greased machines glint with wax. */
    public static void tick(KineticBlockEntity machine) {
        float left = left(machine);
        Level level = machine.getLevel();
        if (left <= 0 || level == null)
            return;
        float speed = Math.abs(machine.getSpeed());
        if (level.isClientSide()) {
            shine(level, machine.getBlockPos());
            if (speed > 0)
                ((GreasedMachine) machine).create_sticky$setGrease(Math.max(0, left - speed / 1200));
            return;
        }
        if (speed == 0)
            return;
        left -= speed / 1200; // RPM -> turns per tick
        if (left <= 0) {
            set(machine, 0);
            return;
        }
        ((GreasedMachine) machine).create_sticky$setGrease(left);
        long time = level.getGameTime();
        if (time % 200 == 0)
            machine.setChanged();
        if (time % 1200 == 0)
            machine.sendData();
    }

    /** Now and then a waxy glint twinkles on one of the machine's faces. */
    private static void shine(Level level, BlockPos pos) {
        RandomSource random = level.getRandom();
        if (random.nextFloat() > 0.03f)
            return;
        Vec3 at = glintSpot(level, pos, random);
        if (at != null)
            level.addParticle(StickyParticleTypes.GREASE_GLINT, at.x, at.y, at.z, 0, 0, 0);
    }
}
