package io.github.soryyyn.elsewhere.buzzer;

import com.zurrtum.create.Create;
import com.zurrtum.create.content.logistics.BigItemStack;
import com.zurrtum.create.content.logistics.packager.InventorySummary;
import com.zurrtum.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.zurrtum.create.content.logistics.packagerLink.LogisticsManager;
import com.zurrtum.create.infrastructure.component.PackageOrderWithCrafts;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.flight.DroneFlight;
import io.github.soryyyn.elsewhere.flight.DroneFlights;
import io.github.soryyyn.elsewhere.flight.DroneRoutes;
import io.github.soryyyn.elsewhere.droneport.PortDirectory;
import io.github.soryyyn.elsewhere.droneport.PortModule;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.ticker.PortEta;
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
 * The Buzzer's order screen: the server sends how every linked port is doing and what their networks have in stock
 * ({@link State}, opening the screen or refreshing it), the screen asks again now and then ({@link Refresh}) and sends
 * the order ({@link Order}). The order is shared out over the ports ({@link BuzzerStock#split}): each network gets
 * its part addressed to the player, so a drone of that port brings it.
 */
public final class BuzzerNetwork {
    /** Most stock entries sent at once, over all networks. */
    private static final int MAX_STOCK = 2000;
    /**
     * Keeps the linked ports and the blocks on their networks loaded while the screen is open, and a minute after: an
     * unloaded Stock Link is off the network, so far away the screen would show nothing and nothing would be packed.
     */
    public static final TicketType TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE,
        CreateElsewhere.asResource("buzzer"), new TicketType(1200, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION));

    private BuzzerNetwork() {
    }

    /**
     * How a linked port is doing, as the player sees it.
     *
     * @param network  which of the {@link State#stocks} its network's is, or -1 (no network, locked, or gone)
     * @param locked   its network is locked by its owner
     * @param distance how far it is from the player in blocks, or -1 in another world
     */
    public record Port(GlobalPos pos, String name, int network, boolean locked, int drones, int out, int waiting,
                       int waxMb, int capacityMb, int modules, int seconds, PortEta.Problem problem,
                       PortModule needed, int distance) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Port> CODEC = StreamCodec.of((buf, h) -> {
            GlobalPos.STREAM_CODEC.encode(buf, h.pos);
            buf.writeUtf(h.name);
            buf.writeVarInt(h.network + 1);
            buf.writeBoolean(h.locked);
            buf.writeVarInt(h.drones);
            buf.writeVarInt(h.out);
            buf.writeVarInt(h.waiting);
            buf.writeVarInt(h.waxMb);
            buf.writeVarInt(h.capacityMb);
            buf.writeVarInt(h.modules);
            buf.writeVarInt(h.seconds);
            buf.writeEnum(h.problem);
            PortModule.STREAM_CODEC.encode(buf, h.needed);
            buf.writeVarInt(h.distance + 1);
        }, buf -> new Port(GlobalPos.STREAM_CODEC.decode(buf), buf.readUtf(), buf.readVarInt() - 1, buf.readBoolean(),
            buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
            buf.readVarInt(), buf.readEnum(PortEta.Problem.class), PortModule.STREAM_CODEC.decode(buf),
            buf.readVarInt() - 1));

        /** The port is gone: broken, or never seen. */
        static Port gone(LinkedPort link) {
            return new Port(link.pos(), link.name(), -1, false, 0, 0, 0, 0, 0, 0, 0, PortEta.Problem.NO_PORT,
                PortModule.COMPASS_MODULE, -1);
        }

        public boolean isGone() {
            return problem == PortEta.Problem.NO_PORT;
        }
    }

    /**
     * A drone out of one of the linked ports, as the Buzzer lists it: what it carries, the port it is from, where it
     * flies (a port's address, a player's name, or its own port going home) and how many seconds it has left.
     */
    public record Flight(ItemStack cargo, String port, String to, Kind kind, int seconds) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Flight> CODEC = StreamCodec.of((buf, f) -> {
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, f.cargo);
            buf.writeUtf(f.port);
            buf.writeUtf(f.to);
            buf.writeEnum(f.kind);
            buf.writeVarInt(f.seconds);
        }, buf -> new Flight(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), buf.readUtf(), buf.readUtf(),
            buf.readEnum(Kind.class), buf.readVarInt()));

        /** Bringing a stack somewhere, waiting at a player for them to take it, fetching one, flying home. */
        public enum Kind {
            DELIVER, WAITING, FETCH, HOME
        }

        static Flight of(DroneFlight flight, String port, long now) {
            String player = DroneRoutes.playerName(flight.address());
            Kind kind = flight.returning() ? Kind.HOME : flight.waiting() ? Kind.WAITING
                : flight.pickup() != null ? Kind.FETCH : Kind.DELIVER;
            String to = kind == Kind.HOME ? port : player != null ? player : flight.address();
            int seconds = kind == Kind.WAITING ? 0 : (int) Math.max(0, (flight.end() - now + 19) / 20);
            return new Flight(flight.cargo().copy(), port, to, kind, seconds);
        }
    }

    /**
     * Every linked port, in the order they were linked, their networks' stock (one list a network), and their drones
     * out: those carrying something first, soonest there first.
     */
    public record State(boolean open, List<Port> ports, List<List<BigItemStack>> stocks, List<Flight> flights)
        implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(CreateElsewhere.asResource("buzzer_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, State::open,
            Port.CODEC.apply(ByteBufCodecs.list()), State::ports,
            BigItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()).apply(ByteBufCodecs.list()), State::stocks,
            Flight.CODEC.apply(ByteBufCodecs.list()), State::flights,
            State::new);

        @Override
        public Type<State> type() {
            return TYPE;
        }
    }

    public record Refresh() implements CustomPacketPayload {
        public static final Type<Refresh> TYPE = new Type<>(CreateElsewhere.asResource("buzzer_refresh"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Refresh> CODEC = StreamCodec.unit(new Refresh());

        @Override
        public Type<Refresh> type() {
            return TYPE;
        }
    }

    public record Unlink(GlobalPos port) implements CustomPacketPayload {
        public static final Type<Unlink> TYPE = new Type<>(CreateElsewhere.asResource("buzzer_unlink"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Unlink> CODEC =
            StreamCodec.composite(GlobalPos.STREAM_CODEC, Unlink::port, Unlink::new);

        @Override
        public Type<Unlink> type() {
            return TYPE;
        }
    }

    public record Order(List<BigItemStack> items) implements CustomPacketPayload {
        public static final Type<Order> TYPE = new Type<>(CreateElsewhere.asResource("buzzer_order"));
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
            unlink(context.player(), unlink.port());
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

    /** The Buzzer in the player's hand with ports linked (main hand first), or empty. */
    private static ItemStack held(ServerPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof BuzzerItem && !BuzzerItem.ports(stack).isEmpty())
                return stack;
        }
        return ItemStack.EMPTY;
    }

    /** Takes the port off the Buzzer in the player's hand. */
    private static void unlink(ServerPlayer player, GlobalPos port) {
        ItemStack stack = held(player);
        List<LinkedPort> ports = new ArrayList<>(BuzzerItem.ports(stack));
        if (!ports.removeIf(link -> link.pos().equals(port)))
            return;
        if (ports.isEmpty())
            stack.remove(ElsewhereDataComponents.LINKED_PORTS);
        else
            stack.set(ElsewhereDataComponents.LINKED_PORTS, List.copyOf(ports));
    }

    private static void keepLoaded(MinecraftServer server, PortDirectory.Entry port) {
        List<GlobalPos> places = new ArrayList<>(port.links());
        places.add(port.pos());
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
        List<Port> ports = new ArrayList<>();
        List<Flight> flights = new ArrayList<>();
        long now = DroneFlights.now(server);
        for (LinkedPort link : BuzzerItem.ports(held(player))) {
            Optional<PortDirectory.Entry> found = PortDirectory.get(server).get(link.pos());
            if (found.isEmpty()) {
                ports.add(Port.gone(link));
                continue;
            }
            PortDirectory.Entry port = found.get();
            keepLoaded(server, port);
            int network = -1;
            boolean locked = false;
            if (port.network().isPresent()) {
                UUID id = port.network().get();
                locked = !Create.LOGISTICS.mayInteract(id, player);
                if (!locked) {
                    network = networks.indexOf(id);
                    if (network < 0) {
                        networks.add(id);
                        network = networks.size() - 1;
                    }
                }
            }
            PortEta.Estimate eta = PortEta.estimate(port, player);
            int distance = port.pos().dimension() == player.level().dimension()
                ? (int) Vec3.atCenterOf(port.pos().pos()).distanceTo(player.position()) : -1;
            String name = port.address().isBlank() ? link.name() : port.address();
            for (DroneFlight flight : DroneFlights.get(server).from(port.pos()))
                flights.add(Flight.of(flight, name, now));
            ports.add(new Port(port.pos(), name, network, locked,
                port.drones(), DroneFlights.get(server).from(port.pos()).size(), port.waiting(), port.waxMb(),
                port.capacityMb(), port.modules(), eta.seconds(), eta.problem(), eta.needed(), distance));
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
        // carrying something before empty, then soonest there (waiting drones are there already)
        flights.sort(Comparator.comparing((Flight flight) -> flight.cargo().isEmpty()).thenComparingInt(Flight::seconds));
        return new Seen(new State(open, ports, stocks, flights), networks);
    }

    private static void send(ServerPlayer player, boolean open) {
        if (held(player).isEmpty())
            return;
        ServerPlayNetworking.send(player, see(player, open).state());
    }

    /**
     * Orders {@code wanted} from the linked ports that can reach the player: from the nearest port that has it, the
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
                DroneRoutes.playerAddress(player.getGameProfile().name())))
                sent++;
        }
        player.sendOverlayMessage(sent == 0 ? Component.translatable(parts.isEmpty()
                ? "create_elsewhere.buzzer.out_of_stock" : "create_elsewhere.buzzer.not_ordered").withStyle(ChatFormatting.RED)
            : sent == 1 ? Component.translatable("create_elsewhere.buzzer.ordered")
            : Component.translatable("create_elsewhere.buzzer.ordered_from", sent));
        send(player, false);
    }
}
