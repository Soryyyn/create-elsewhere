package io.github.soryyyn.sticky;

/** Flight times and honey costs. Fixed for now; meant to become a server config. */
public final class StickyConfig {
    /** A trip within one overworld-like dimension: this long at the least... */
    public static final int OVERWORLD_BASE_TICKS = 40;
    /** ...plus a second for every this many blocks (bees are slower than a train over long distances). */
    public static final int OVERWORLD_BLOCKS_PER_SECOND = 16;
    /** A trip between two overworld-like dimensions (from mods), any bee. */
    public static final int OTHER_DIMENSION_TICKS = 600;
    /** Any trip into, out of or within the Nether. */
    public static final int NETHER_TICKS = 600;
    /** Any trip into, out of or within the End. */
    public static final int END_TICKS = 800;
    /** Honey for a trip within one overworld-like dimension: this much per started this many blocks... */
    public static final int OVERWORLD_HONEY_MB = 25;
    public static final int OVERWORLD_HONEY_BLOCKS = 200;
    /** ...or, between dimensions, this much flat. */
    public static final int OTHER_DIMENSION_HONEY_MB = 500;
    public static final int NETHER_HONEY_MB = 500;
    public static final int END_HONEY_MB = 500;
    /** Honey for every item stack the bee carries, on top of the trip's. */
    public static final int HONEY_PER_STACK_MB = 25;
    /** Most item stacks a bee carries in one package; larger packages are split. */
    public static final int STACKS_PER_BEE = 2;
    /** How long a bee rests in the hive after coming home before it flies again. */
    public static final int REST_TICKS = 200;

    private StickyConfig() {
    }
}
