package io.github.soryyyn.elsewhere.depths.pressure.intake;

import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** One block of an Intake as its flaps, its dust and its sound need it, in the world or on a contraption. */
public interface Mouth {
    /** How hard it draws: as its vacuum is strong, as far as it is open. */
    float pulls();

    /** How many things this block has swallowed. */
    int gulps();

    /** Whether it is the one of its mouth that works for all of them. */
    boolean isLeader();

    /** Blocks that are one mouth with it. */
    int width();

    /** The air before it that it draws in, while it does. */
    @Nullable Draught draught();

    /** The middle of this block. */
    Vec3 centre();

    /** The middle of the whole mouth. */
    Vec3 middle();

    /** Which way it looks. */
    Vec3 way();

    boolean isGone();
}
