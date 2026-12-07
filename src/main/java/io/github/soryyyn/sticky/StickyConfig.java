package io.github.soryyyn.sticky;

/** Flight times and honey costs. Fixed for now; meant to become a server config. */
public final class StickyConfig {
    /** A trip within one overworld-like dimension: this long at the least... */
    public static final int OVERWORLD_BASE_TICKS = 40;
    /** ...plus a second for every this many blocks... */
    public static final int OVERWORLD_BLOCKS_PER_SECOND = 200;
    /** ...but never longer than this; also the time between two such dimensions. */
    public static final int OVERWORLD_MAX_TICKS = 200;
    /** Any trip into, out of or within the Nether. */
    public static final int NETHER_TICKS = 300;
    /** Any trip into, out of or within the End. */
    public static final int END_TICKS = 400;
    public static final int OVERWORLD_HONEY_MB = 50;
    public static final int NETHER_HONEY_MB = 250;
    public static final int END_HONEY_MB = 250;
    /** Most item stacks a bee carries in one package; larger packages are split. */
    public static final int STACKS_PER_BEE = 4;

    private StickyConfig() {
    }
}
