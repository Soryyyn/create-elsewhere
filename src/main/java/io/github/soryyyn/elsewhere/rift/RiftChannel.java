package io.github.soryyyn.elsewhere.rift;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zurrtum.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;

/** The two items in a Gloam Rift's frequency slots. Rifts with the same two, in the same order, are connected. */
public record RiftChannel(Frequency first, Frequency last) {
    public static final RiftChannel NONE = new RiftChannel(Frequency.EMPTY, Frequency.EMPTY);

    public static final Codec<RiftChannel> CODEC = RecordCodecBuilder.create(i -> i.group(
        Frequency.CODEC.fieldOf("first").forGetter(RiftChannel::first),
        Frequency.CODEC.fieldOf("last").forGetter(RiftChannel::last)
    ).apply(i, RiftChannel::new));

    public boolean isEmpty() {
        return first.getStack().isEmpty() && last.getStack().isEmpty();
    }
}
