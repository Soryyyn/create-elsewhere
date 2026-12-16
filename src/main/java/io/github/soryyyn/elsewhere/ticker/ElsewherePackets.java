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
 * The stock ticker screen asking whether a Gloam Gullet can bring an order to the player, and the answer; and the
 * Droneport's and the Gloam Gullet's screen setting their address.
 */
public final class ElsewherePackets {
    private ElsewherePackets() {
    }

    public record ReachRequest(BlockPos ticker) implements CustomPacketPayload {
        public static final Type<ReachRequest> TYPE = new Type<>(CreateElsewhere.asResource("reach_request"));
        public static final StreamCodec<ByteBuf, ReachRequest> CODEC =
            StreamCodec.composite(BlockPos.STREAM_CODEC, ReachRequest::ticker, ReachRequest::new);

        @Override
        public Type<ReachRequest> type() {
            return TYPE;
        }
    }

    public record ReachReply(GulletReach.Problem problem) implements CustomPacketPayload {
        public static final Type<ReachReply> TYPE = new Type<>(CreateElsewhere.asResource("reach_reply"));
        public static final StreamCodec<ByteBuf, ReachReply> CODEC = StreamCodec.composite(
            ByteBufCodecs.idMapper(i -> GulletReach.Problem.values()[i], GulletReach.Problem::ordinal), ReachReply::problem,
            ReachReply::new);

        @Override
        public Type<ReachReply> type() {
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
        PayloadTypeRegistry.serverboundPlay().register(ReachRequest.TYPE, CODEC(ReachRequest.CODEC));
        PayloadTypeRegistry.clientboundPlay().register(ReachReply.TYPE, CODEC(ReachReply.CODEC));
        ServerPlayNetworking.registerGlobalReceiver(ReachRequest.TYPE, (request, context) -> {
            if (context.player().blockPosition().distSqr(request.ticker()) > 64 * 64)
                return;
            context.responseSender().sendPacket(new ReachReply(GulletReach.forTicker(context.player(), request.ticker())));
        });
    }

    @SuppressWarnings("unchecked")
    private static <B extends ByteBuf, T> StreamCodec<? super net.minecraft.network.RegistryFriendlyByteBuf, T> CODEC(
        StreamCodec<ByteBuf, T> codec) {
        return codec;
    }
}
