package io.github.soryyyn.sticky.link;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import com.zurrtum.create.Create;
import com.zurrtum.create.content.logistics.BigItemStack;
import com.zurrtum.create.content.logistics.packager.InventorySummary;
import com.zurrtum.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.zurrtum.create.content.logistics.packagerLink.LogisticsManager;
import com.zurrtum.create.infrastructure.component.PackageOrderWithCrafts;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.flight.BeeFlights;
import io.github.soryyyn.sticky.flight.BeeRoutes;
import io.github.soryyyn.sticky.hive.HiveDirectory;
import io.github.soryyyn.sticky.ticker.HiveEta;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * The Hive Link's order screen: the server sends what the linked hive's network has in stock and how the hive is doing
 * ({@link State}, opening the screen or refreshing it), the screen asks again now and then ({@link Refresh}) and sends
 * the order ({@link Order}), which goes to the network addressed to the player, so that hive's bee brings it.
 */
public final class HiveLinkNetwork {
    /** Most stock entries sent at once. */
    private static final int MAX_STOCK = 2000;
    /**
     * Keeps the linked hive and the blocks on its network loaded while its screen is open, and a minute after: an
     * unloaded Stock Link is off the network, so far away the screen would show nothing and nothing would be packed.
     */
    public static final TicketType TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE,
        CreateSticky.asResource("hive_link"), new TicketType(1200, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION));

    private HiveLinkNetwork() {
    }

    public record State(GlobalPos hive, String name, boolean open, boolean hasNetwork, List<BigItemStack> stock,
                        List<Integer> bees, int out, int waiting, int honeyMb, int capacityMb, boolean royal, int seconds,
                        HiveEta.Problem problem, BeeVariant needed) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(CreateSticky.asResource("hive_link_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.of((buf, s) -> {
            GlobalPos.STREAM_CODEC.encode(buf, s.hive);
            buf.writeUtf(s.name);
            buf.writeBoolean(s.open);
            buf.writeBoolean(s.hasNetwork);
            BigItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, s.stock);
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).encode(buf, s.bees);
            buf.writeVarInt(s.out);
            buf.writeVarInt(s.waiting);
            buf.writeVarInt(s.honeyMb);
            buf.writeVarInt(s.capacityMb);
            buf.writeBoolean(s.royal);
            buf.writeVarInt(s.seconds);
            buf.writeEnum(s.problem);
            BeeVariant.STREAM_CODEC.encode(buf, s.needed);
        }, buf -> new State(GlobalPos.STREAM_CODEC.decode(buf), buf.readUtf(), buf.readBoolean(), buf.readBoolean(),
            BigItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf),
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).decode(buf), buf.readVarInt(), buf.readVarInt(),
            buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readVarInt(), buf.readEnum(HiveEta.Problem.class),
            BeeVariant.STREAM_CODEC.decode(buf)));

        public int bees(BeeVariant variant) {
            return variant.ordinal() < bees.size() ? bees.get(variant.ordinal()) : 0;
        }

        @Override
        public Type<State> type() {
            return TYPE;
        }
    }

    public record Refresh(GlobalPos hive) implements CustomPacketPayload {
        public static final Type<Refresh> TYPE = new Type<>(CreateSticky.asResource("hive_link_refresh"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Refresh> CODEC =
            StreamCodec.composite(GlobalPos.STREAM_CODEC, Refresh::hive, Refresh::new);

        @Override
        public Type<Refresh> type() {
            return TYPE;
        }
    }

    public record Unlink(GlobalPos hive) implements CustomPacketPayload {
        public static final Type<Unlink> TYPE = new Type<>(CreateSticky.asResource("hive_link_unlink"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Unlink> CODEC =
            StreamCodec.composite(GlobalPos.STREAM_CODEC, Unlink::hive, Unlink::new);

        @Override
        public Type<Unlink> type() {
            return TYPE;
        }
    }

    public record Order(GlobalPos hive, List<BigItemStack> items) implements CustomPacketPayload {
        public static final Type<Order> TYPE = new Type<>(CreateSticky.asResource("hive_link_order"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Order> CODEC = StreamCodec.composite(
            GlobalPos.STREAM_CODEC, Order::hive,
            BigItemStack.STREAM_CODEC.apply(ByteBufCodecs.list(64)), Order::items,
            Order::new);

        @Override
        public Type<Order> type() {
            return TYPE;
        }
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(State.TYPE, State.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Refresh.TYPE, Refresh.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Order.TYPE, Order.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Unlink.TYPE, Unlink.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Unlink.TYPE, (unlink, context) -> unlink(context.player(),
            unlink.hive()));
        ServerPlayNetworking.registerGlobalReceiver(Refresh.TYPE, (refresh, context) -> {
            LinkedHive link = heldLink(context.player(), refresh.hive());
            if (link != null)
                send(context.player(), link, false);
        });
        ServerPlayNetworking.registerGlobalReceiver(Order.TYPE, (order, context) -> {
            LinkedHive link = heldLink(context.player(), order.hive());
            if (link != null)
                order(context.player(), link, order.items());
        });
    }

    /** Opens the order screen of the hive {@code link} links to. */
    public static void open(ServerPlayer player, LinkedHive link) {
        send(player, link, true);
    }

    /** Takes the hive off the Hive Link in the player's hand. */
    private static void unlink(ServerPlayer player, GlobalPos hive) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            List<LinkedHive> hives = new ArrayList<>(HiveLinkItem.hives(stack));
            if (!hives.removeIf(link -> link.pos().equals(hive)))
                continue;
            if (hives.isEmpty())
                stack.remove(StickyDataComponents.LINKED_HIVES);
            else
                stack.set(StickyDataComponents.LINKED_HIVES, List.copyOf(hives));
            return;
        }
    }

    private static void keepLoaded(MinecraftServer server, HiveDirectory.Entry hive) {
        List<GlobalPos> places = new ArrayList<>(hive.links());
        places.add(hive.pos());
        for (GlobalPos pos : places) {
            ServerLevel level = server.getLevel(pos.dimension());
            if (level != null)
                level.getChunkSource().addTicketWithRadius(TICKET, ChunkPos.containing(pos.pos()), 2);
        }
    }

    /** The Hive Link the player holds for {@code hive}, if any: the screen only works with one in hand. */
    private static LinkedHive heldLink(ServerPlayer player, GlobalPos hive) {
        for (InteractionHand hand : InteractionHand.values()) {
            for (LinkedHive link : HiveLinkItem.hives(player.getItemInHand(hand)))
                if (link.pos().equals(hive))
                    return link;
        }
        return null;
    }

    /** The directory entry of the linked hive, wherever it was carried to since it was linked. */
    private static Optional<HiveDirectory.Entry> find(MinecraftServer server, LinkedHive link) {
        HiveDirectory directory = HiveDirectory.get(server);
        return directory.get(directory.current(link.pos()));
    }

    private static void send(ServerPlayer player, LinkedHive link, boolean open) {
        MinecraftServer server = player.level().getServer();
        Optional<HiveDirectory.Entry> found = find(server, link);
        if (found.isEmpty()) {
            // the hive is gone, or in someone's arms (Carry On): say so on its tab
            HiveEta.Problem problem = HiveDirectory.get(server).carriedSince(link.pos()).isPresent()
                ? HiveEta.Problem.CARRIED : HiveEta.Problem.NO_HIVE;
            ServerPlayNetworking.send(player, new State(link.pos(), link.name(), open, false, List.of(), List.of(), 0,
                0, 0, 0, false, 0, problem, BeeVariant.COMMON));
            return;
        }
        HiveDirectory.Entry hive = found.get();
        keepLoaded(player.level().getServer(), hive);
        List<BigItemStack> stock = new ArrayList<>();
        if (hive.network().isPresent() && mayUse(player, hive.network().get()))
            for (BigItemStack entry : summary(hive.network().get()).getStacksByCount()) {
                if (stock.size() >= MAX_STOCK)
                    break;
                if (!entry.stack.isEmpty() && entry.count > 0)
                    stock.add(new BigItemStack(entry.stack.copyWithCount(1), entry.count));
            }
        HiveEta.Estimate eta = HiveEta.estimate(hive, player);
        // the client knows the hive by where it was linked, even if it was carried somewhere else since
        ServerPlayNetworking.send(player, new State(link.pos(), hive.address().isBlank() ? link.name() : hive.address(),
            open, hive.network().isPresent(), stock, hive.bees(), BeeFlights.get(player.level().getServer())
            .from(hive.pos()).size(), hive.waiting(), hive.honeyMb(), hive.capacityMb(), hive.royal(), eta.seconds(), eta.problem(), eta.needed()));
    }

    /** A network locked by its owner (Create's lock on a Stock Link) stays theirs, from afar too. */
    private static boolean mayUse(ServerPlayer player, UUID network) {
        return Create.LOGISTICS.mayInteract(network, player);
    }

    private static InventorySummary summary(UUID network) {
        return LogisticsManager.getSummaryOfNetwork(network, true);
    }

    /** Orders what the network has of {@code wanted} (at most its stock of each), addressed to the player. */
    private static void order(ServerPlayer player, LinkedHive link, List<BigItemStack> wanted) {
        Optional<UUID> network = find(player.level().getServer(), link).flatMap(HiveDirectory.Entry::network);
        if (network.isEmpty()) {
            player.sendOverlayMessage(Component.translatable("create_sticky.hive_link.no_network")
                .withStyle(ChatFormatting.RED));
            return;
        }
        if (!mayUse(player, network.get())) {
            player.sendOverlayMessage(Component.translatable("create_sticky.hive_link.locked")
                .withStyle(ChatFormatting.RED));
            return;
        }
        InventorySummary stock = summary(network.get());
        List<BigItemStack> order = new ArrayList<>();
        for (BigItemStack want : wanted) {
            if (want.stack.isEmpty() || want.count <= 0)
                continue;
            // the network's own stack (not the one the client sent), at most what there is
            for (BigItemStack have : stock.getStacks())
                if (ItemStack.isSameItemSameComponents(have.stack, want.stack)) {
                    int count = Math.min(want.count, have.count);
                    if (count > 0)
                        order.add(new BigItemStack(have.stack.copyWithCount(1), count));
                    break;
                }
        }
        if (order.isEmpty()) {
            player.sendOverlayMessage(Component.translatable("create_sticky.hive_link.out_of_stock")
                .withStyle(ChatFormatting.RED));
            return;
        }
        boolean sent = LogisticsManager.broadcastPackageRequest(network.get(),
            LogisticallyLinkedBehaviour.RequestType.PLAYER, PackageOrderWithCrafts.simple(order), null,
            BeeRoutes.playerAddress(player.getGameProfile().name()));
        player.sendOverlayMessage(sent
            ? Component.translatable("create_sticky.hive_link.ordered")
            : Component.translatable("create_sticky.hive_link.not_ordered").withStyle(ChatFormatting.RED));
        send(player, link, false);
    }
}
