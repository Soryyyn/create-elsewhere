package io.github.soryyyn.elsewhere.unstablematter;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.EntityType;

/** The samples in a Sampling Syringe: one kind of mob, {@code count} of them (each from a different mob). */
public record CloneSamples(EntityType<?> type, int count) {
    public static final Codec<CloneSamples> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        EntityType.CODEC.fieldOf("type").forGetter(CloneSamples::type),
        Codec.intRange(1, Cloning.SAMPLES).fieldOf("count").forGetter(CloneSamples::count))
        .apply(instance, CloneSamples::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, CloneSamples> STREAM_CODEC = StreamCodec.composite(
        EntityType.STREAM_CODEC, CloneSamples::type, ByteBufCodecs.VAR_INT, CloneSamples::count, CloneSamples::new);

    public boolean full() {
        return count >= Cloning.SAMPLES;
    }
}
