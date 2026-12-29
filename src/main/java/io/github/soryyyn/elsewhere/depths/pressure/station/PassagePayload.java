package io.github.soryyyn.elsewhere.depths.pressure.station;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Tells a client that a train begins a step of its way, and at which tick of it that is. */
public record PassagePayload(UUID train, Step step, int tick) implements CustomPacketPayload {
    public static final Type<PassagePayload> TYPE = new Type<>(CreateElsewhere.asResource("passage"));
    static final StreamCodec<ByteBuf, PassagePayload> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, PassagePayload::train,
        Step.CODEC, PassagePayload::step, ByteBufCodecs.VAR_INT, PassagePayload::tick, PassagePayload::new);

    @Override
    public Type<PassagePayload> type() {
        return TYPE;
    }
}
