package io.github.soryyyn.elsewhere.depths.pressure.station;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Tells a client that a train begins a step of its way, and at which tick of it that is. */
public record PassagePayload(UUID train, Step step, int tick, Ends ends) implements CustomPacketPayload {
    public static final Type<PassagePayload> TYPE = new Type<>(CreateElsewhere.asResource("passage"));
    static final StreamCodec<ByteBuf, PassagePayload> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, PassagePayload::train,
        Step.CODEC, PassagePayload::step, ByteBufCodecs.VAR_INT, PassagePayload::tick, Ends.CODEC, PassagePayload::ends, PassagePayload::new);

    @Override
    public Type<PassagePayload> type() {
        return TYPE;
    }

    /** The two stations, and where the train's wagons will stand at the second one: nobody there has them loaded yet. */
    public record Ends(GlobalPos from, GlobalPos to, List<WagonPlace> stands) {
        static final StreamCodec<ByteBuf, Ends> CODEC = StreamCodec.composite(GlobalPos.STREAM_CODEC, Ends::from, GlobalPos.STREAM_CODEC, Ends::to,
            WagonPlace.CODEC.apply(ByteBufCodecs.list()), Ends::stands, Ends::new);
    }
}
