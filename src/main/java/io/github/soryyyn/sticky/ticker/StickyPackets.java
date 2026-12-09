package io.github.soryyyn.sticky.ticker;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import io.github.soryyyn.sticky.hive.ApiaryMenu;
import io.github.soryyyn.sticky.hive.HiveUpgrade;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * The stock ticker screen asking how long a bee takes to bring an order to the player, and the answer; and the Apiary
 * screen naming its hive.
 */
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

    public record EtaReply(int seconds, HiveEta.Problem problem, HiveUpgrade needed) implements CustomPacketPayload {
        public static final Type<EtaReply> TYPE = new Type<>(CreateSticky.asResource("eta_reply"));
        public static final StreamCodec<ByteBuf, EtaReply> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EtaReply::seconds,
            ByteBufCodecs.idMapper(i -> HiveEta.Problem.values()[i], HiveEta.Problem::ordinal), EtaReply::problem,
            HiveUpgrade.STREAM_CODEC, EtaReply::needed,
            EtaReply::new);

        @Override
        public Type<EtaReply> type() {
            return TYPE;
        }
    }

    /** The Apiary screen's address field, sent when it changes. */
    public record SetAddress(BlockPos hive, String address) implements CustomPacketPayload {
        public static final Type<SetAddress> TYPE = new Type<>(CreateSticky.asResource("set_address"));
        public static final StreamCodec<ByteBuf, SetAddress> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SetAddress::hive,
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
            // only from the open screen of that hive
            if (context.player().containerMenu instanceof ApiaryMenu menu && menu.pos.equals(request.hive())
                && menu.stillValid(context.player())
                && context.player().level().getBlockEntity(request.hive()) instanceof ApiaryBlockEntity hive)
                hive.setAddress(request.address());
        });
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
