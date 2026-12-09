package io.github.soryyyn.sticky.buzzer;

import com.zurrtum.create.Create;
import com.zurrtum.create.content.logistics.BigItemStack;
import com.zurrtum.create.content.logistics.packager.InventorySummary;
import com.zurrtum.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.zurrtum.create.content.logistics.packagerLink.LogisticsManager;
import com.zurrtum.create.infrastructure.component.PackageOrderWithCrafts;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.flight.BeeFlight;
import io.github.soryyyn.sticky.flight.BeeFlights;
import io.github.soryyyn.sticky.flight.BeeRoutes;
import io.github.soryyyn.sticky.hive.HiveDirectory;
import io.github.soryyyn.sticky.hive.HiveUpgrade;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.ticker.HiveEta;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/**
 * The Buzzer's order screen: the server sends how every linked hive is doing and what their networks have in stock
 * ({@link State}, opening the screen or refreshing it), the screen asks again now and then ({@link Refresh}) and sends
 * the order ({@link Order}). The order is shared out over the hives ({@link BuzzerStock#split}): each network gets
 * its part addressed to the player, so a bee of that hive brings it.
 */
public final class BuzzerNetwork {
    /** Most stock entries sent at once, over all networks. */
    private static final int MAX_STOCK = 2000;
    /**
     * Keeps the linked hives and the blocks on their networks loaded while the screen is open, and a minute after: an
     * unloaded Stock Link is off the network, so far away the screen would show nothing and nothing would be packed.
     */
    public static final TicketType TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE,
        CreateSticky.asResource("buzzer"), new TicketType(1200, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION));

    private BuzzerNetwork() {
    }

    /**
     * How a linked hive is doing, as the player sees it.
     *
     * @param network  which of the {@link State#stocks} its network's is, or -1 (no network, locked, or gone)
     * @param locked   its network is locked by its owner
     * @param distance how far it is from the player in blocks, or -1 in another world
     */
    public record Hive(GlobalPos pos, String name, int network, boolean locked, int bees, int out, int waiting,
                       int honeyMb, int capacityMb, int upgrades, int seconds, HiveEta.Problem problem,
                       HiveUpgrade needed, int distance) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Hive> CODEC = StreamCodec.of((buf, h) -> {
            GlobalPos.STREAM_CODEC.encode(buf, h.pos);
            buf.writeUtf(h.name);
            buf.writeVarInt(h.network + 1);
            buf.writeBoolean(h.locked);
            buf.writeVarInt(h.bees);
            buf.writeVarInt(h.out);
            buf.writeVarInt(h.waiting);
            buf.writeVarInt(h.honeyMb);
            buf.writeVarInt(h.capacityMb);
            buf.writeVarInt(h.upgrades);
            buf.writeVarInt(h.seconds);
            buf.writeEnum(h.problem);
            HiveUpgrade.STREAM_CODEC.encode(buf, h.needed);
            buf.writeVarInt(h.distance + 1);
        }, buf -> new Hive(GlobalPos.STREAM_CODEC.decode(buf), buf.readUtf(), buf.readVarInt() - 1, buf.readBoolean(),
            buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
            buf.readVarInt(), buf.readEnum(HiveEta.Problem.class), HiveUpgrade.STREAM_CODEC.decode(buf),
            buf.readVarInt() - 1));

        /** The hive is gone: broken, or never seen. */
        static Hive gone(LinkedHive link) {
            return new Hive(link.pos(), link.name(), -1, false, 0, 0, 0, 0, 0, 0, 0, HiveEta.Problem.NO_HIVE,
                HiveUpgrade.COMPASS_FRAME, -1);
        }

        public boolean isGone() {
            return problem == HiveEta.Problem.NO_HIVE;
        }
    }

    /**
     * A bee out of one of the linked hives, as the Buzzer lists it: what it carries, the hive it is from, where it
     * flies (a hive's address, a player's name, or its own hive going home) and how many seconds it has left.
     */
    public record Flight(ItemStack cargo, String hive, String to, Kind kind, int seconds) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Flight> CODEC = StreamCodec.of((buf, f) -> {
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, f.cargo);
            buf.writeUtf(f.hive);
            buf.writeUtf(f.to);
            buf.writeEnum(f.kind);
            buf.writeVarInt(f.seconds);
        }, buf -> new Flight(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), buf.readUtf(), buf.readUtf(),
            buf.readEnum(Kind.class), buf.readVarInt()));

        /** Bringing a stack somewhere, waiting at a player for them to take it, fetching one, flying home. */
        public enum Kind {
            DELIVER, WAITING, FETCH, HOME
        }

        static Flight of(BeeFlight flight, String hive, long now) {
            String player = BeeRoutes.playerName(flight.address());
            Kind kind = flight.returning() ? Kind.HOME : flight.waiting() ? Kind.WAITING
                : flight.pickup() != null ? Kind.FETCH : Kind.DELIVER;
            String to = kind == Kind.HOME ? hive : player != null ? player : flight.address();
            int seconds = kind == Kind.WAITING ? 0 : (int) Math.max(0, (flight.end() - now + 19) / 20);
            return new Flight(flight.cargo().copy(), hive, to, kind, seconds);
        }
    }

    /**
     * Every linked hive, in the order they were linked, their networks' stock (one list a network), and their bees
     * out: those carrying something first, soonest there first.
     */
    public record State(boolean open, List<Hive> hives, List<List<BigItemStack>> stocks, List<Flight> flights)
        implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(CreateSticky.asResource("buzzer_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, State::open,
            Hive.CODEC.apply(ByteBufCodecs.list()), State::hives,
            BigItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()).apply(ByteBufCodecs.list()), State::stocks,
            Flight.CODEC.apply(ByteBufCodecs.list()), State::flights,
            State::new);

        @Override
        public Type<State> type() {
            return TYPE;
        }
    }

    public record Refresh() implements CustomPacketPayload {
        public static final Type<Refresh> TYPE = new Type<>(CreateSticky.asResource("buzzer_refresh"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Refresh> CODEC = StreamCodec.unit(new Refresh());

        @Override
        public Type<Refresh> type() {
            return TYPE;
        }
    }

    public record Unlink(GlobalPos hive) implements CustomPacketPayload {
        public static final Type<Unlink> TYPE = new Type<>(CreateSticky.asResource("buzzer_unlink"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Unlink> CODEC =
            StreamCodec.composite(GlobalPos.STREAM_CODEC, Unlink::hive, Unlink::new);

        @Override
        public Type<Unlink> type() {
            return TYPE;
        }
    }

    public record Order(List<BigItemStack> items) implements CustomPacketPayload {
        public static final Type<Order> TYPE = new Type<>(CreateSticky.asResource("buzzer_order"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Order> CODEC = StreamCodec.composite(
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
        ServerPlayNetworking.registerGlobalReceiver(Unlink.TYPE, (unlink, context) -> {
            unlink(context.player(), unlink.hive());
            send(context.player(), false);
        });
        ServerPlayNetworking.registerGlobalReceiver(Refresh.TYPE, (refresh, context) -> send(context.player(), false));
        ServerPlayNetworking.registerGlobalReceiver(Order.TYPE, (order, context) -> order(context.player(),
            order.items()));
    }

    /** Opens the order screen of the Buzzer in the player's hand. */
    public static void open(ServerPlayer player) {
        send(player, true);
    }

    /** The Buzzer in the player's hand with hives linked (main hand first), or empty. */
    private static ItemStack held(ServerPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof BuzzerItem && !BuzzerItem.hives(stack).isEmpty())
                return stack;
        }
        return ItemStack.EMPTY;
    }

    /** Takes the hive off the Buzzer in the player's hand. */
    private static void unlink(ServerPlayer player, GlobalPos hive) {
        ItemStack stack = held(player);
        List<LinkedHive> hives = new ArrayList<>(BuzzerItem.hives(stack));
        if (!hives.removeIf(link -> link.pos().equals(hive)))
            return;
        if (hives.isEmpty())
            stack.remove(StickyDataComponents.LINKED_HIVES);
        else
            stack.set(StickyDataComponents.LINKED_HIVES, List.copyOf(hives));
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

    /** The state the player's Buzzer shows, and the networks its stocks are of. */
    private record Seen(State state, List<UUID> networks) {
    }

    private static Seen see(ServerPlayer player, boolean open) {
        MinecraftServer server = player.level().getServer();
        List<UUID> networks = new ArrayList<>();
        List<Hive> hives = new ArrayList<>();
        List<Flight> flights = new ArrayList<>();
        long now = BeeFlights.now(server);
        for (LinkedHive link : BuzzerItem.hives(held(player))) {
            Optional<HiveDirectory.Entry> found = HiveDirectory.get(server).get(link.pos());
            if (found.isEmpty()) {
                hives.add(Hive.gone(link));
                continue;
            }
            HiveDirectory.Entry hive = found.get();
            keepLoaded(server, hive);
            int network = -1;
            boolean locked = false;
            if (hive.network().isPresent()) {
                UUID id = hive.network().get();
                locked = !Create.LOGISTICS.mayInteract(id, player);
                if (!locked) {
                    network = networks.indexOf(id);
                    if (network < 0) {
                        networks.add(id);
                        network = networks.size() - 1;
                    }
                }
            }
            HiveEta.Estimate eta = HiveEta.estimate(hive, player);
            int distance = hive.pos().dimension() == player.level().dimension()
                ? (int) Vec3.atCenterOf(hive.pos().pos()).distanceTo(player.position()) : -1;
            String name = hive.address().isBlank() ? link.name() : hive.address();
            for (BeeFlight flight : BeeFlights.get(server).from(hive.pos()))
                flights.add(Flight.of(flight, name, now));
            hives.add(new Hive(hive.pos(), name, network, locked,
                hive.bees(), BeeFlights.get(server).from(hive.pos()).size(), hive.waiting(), hive.honeyMb(),
                hive.capacityMb(), hive.upgrades(), eta.seconds(), eta.problem(), eta.needed(), distance));
        }
        List<List<BigItemStack>> stocks = new ArrayList<>();
        int each = networks.isEmpty() ? 0 : MAX_STOCK / networks.size();
        for (UUID network : networks) {
            List<BigItemStack> stock = new ArrayList<>();
            for (BigItemStack entry : LogisticsManager.getSummaryOfNetwork(network, true).getStacksByCount()) {
                if (stock.size() >= each)
                    break;
                if (!entry.stack.isEmpty() && entry.count > 0)
                    stock.add(new BigItemStack(entry.stack.copyWithCount(1), entry.count));
            }
            stocks.add(stock);
        }
        // carrying something before empty, then soonest there (waiting bees are there already)
        flights.sort(Comparator.comparing((Flight flight) -> flight.cargo().isEmpty()).thenComparingInt(Flight::seconds));
        return new Seen(new State(open, hives, stocks, flights), networks);
    }

    private static void send(ServerPlayer player, boolean open) {
        if (held(player).isEmpty())
            return;
        ServerPlayNetworking.send(player, see(player, open).state());
    }

    /**
     * Orders {@code wanted} from the linked hives that can reach the player: from the nearest hive that has it, the
     * rest from the next ({@link BuzzerStock#split}), each network's part addressed to the player.
     */
    private static void order(ServerPlayer player, List<BigItemStack> wanted) {
        if (held(player).isEmpty())
            return;
        Seen seen = see(player, false);
        Map<Integer, List<BigItemStack>> parts = BuzzerStock.split(seen.state(), wanted);
        int sent = 0;
        for (Map.Entry<Integer, List<BigItemStack>> part : parts.entrySet()) {
            List<BigItemStack> order = new ArrayList<>();
            // the network's own stacks (not the ones the client sent)
            InventorySummary stock = LogisticsManager.getSummaryOfNetwork(seen.networks().get(part.getKey()), true);
            for (BigItemStack want : part.getValue())
                for (BigItemStack have : stock.getStacks())
                    if (ItemStack.isSameItemSameComponents(have.stack, want.stack)) {
                        order.add(new BigItemStack(have.stack.copyWithCount(1), Math.min(want.count, have.count)));
                        break;
                    }
            if (!order.isEmpty() && LogisticsManager.broadcastPackageRequest(seen.networks().get(part.getKey()),
                LogisticallyLinkedBehaviour.RequestType.PLAYER, PackageOrderWithCrafts.simple(order), null,
                BeeRoutes.playerAddress(player.getGameProfile().name())))
                sent++;
        }
        player.sendOverlayMessage(sent == 0 ? Component.translatable(parts.isEmpty()
                ? "create_sticky.buzzer.out_of_stock" : "create_sticky.buzzer.not_ordered").withStyle(ChatFormatting.RED)
            : sent == 1 ? Component.translatable("create_sticky.buzzer.ordered")
            : Component.translatable("create_sticky.buzzer.ordered_from", sent));
        send(player, false);
    }
}
