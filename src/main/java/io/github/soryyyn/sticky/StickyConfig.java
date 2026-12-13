package io.github.soryyyn.sticky;

/** Flight times and wax costs. Fixed for now; meant to become a server config. */
public final class StickyConfig {
    /**
     * For the client game tests ({@code -Dcreate_sticky.fastClock}): drones rest and fly between dimensions in a
     * fraction of the time. What players see of a flight (takeoff and landing) keeps its own speed.
     */
    public static final boolean FAST_CLOCK = Boolean.getBoolean("create_sticky.fastClock");
    /** A trip within one overworld-like dimension: this long at the least... */
    public static final int OVERWORLD_BASE_TICKS = 40;
    /** ...plus a second for every this many blocks (drones are slower than a train over long distances). */
    public static final int OVERWORLD_BLOCKS_PER_SECOND = 16;
    /** A trip between two overworld-like dimensions (from mods): no module needed. */
    public static final int OTHER_DIMENSION_TICKS = FAST_CLOCK ? 200 : 600;
    /** Any trip into, out of or within the Nether. */
    public static final int NETHER_TICKS = FAST_CLOCK ? 200 : 600;
    /** Any trip into, out of or within the End. */
    public static final int END_TICKS = FAST_CLOCK ? 240 : 800;
    /** Wax for a trip within one overworld-like dimension: this much per started this many blocks... */
    public static final int OVERWORLD_WAX_MB = 25;
    public static final int OVERWORLD_WAX_BLOCKS = 200;
    /** ...or, between dimensions, this much flat. */
    public static final int OTHER_DIMENSION_WAX_MB = 500;
    public static final int NETHER_WAX_MB = 500;
    public static final int END_WAX_MB = 500;
    /** Wax for every item stack the drone carries, on top of the trip's. */
    public static final int WAX_PER_STACK_MB = 25;
    /**
     * How long a drone waits in front of a player for them to take the stack (right click, empty hand), before it puts
     * it in their inventory itself.
     */
    public static final int PLAYER_WAIT_TICKS = FAST_CLOCK ? 60 : 400;
    /** How long a drone rests in the port after coming home before it flies again. */
    public static final int REST_TICKS = FAST_CLOCK ? 20 : 200;

    /** The Squeezer's stress impact per RPM; all of it goes into its Slimeline network. */
    public static final double SQUEEZER_IMPACT = 8;
    /** What one block of a Slime Accumulator holds, in SU-ticks: 2048 SU for a minute. */
    public static final double ACCUMULATOR_BLOCK_CHARGE = 2048.0 * 60 * 20;
    /** What a Slime Accumulator gives at most, in SU, for every block of its floor (1x1, 2x2 or 3x3). */
    public static final double ACCUMULATOR_OUTPUT_PER_FLOOR_BLOCK = 2048;
    /** Run empty, it gives only what comes in until it is charged this far again. */
    public static final double ACCUMULATOR_RESTART_FRACTION = 0.05;
    /** The most one Ooze Engine gives, in SU; the engines on one accumulator share its output. */
    public static final double OOZE_ENGINE_MAX_SU = 8192;
    /** Mysterious Ooze a Slimeline hose takes to fill, per block of its length. */
    public static final int SLIMELINE_MB_PER_BLOCK = 25;
    /** What a Slimeline loses per {@link #SLIMELINE_LOSS_BLOCKS} blocks of hose (compounding). */
    public static final double SLIMELINE_LOSS = 0.01;
    public static final double SLIMELINE_LOSS_BLOCKS = 64;
    /** The longest hose between two Slimeline Pylons, in blocks. */
    public static final int SLIMELINE_MAX_SPAN = 32;
    /** Hoses on one Slimeline Pylon at most. */
    public static final int SLIMELINE_MAX_HOSES = 4;
    /** Blocks of hose one Slimeline item makes. */
    public static final int SLIMELINE_BLOCKS_PER_ITEM = 4;
    /** Mysterious Ooze a Squeezer holds to fill hoses with, in mB. */
    public static final int SQUEEZER_TANK_MB = 1000;
    /** A Squeezer starts filling a hose once this much ooze is in its tank (or what the hose still needs). */
    public static final int SQUEEZER_FILL_START_MB = 250;

    private StickyConfig() {
    }
}
