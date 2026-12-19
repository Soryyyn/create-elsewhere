package io.github.soryyyn.elsewhere;

/**
 * Numbers of the Cloning Chamber, the Abyssal Pulley, Gloam Gullets, Gloam Siphons, the Gloam Tether, the Block of
 * Gloam, the Upwell, the Gloamthorn, the
 * Cairn and the Unmaker. Fixed for now; meant to become a server config.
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

    /** How long a package a Gloam Gullet brought to a player floats before it goes into their inventory. */
    public static final int TETHER_WAIT_TICKS = 400;
    /** How many packages a player's pool holds at most, the floating one too; more wait in their Gloam Gullets. */
    public static final int TETHER_MAX_PACKAGES = 8;

    /** What is slower moves this fast through a Block of Gloam, in blocks a tick: about a walk. */
    public static final double GLOAM_BLOCK_MIN_SPEED = 0.2;

    /** How far an Upwell carries up, and how wide its current is from the middle, in blocks. */
    public static final int UPWELL_BLOCKS = 48;
    public static final double UPWELL_RADIUS = 1.25;
    /** How fast an Upwell carries up, and how fast who sneaks in it sinks, in blocks a tick. */
    public static final double UPWELL_SPEED = 0.6, UPWELL_SINK_SPEED = 0.35;

    /** How much Gloam a drop off a Gloamthorn is, and how many blocks up it goes. One falls about every 68 seconds. */
    public static final int GLOAMTHORN_MB = 10, GLOAMTHORN_BLOCKS = 8;

    /** A Cairn settles while a player closer than this many blocks looks at it, at most so many degrees past it... */
    public static final int CAIRN_LOOK_BLOCKS = 32, CAIRN_LOOK_DEGREES = 16;
    /** ...and stays so for this long after. */
    public static final int CAIRN_WARY_TICKS = 30;

    /** How long an Unmaker takes for an item, turning at {@link #UNMAKER_FULL_RPM}, and longer in proportion when slower. */
    public static final int UNMAKER_TICKS = 20, UNMAKER_FULL_RPM = 256;
    /** How much Gloam an Unmaker takes for an item, and how much it holds. */
    public static final int UNMAKER_MB = 50, UNMAKER_TANK_MB = 2000;
    /** Time between two tries of an Unmaker whose parts have nowhere to go. */
    public static final int UNMAKER_RETRY_TICKS = 10;

    private ElsewhereConfig() {
    }
}
