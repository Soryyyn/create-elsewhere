package io.github.soryyyn.elsewhere;

/**
 * Numbers of the Cloning Chamber, Bulk Destabilizing, the rig and the Potion of Void Resistance. Fixed for now; meant to become a server config.
 */
public final class ElsewhereConfig {
    /** How long a Cloning Chamber grows a batch of copies, before it bubbles. */
    public static final int CHAMBER_BATCH_TICKS = 200;

    /** How long an item that Bulk Destabilizing changed falls upward, and how hard, next to falling down. */
    public static final int DESTABILIZED_RISE_TICKS = 60;
    public static final double DESTABILIZED_LIFT = 0.25;

    /** How long a silverfish is in the stream until it is an endermite. */
    public static final int SILVERFISH_CHANGE_TICKS = 100;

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
