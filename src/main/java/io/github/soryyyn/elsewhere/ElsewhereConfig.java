package io.github.soryyyn.elsewhere;

/**
 * Numbers of the Cloning Chamber, the Block of Unstable Matter, the Charge and the rig. Fixed for now; meant to become a server config.
 */
public final class ElsewhereConfig {
    /** How long a Cloning Chamber grows a batch of copies, before it bubbles. */
    public static final int CHAMBER_BATCH_TICKS = 200;

    /** What is slower moves this fast through a Block of Unstable Matter, in blocks a tick: about a walk. */
    public static final double UNSTABLE_MATTER_BLOCK_MIN_SPEED = 0.2;

    /** How hard a Charge must pull to go off, in atm. */
    public static final float CHARGE_LEAST_ATM = 1;

    /** How many blocks away a Charge tears them loose: when it just pulls hard enough, and at -10 atm. */
    public static final float CHARGE_LEAST_REACH = 2, CHARGE_MOST_REACH = 6;

    /** How long a Charge trembles before it goes off: time to run. */
    public static final int CHARGE_FUSE_TICKS = 40;

    /** What a Charge hurts who is right at it, for each atm it pulls. */
    public static final float CHARGE_DAMAGE_AN_ATM = 2.5F;

    /** So many pieces of vacuum line hold in the void without a crystal rope. */
    public static final int LINE_HOLDS = 16;

    /** How long a piece of vacuum line creaks before the void caves it in. */
    public static final int LINE_CREAK_TICKS = 400;

    private ElsewhereConfig() {
    }
}
