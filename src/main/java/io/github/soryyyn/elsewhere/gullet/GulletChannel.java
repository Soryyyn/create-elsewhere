package io.github.soryyyn.elsewhere.gullet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zurrtum.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;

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

    public GulletChannel {
        first = plain(first.getStack());
        last = plain(last.getStack());
    }

    /**
     * Only what a Frequency compares: the item and its dye. The whole stack could hold anything, up to more than the
     * game can send.
     */
    static Frequency plain(ItemStack stack) {
        if (stack.isEmpty())
            return Frequency.EMPTY;
        ItemStack plain = new ItemStack(stack.getItem());
        DyedItemColor dye = stack.get(DataComponents.DYED_COLOR);
        if (dye != null)
            plain.set(DataComponents.DYED_COLOR, dye);
        return Frequency.of(plain);
    }

    public boolean isEmpty() {
        return first.getStack().isEmpty() && last.getStack().isEmpty();
    }
}
