package io.github.soryyyn.sticky.grease;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.sticky.registry.StickyParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Wax grease on a machine: it needs a quarter less stress until it has turned {@link #FULL} times. Fast machines eat
 * through it quicker, a stopped one keeps it. Applied with a Grease Syringe, by hand or by a Mechanical Arm.
 */
public final class Grease {
    /** Turns a fresh coat lasts. */
    public static final float FULL = 10_000;
    /** What a greased machine's stress is multiplied by. */
    public static final float STRESS_FACTOR = 0.75f;
    /** Below this much left (of a fresh coat) a machine takes new grease. */
    public static final float REGREASE_BELOW = 0.25f;
    /** The wax palette (palettes/molten_wax.gpl), dark to light: grease glints pick one of these at random. */
    public static final int[] WAX_PALETTE = {0xC5B481, 0xD9C68E, 0xEFDA9C, 0xF0DDA9, 0xF1E0B5, 0xF2E5CE, 0xF4EAE7,
        0xF5EFFF};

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

    /** Glints of wax on every face of a freshly greased machine, as a honeycomb's waxing shows. */
    private static void coat(ServerLevel level, BlockPos pos) {
        RandomSource random = level.getRandom();
        for (Direction face : Direction.values()) {
            Vec3 at = Vec3.atCenterOf(pos).relative(face, 0.55);
            Direction.Axis axis = face.getAxis();
            level.sendParticles(StickyParticleTypes.GREASE_GLINT, at.x, at.y, at.z, 3 + random.nextInt(3),
                axis == Direction.Axis.X ? 0 : 0.25, axis == Direction.Axis.Y ? 0 : 0.25,
                axis == Direction.Axis.Z ? 0 : 0.25, 0);
        }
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

    /** Now and then a waxy glint somewhere on the machine. */
    private static void shine(Level level, BlockPos pos) {
        RandomSource random = level.getRandom();
        if (random.nextFloat() > 0.03f)
            return;
        level.addParticle(StickyParticleTypes.GREASE_GLINT, pos.getX() - 0.05 + random.nextDouble() * 1.1,
            pos.getY() - 0.05 + random.nextDouble() * 1.1, pos.getZ() - 0.05 + random.nextDouble() * 1.1, 0, 0, 0);
    }
}
