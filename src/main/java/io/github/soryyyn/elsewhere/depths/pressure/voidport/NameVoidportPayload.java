package io.github.soryyyn.elsewhere.depths.pressure.voidport;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** A player names the Voidport there. */
public record NameVoidportPayload(BlockPos pos, String name) implements CustomPacketPayload {
    public static final Type<NameVoidportPayload> TYPE = new Type<>(CreateElsewhere.asResource("name_voidport"));
    private static final StreamCodec<ByteBuf, NameVoidportPayload> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, NameVoidportPayload::pos,
        ByteBufCodecs.stringUtf8(VoidportBlockEntity.LONGEST), NameVoidportPayload::name, NameVoidportPayload::new);
    /** Blocks farther than they can reach that a player may be by now, as for a chest. */
    private static final double FARTHER = 4;

    @Override
    public Type<NameVoidportPayload> type() {
        return TYPE;
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (named, context) -> named.apply(context.player()));
    }

    private void apply(ServerPlayer player) {
        if (player.mayBuild() && player.isWithinBlockInteractionRange(pos, FARTHER) && player.level().isLoaded(pos)
            && player.level().getBlockEntity(pos) instanceof VoidportBlockEntity voidport)
            voidport.setName(name);
    }
}
