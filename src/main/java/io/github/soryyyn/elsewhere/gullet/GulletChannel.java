package io.github.soryyyn.elsewhere.gullet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zurrtum.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The two items in a Gloam Gullet's link slots. Gullets with the same two, in the same order, are linked. Those without
 * any find each other by address.
 */
public record GulletChannel(Frequency first, Frequency last) {
    public static final GulletChannel NONE = new GulletChannel(Frequency.EMPTY, Frequency.EMPTY);

    public static final Codec<GulletChannel> CODEC = RecordCodecBuilder.create(i -> i.group(
        Frequency.CODEC.fieldOf("first").forGetter(GulletChannel::first),
        Frequency.CODEC.fieldOf("last").forGetter(GulletChannel::last)
    ).apply(i, GulletChannel::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, GulletChannel> STREAM_CODEC =
        ByteBufCodecs.fromCodecWithRegistries(CODEC);

    public boolean isEmpty() {
        return first.getStack().isEmpty() && last.getStack().isEmpty();
    }
}
