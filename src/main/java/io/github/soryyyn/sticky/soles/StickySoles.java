package io.github.soryyyn.sticky.soles;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * Honey on your boots (craft any boots with a honey bottle): standing on a moving contraption or train, you stay on
 * the spot you stand on, however it moves or turns, until you walk or jump. Each contraption you get on uses one of
 * the {@link #RIDES} coats. The anchoring runs on the client, where the player moves; it tells the server when it
 * takes a ride.
 */
public final class StickySoles {
    /** Coats of honey on a pair of boots: one per contraption you get on. */
    public static final int RIDES = 32;

    private StickySoles() {
    }

    public static int rides(ItemStack boots) {
        return boots.getOrDefault(StickyDataComponents.STICKY_SOLES, 0);
    }

    /** The client got stuck on a contraption: one coat less. */
    public record Ride(int contraption) implements CustomPacketPayload {
        public static final Type<Ride> TYPE = new Type<>(CreateSticky.asResource("sticky_ride"));
        public static final StreamCodec<ByteBuf, Ride> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, Ride::contraption, Ride::new);

        @Override
        public Type<Ride> type() {
            return TYPE;
        }
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(Ride.TYPE, Ride.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Ride.TYPE, (ride, context) -> useCoat(context.player()));
    }

    public static void useCoat(ServerPlayer player) {
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        int left = rides(boots);
        if (left <= 0 || player.hasInfiniteMaterials())
            return;
        if (left == 1)
            boots.remove(StickyDataComponents.STICKY_SOLES);
        else
            boots.set(StickyDataComponents.STICKY_SOLES, left - 1);
    }
}
