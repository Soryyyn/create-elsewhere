package io.github.soryyyn.sticky.ticker;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The stock ticker screen asking how long a bee takes to bring an order to the player, and the answer. */
public final class StickyPackets {
    private StickyPackets() {
    }

    public record EtaRequest(BlockPos ticker) implements CustomPacketPayload {
        public static final Type<EtaRequest> TYPE = new Type<>(CreateSticky.asResource("eta_request"));
        public static final StreamCodec<ByteBuf, EtaRequest> CODEC =
            StreamCodec.composite(BlockPos.STREAM_CODEC, EtaRequest::ticker, EtaRequest::new);

        @Override
        public Type<EtaRequest> type() {
            return TYPE;
        }
    }

    public record EtaReply(int seconds, HiveEta.Problem problem, BeeVariant needed) implements CustomPacketPayload {
        public static final Type<EtaReply> TYPE = new Type<>(CreateSticky.asResource("eta_reply"));
        public static final StreamCodec<ByteBuf, EtaReply> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EtaReply::seconds,
            ByteBufCodecs.idMapper(i -> HiveEta.Problem.values()[i], HiveEta.Problem::ordinal), EtaReply::problem,
            BeeVariant.STREAM_CODEC, EtaReply::needed,
            EtaReply::new);

        @Override
        public Type<EtaReply> type() {
            return TYPE;
        }
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(EtaRequest.TYPE, CODEC(EtaRequest.CODEC));
        PayloadTypeRegistry.clientboundPlay().register(EtaReply.TYPE, CODEC(EtaReply.CODEC));
        ServerPlayNetworking.registerGlobalReceiver(EtaRequest.TYPE, (request, context) -> {
            if (context.player().blockPosition().distSqr(request.ticker()) > 64 * 64)
                return;
            HiveEta.Estimate estimate = HiveEta.forTicker(context.player(), request.ticker());
            context.responseSender().sendPacket(new EtaReply(estimate.seconds(), estimate.problem(), estimate.needed()));
        });
    }

    @SuppressWarnings("unchecked")
    private static <B extends ByteBuf, T> StreamCodec<? super net.minecraft.network.RegistryFriendlyByteBuf, T> CODEC(
        StreamCodec<ByteBuf, T> codec) {
        return codec;
    }
}
