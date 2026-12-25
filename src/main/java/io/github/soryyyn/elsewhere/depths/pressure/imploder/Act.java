package io.github.soryyyn.elsewhere.depths.pressure.imploder;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/**
 * What an Imploder does with a package, and at which tick it does what. The two ends count the same ticks: while the package comes apart
 * at the first, the doors of the second fall.
 */
public enum Act implements StringRepresentable {
    SENDS(17, 0), GETS(52, 10);

    public static final Codec<Act> CODEC = StringRepresentable.fromEnum(Act::values);
    /** The tick with which a package that has just stopped in the tunnel starts. */
    public static final int STARTS = 14;
    /** Ticks the doors take to fall and to rise, and to shake in between. */
    public static final int FALLS = 3, RISES = 5, PULLS = 34;

    /** When its doors start to fall and are shut, give twice, hold still, are sucked in, and open. */
    public final int falls, shut, knock1, knock2, still, implodes, opens;
    /** When what it holds goes on the belt, when the next package may come in, and when its glow is out. */
    public final int out, lets, ends;

    Act(int falls, int shows) {
        this.falls = falls;
        shut = falls + FALLS;
        knock1 = shut + PULLS / 3;
        knock2 = shut + PULLS * 2 / 3;
        still = shut + PULLS - 4;
        implodes = shut + PULLS;
        opens = implodes + 6;
        out = opens + shows;
        lets = opens + RISES;
        ends = implodes + 18;
    }

    /** How hard its doors shake: from 0 as they shut to 1 as they hold still, and not at all before and after. */
    public float strain(int tick) {
        return tick < shut || tick >= still ? 0 : (tick - shut + 1F) / (still - shut);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
