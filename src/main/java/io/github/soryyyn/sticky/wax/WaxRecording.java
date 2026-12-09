package io.github.soryyyn.sticky.wax;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zurrtum.create.catnip.data.Couple;
import com.zurrtum.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What a Wax Cylinder holds: the Linked Controller's six buttons (a Redstone Link frequency pair each) and when each
 * was held, as changes over time. {@code mask} bit {@code b} is button {@code b} held; {@code length} is the loop's
 * length in ticks (the pause before stopping included).
 */
public record WaxRecording(List<Frequency> frequencies, List<Change> changes, int length) {
    public static final int BUTTONS = 6;
    /** Five minutes. */
    public static final int MAX_LENGTH = 6000;

    public record Change(int tick, int mask) {
        public static final Codec<Change> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("tick").forGetter(Change::tick),
            Codec.INT.fieldOf("mask").forGetter(Change::mask)).apply(i, Change::new));
    }

    public static final Codec<WaxRecording> CODEC = RecordCodecBuilder.create(i -> i.group(
        Frequency.CODEC.listOf().fieldOf("frequencies").forGetter(WaxRecording::frequencies),
        Change.CODEC.listOf().fieldOf("changes").forGetter(WaxRecording::changes),
        Codec.INT.fieldOf("length").forGetter(WaxRecording::length)).apply(i, WaxRecording::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, WaxRecording> STREAM_CODEC =
        ByteBufCodecs.fromCodecWithRegistries(CODEC);

    /** The frequency pair of a button, as a Redstone Link network key. */
    public Couple<Frequency> channel(int button) {
        return Couple.create(frequencies.get(button * 2), frequencies.get(button * 2 + 1));
    }

    /** The buttons held at {@code tick} of the loop. */
    public int maskAt(int tick) {
        int mask = 0;
        for (Change change : changes) {
            if (change.tick() > tick)
                break;
            mask = change.mask();
        }
        return mask;
    }

    /** How many times a button went down in the whole recording. */
    public int presses() {
        int presses = 0, last = 0;
        for (Change change : changes) {
            presses += Integer.bitCount(change.mask() & ~last);
            last = change.mask();
        }
        return presses;
    }
}
