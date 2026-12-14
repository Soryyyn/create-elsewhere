package io.github.soryyyn.elsewhere;

/** Flight times and Gloam costs. Fixed for now; meant to become a server config. */
public final class ElsewhereConfig {
    /**
     * For the client game tests ({@code -Dcreate_elsewhere.fastClock}): drones rest and fly between dimensions in a
     * fraction of the time. What players see of a flight (takeoff and landing) keeps its own speed.
     */
    public static final boolean FAST_CLOCK = Boolean.getBoolean("create_elsewhere.fastClock");
    /** A trip within one overworld-like dimension: this long at the least... */
    public static final int OVERWORLD_BASE_TICKS = 40;
    /** ...plus a second for every this many blocks (drones are slower than a train over long distances). */
    public static final int OVERWORLD_BLOCKS_PER_SECOND = 16;
    /** A trip between two overworld-like dimensions (from mods). */
    public static final int OTHER_DIMENSION_TICKS = FAST_CLOCK ? 200 : 600;
    /** Any trip into, out of or within the Nether. */
    public static final int NETHER_TICKS = FAST_CLOCK ? 200 : 600;
    /** Any trip into, out of or within the End. */
    public static final int END_TICKS = FAST_CLOCK ? 240 : 800;
    /** Gloam for a trip within one overworld-like dimension: this much per started this many blocks... */
    public static final int OVERWORLD_GLOAM_MB = 25;
    public static final int OVERWORLD_GLOAM_BLOCKS = 200;
    /** ...or, between dimensions, this much flat. */
    public static final int OTHER_DIMENSION_GLOAM_MB = 500;
    public static final int NETHER_GLOAM_MB = 500;
    public static final int END_GLOAM_MB = 500;
    /** Gloam for every item stack the drone carries, on top of the trip's. */
    public static final int GLOAM_PER_STACK_MB = 25;
    /**
     * How long a drone waits in front of a player for them to take the stack (right click, empty hand), before it puts
     * it in their inventory itself.
     */
    public static final int PLAYER_WAIT_TICKS = FAST_CLOCK ? 60 : 400;
    /** How long a drone rests in the port after coming home before it flies again. */
    public static final int REST_TICKS = FAST_CLOCK ? 20 : 200;

    private ElsewhereConfig() {
    }
}
