package io.github.soryyyn.elsewhere;

/**
 * Numbers of the Cloning Chamber, the rig and the Potion of Void Resistance. Fixed for now; meant to become a server config.
 */
public final class ElsewhereConfig {
    /** How long a Cloning Chamber grows a batch of copies, before it bubbles. */
    public static final int CHAMBER_BATCH_TICKS = 200;

    /** So many pieces of vacuum line hold in the void without a cable. */
    public static final int LINE_HOLDS = 16;

    /** So many pieces of vacuum line one cable runs along. */
    public static final int CABLE_SPANS = 16;

    /** How long a piece of vacuum line creaks before the void caves it in. */
    public static final int LINE_CREAK_TICKS = 400;

    /** How long a Potion of Void Resistance lasts out of the void, and the one made longer with redstone. */
    public static final int VOID_RESISTANCE_TICKS = 8 * 60 * 20, LONG_VOID_RESISTANCE_TICKS = 16 * 60 * 20;

    /** How long it creaks in the void before Void Resistance is over. */
    public static final int VOID_RESISTANCE_CREAK_TICKS = 200;

    private ElsewhereConfig() {
    }
}
