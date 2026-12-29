package io.github.soryyyn.elsewhere.depths.pressure.station;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Where a train is on its way from one Unstable Station to another, and how many ticks that takes. */
public enum Step {
    LEAVES(120),
    /** Gone from here, and there its wagons and those who ride in them still load: this long at most. */
    BETWEEN(200), ARRIVES(110),
    /** It stands there, or it never left. */
    OVER(0);

    static final StreamCodec<ByteBuf, Step> CODEC = ByteBufCodecs.idMapper(id -> values()[Math.floorMod(id, values().length)], Step::ordinal);
    public final int ticks;

    Step(int ticks) {
        this.ticks = ticks;
    }
}
