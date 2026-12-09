package io.github.soryyyn.sticky.link;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** The hive a Hive Link is linked to: its controller, and its address when it was linked (for the tooltip). */
public record LinkedHive(GlobalPos pos, String name) {
    public static final Codec<LinkedHive> CODEC = RecordCodecBuilder.create(i -> i.group(
        GlobalPos.CODEC.fieldOf("pos").forGetter(LinkedHive::pos),
        Codec.STRING.optionalFieldOf("name", "").forGetter(LinkedHive::name)
    ).apply(i, LinkedHive::new));
    public static final StreamCodec<ByteBuf, LinkedHive> STREAM_CODEC = StreamCodec.composite(
        GlobalPos.STREAM_CODEC, LinkedHive::pos,
        ByteBufCodecs.STRING_UTF8, LinkedHive::name,
        LinkedHive::new);
}
