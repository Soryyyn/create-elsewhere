package io.github.soryyyn.elsewhere;

/**
 * Numbers of the Cloning Chamber, the Abyssal Pulley, Gloam Gullets, Gloam Siphons, Gloam Funnels, the Gloam Tether
 * and the Block of Gloam. Fixed for now; meant to become a server config.
 */
public final class ElsewhereConfig {
    /** How long a Cloning Chamber grows a batch of copies, before it bubbles. */
    public static final int CHAMBER_BATCH_TICKS = 200;

    /** Gloam an Abyssal Pulley draws from the void each second, turning at {@link #ABYSSAL_PULLEY_FULL_RPM}... */
    public static final int ABYSSAL_PULLEY_MB_PER_SECOND = 5;
    /** ...and less in proportion when slower. */
    public static final int ABYSSAL_PULLEY_FULL_RPM = 256;
    /** How much Gloam an Abyssal Pulley holds until a pump pulls it out. */
    public static final int ABYSSAL_PULLEY_TANK_MB = 1000;

    /** Time between two packages a Gloam Gullet sends, and while more than one waits. */
    public static final int GULLET_SEND_TICKS = 40, GULLET_SEND_MANY_TICKS = 10;
    /** How long a package takes into a gullet, and out of it. */
    public static final int GULLET_IN_TICKS = 36, GULLET_OUT_TICKS = 31;
    /** How far below a Gloam Gullet something can take the packages that fall out of it, in blocks. */
    public static final int GULLET_DROP_BLOCKS = 4;
    /** How long before a falling package hits the pool a Gloam Gullet takes it. */
    public static final int GULLET_CATCH_TICKS = 7;
    /** Time between two tries of a Gloam Gullet that can't send. */
    public static final int GULLET_RETRY_TICKS = 10;

    /** How much liquid a Gloam Siphon holds, and how much of it a sender passes on each tick. */
    public static final int SIPHON_MB = 4000, SIPHON_MB_PER_TICK = 256;
    /** How far from a Gloam Siphon's spout something can take the liquid it pours out, in blocks. */
    public static final int SIPHON_POUR_BLOCKS = 4;
    /** Time between two tries of a Gloam Siphon whose liquid has to wait. */
    public static final int SIPHON_RETRY_TICKS = 10;

    /** How far apart two linked Gloam Funnels can be, in blocks. */
    public static final int FUNNEL_REACH = 32;
    /** Time between two stacks a Gloam Funnel sends. */
    public static final int FUNNEL_SEND_TICKS = 20;

    /** How long a package a Gloam Gullet brought to a player floats before it goes into their inventory. */
    public static final int TETHER_WAIT_TICKS = 400;
    /** How many packages a player's pool holds at most, the floating one too; more wait in their Gloam Gullets. */
    public static final int TETHER_MAX_PACKAGES = 8;

    /** What is slower moves this fast through a Block of Gloam, in blocks a tick: about a walk. */
    public static final double GLOAM_BLOCK_MIN_SPEED = 0.2;

    private ElsewhereConfig() {
    }
}
