package io.github.soryyyn.elsewhere;

/** Flight times, Gloam costs, Gloam Gullets and Gloam Siphons. Fixed for now; meant to become a server config. */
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
    /** Gloam an Abyssal Pulley draws from the void each second, turning at {@link #ABYSSAL_PULLEY_FULL_RPM}... */
    public static final int ABYSSAL_PULLEY_MB_PER_SECOND = 5;
    /** ...and less in proportion when slower. */
    public static final int ABYSSAL_PULLEY_FULL_RPM = 256;
    /** How much Gloam an Abyssal Pulley holds until a pump pulls it out. */
    public static final int ABYSSAL_PULLEY_TANK_MB = 1000;
    /** Gloam for every item stack the drone carries, on top of the trip's. */
    public static final int GLOAM_PER_STACK_MB = 25;
    /**
     * How long a drone waits in front of a player for them to take the stack (right click, empty hand), before it puts
     * it in their inventory itself.
     */
    public static final int PLAYER_WAIT_TICKS = FAST_CLOCK ? 80 : 400;
    /** How long a drone rests in the port after coming home before it flies again. */
    public static final int REST_TICKS = FAST_CLOCK ? 20 : 200;

    /** Time between two packages a Gloam Gullet sends, and while more than one waits. */
    public static final int GULLET_SEND_TICKS = 40, GULLET_SEND_MANY_TICKS = 10;
    /** How long a package takes into a gullet, and out of it. */
    public static final int GULLET_IN_TICKS = 36, GULLET_OUT_TICKS = 31;
    /** How far below a Gloam Gullet something can take the packages that fall out of it, in blocks. */
    public static final int GULLET_DROP_BLOCKS = 4;
    /** How long before a falling package hits the pool a Gloam Gullet takes it. */
    public static final int GULLET_CATCH_TICKS = 7;
    /** How long a Gloam Gullet waits for a receiver's chunk to load, and how long that chunk stays loaded. */
    public static final int GULLET_WAKE_TICKS = 100;

    /** Time between two tries of a Gloam Gullet that can't send. */
    public static final int GULLET_RETRY_TICKS = 10;
    /** How often a Gloam Gullet wakes a receiver that was full when it unloaded, to see whether it has room now. */
    public static final int GULLET_RETRY_FULL_TICKS = 600;

    /** How much liquid a Gloam Siphon holds, and how much of it a sender passes on each tick. */
    public static final int SIPHON_MB = 4000, SIPHON_MB_PER_TICK = 256;
    /** How far from a Gloam Siphon's exit something can take the liquid it pours out, in blocks. */
    public static final int SIPHON_POUR_BLOCKS = 4;
    /** Time between two tries of a Gloam Siphon whose liquid has to wait. */
    public static final int SIPHON_RETRY_TICKS = 10;

    /** How long a package a Gloam Gullet brought to a player floats before it goes into their inventory. */
    public static final int TETHER_WAIT_TICKS = 400;
    /** How many packages a player's pool holds at most, the floating one too; more wait in their Gloam Gullets. */
    public static final int TETHER_MAX_PACKAGES = 8;

    private ElsewhereConfig() {
    }
}
