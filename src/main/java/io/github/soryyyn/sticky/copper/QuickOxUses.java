package io.github.soryyyn.sticky.copper;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The sprays left in a Quick Ox, and how many it held when filled: 50 from Swiftness, 75 from strong Swiftness, 100
 * from long Swiftness (the filling recipes set it).
 */
public record QuickOxUses(int left, int full) {
    public static final QuickOxUses SWIFTNESS = new QuickOxUses(50, 50);

    public static final Codec<QuickOxUses> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.intRange(0, 1000).fieldOf("left").forGetter(QuickOxUses::left),
        Codec.intRange(1, 1000).fieldOf("full").forGetter(QuickOxUses::full)
    ).apply(i, QuickOxUses::new));
    public static final StreamCodec<ByteBuf, QuickOxUses> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, QuickOxUses::left,
        ByteBufCodecs.VAR_INT, QuickOxUses::full,
        QuickOxUses::new);

    /** One spray less. */
    public QuickOxUses spray() {
        return new QuickOxUses(left - 1, full);
    }
}
