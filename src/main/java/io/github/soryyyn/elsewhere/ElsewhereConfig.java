package io.github.soryyyn.elsewhere;

/**
 * Numbers of the Cloning Chamber and the Block of Unstable Matter. Fixed for now; meant to become a server config.
 */
public final class ElsewhereConfig {
    /** How long a Cloning Chamber grows a batch of copies, before it bubbles. */
    public static final int CHAMBER_BATCH_TICKS = 200;

    /** What is slower moves this fast through a Block of Unstable Matter, in blocks a tick: about a walk. */
    public static final double UNSTABLE_MATTER_BLOCK_MIN_SPEED = 0.2;

    private ElsewhereConfig() {
    }
}
