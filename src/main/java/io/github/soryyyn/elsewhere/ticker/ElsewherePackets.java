package io.github.soryyyn.elsewhere.ticker;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.droneport.DroneportBlockEntity;
import io.github.soryyyn.elsewhere.droneport.DroneportMenu;
import io.github.soryyyn.elsewhere.gullet.GulletMenu;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * The stock ticker screen asking how long a drone takes to bring an order to the player, and the answer; and the Droneport's
 * and the Gloam Gullet's screen setting their address.
 */
public final class ElsewherePackets {
    private ElsewherePackets() {
    }

    public record EtaRequest(BlockPos ticker) implements CustomPacketPayload {
        public static final Type<EtaRequest> TYPE = new Type<>(CreateElsewhere.asResource("eta_request"));
        public static final StreamCodec<ByteBuf, EtaRequest> CODEC =
            StreamCodec.composite(BlockPos.STREAM_CODEC, EtaRequest::ticker, EtaRequest::new);

        @Override
        public Type<EtaRequest> type() {
            return TYPE;
        }
    }

    public record EtaReply(int seconds, PortEta.Problem problem) implements CustomPacketPayload {
        public static final Type<EtaReply> TYPE = new Type<>(CreateElsewhere.asResource("eta_reply"));
        public static final StreamCodec<ByteBuf, EtaReply> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EtaReply::seconds,
            ByteBufCodecs.idMapper(i -> PortEta.Problem.values()[i], PortEta.Problem::ordinal), EtaReply::problem,
            EtaReply::new);

        @Override
        public Type<EtaReply> type() {
            return TYPE;
        }
    }

    /** The address field of the Droneport's or a Gloam Gullet's screen, sent when it changes. */
    public record SetAddress(BlockPos block, String address) implements CustomPacketPayload {
        public static final Type<SetAddress> TYPE = new Type<>(CreateElsewhere.asResource("set_address"));
        public static final StreamCodec<ByteBuf, SetAddress> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SetAddress::block,
            ByteBufCodecs.stringUtf8(64), SetAddress::address,
            SetAddress::new);

        @Override
        public Type<SetAddress> type() {
            return TYPE;
        }
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(SetAddress.TYPE, CODEC(SetAddress.CODEC));
        ServerPlayNetworking.registerGlobalReceiver(SetAddress.TYPE, (request, context) -> {
            if (context.player().containerMenu instanceof GulletMenu menu && menu.pos.equals(request.block())
                && menu.stillValid(context.player()))
                menu.setAddress(request.address());
            if (context.player().containerMenu instanceof DroneportMenu menu && menu.pos.equals(request.block())
                && menu.stillValid(context.player())
                && context.player().level().getBlockEntity(request.block()) instanceof DroneportBlockEntity port)
                port.setAddress(request.address());
        });
        PayloadTypeRegistry.serverboundPlay().register(EtaRequest.TYPE, CODEC(EtaRequest.CODEC));
        PayloadTypeRegistry.clientboundPlay().register(EtaReply.TYPE, CODEC(EtaReply.CODEC));
        ServerPlayNetworking.registerGlobalReceiver(EtaRequest.TYPE, (request, context) -> {
            if (context.player().blockPosition().distSqr(request.ticker()) > 64 * 64)
                return;
            PortEta.Estimate estimate = PortEta.forTicker(context.player(), request.ticker());
            context.responseSender().sendPacket(new EtaReply(estimate.seconds(), estimate.problem()));
        });
    }

    @SuppressWarnings("unchecked")
    private static <B extends ByteBuf, T> StreamCodec<? super net.minecraft.network.RegistryFriendlyByteBuf, T> CODEC(
        StreamCodec<ByteBuf, T> codec) {
        return codec;
    }
}
