package io.github.soryyyn.elsewhere.buzzer;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** The port a Buzzer is linked to: its controller, and its address when it was linked (for the tooltip). */
public record LinkedPort(GlobalPos pos, String name) {
    public static final Codec<LinkedPort> CODEC = RecordCodecBuilder.create(i -> i.group(
        GlobalPos.CODEC.fieldOf("pos").forGetter(LinkedPort::pos),
        Codec.STRING.optionalFieldOf("name", "").forGetter(LinkedPort::name)
    ).apply(i, LinkedPort::new));
    public static final StreamCodec<ByteBuf, LinkedPort> STREAM_CODEC = StreamCodec.composite(
        GlobalPos.STREAM_CODEC, LinkedPort::pos,
        ByteBufCodecs.STRING_UTF8, LinkedPort::name,
        LinkedPort::new);
}
