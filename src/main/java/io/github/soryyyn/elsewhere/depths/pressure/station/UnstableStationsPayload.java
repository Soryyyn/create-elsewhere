package io.github.soryyyn.elsewhere.depths.pressure.station;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Tells a client which stations are unstable. */
public record UnstableStationsPayload(List<GlobalPos> places) implements CustomPacketPayload {
    public static final Type<UnstableStationsPayload> TYPE = new Type<>(CreateElsewhere.asResource("unstable_stations"));
    static final StreamCodec<ByteBuf, UnstableStationsPayload> CODEC =
        GlobalPos.STREAM_CODEC.apply(ByteBufCodecs.list()).map(UnstableStationsPayload::new, UnstableStationsPayload::places);

    @Override
    public Type<UnstableStationsPayload> type() {
        return TYPE;
    }
}
