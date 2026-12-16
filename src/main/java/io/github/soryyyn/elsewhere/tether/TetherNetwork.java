package io.github.soryyyn.elsewhere.tether;

import com.zurrtum.create.Create;
import com.zurrtum.create.content.logistics.BigItemStack;
import com.zurrtum.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.zurrtum.create.content.logistics.packagerLink.LogisticsManager;
import com.zurrtum.create.infrastructure.component.PackageOrderWithCrafts;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.gullet.GulletDirectory;
import io.github.soryyyn.elsewhere.ticker.GulletReach;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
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
 * The Gloam Tether's order screen: the server sends the Gullets on its frequency and what the networks behind them have in
 * stock ({@link State}), the screen asks again now and then ({@link Refresh}) and sends the order ({@link Order}). Each
 * network gets its part ({@link TetherStock#split}) addressed to the player, so a Gullet brings it to them.
 */
public final class TetherNetwork {
    /** Most stock entries sent at once, over all networks. */
    private static final int MAX_STOCK = 2000;
    private static final int MAX_GULLETS = 64;
    private static final int MAX_STATE_BYTES = 32 << 20;
    /** Fewest ticks between two refreshes or two orders of a player. */
    private static final int REFRESH_EVERY = 10, ORDER_EVERY = 5;
    private static final Map<ServerPlayer, Integer> REFRESHED = new WeakHashMap<>(), ORDERED = new WeakHashMap<>();
    /**
     * Keeps the Gullets and the blocks on their networks loaded while the screen is open, and a minute after: an
     * unloaded Stock Link is off the network, so from far away there would be no stock and nothing would be packed.
     */
    public static final TicketType TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE,
        CreateElsewhere.asResource("gloam_tether"), new TicketType(1200, TicketType.FLAG_LOADING
            | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE));

    private TetherNetwork() {
    }

    /**
     * A Gullet on the frequency, as the player sees it.
     *
     * @param networks which of the {@link State#stocks} are behind it
     * @param locked   a network behind it is locked by its owner
     * @param distance how far it is from the player in blocks, or -1 in another dimension
     */
    public record Gullet(GlobalPos pos, List<Integer> networks, boolean locked, int waiting, int gloamMb,
                       GulletReach.Problem problem, int distance) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Gullet> CODEC = StreamCodec.composite(
            GlobalPos.STREAM_CODEC, Gullet::pos,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Gullet::networks,
            ByteBufCodecs.BOOL, Gullet::locked,
            ByteBufCodecs.VAR_INT, Gullet::waiting,
            ByteBufCodecs.VAR_INT, Gullet::gloamMb,
            ByteBufCodecs.idMapper(i -> GulletReach.Problem.values()[i], GulletReach.Problem::ordinal), Gullet::problem,
            ByteBufCodecs.VAR_INT, Gullet::distance,
            Gullet::new);
    }

    /** The Gullets on the frequency, nearest first, and the stock of the networks behind them, a list a network. */
    public record State(boolean open, List<Gullet> gullets, List<List<BigItemStack>> stocks)
        implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(CreateElsewhere.asResource("tether_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, State::open,
            Gullet.CODEC.apply(ByteBufCodecs.list()), State::gullets,
            BigItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()).apply(ByteBufCodecs.list()), State::stocks,
            State::new);

        @Override
        public Type<State> type() {
            return TYPE;
        }
    }

    public record Refresh() implements CustomPacketPayload {
        public static final Type<Refresh> TYPE = new Type<>(CreateElsewhere.asResource("tether_refresh"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Refresh> CODEC = StreamCodec.unit(new Refresh());

        @Override
        public Type<Refresh> type() {
            return TYPE;
        }
    }

    public record Order(List<BigItemStack> items) implements CustomPacketPayload {
        public static final Type<Order> TYPE = new Type<>(CreateElsewhere.asResource("tether_order"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Order> CODEC = StreamCodec.composite(
            BigItemStack.STREAM_CODEC.apply(ByteBufCodecs.list(64)), Order::items,
            Order::new);

        @Override
        public Type<Order> type() {
            return TYPE;
        }
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().registerLarge(State.TYPE, State.CODEC, MAX_STATE_BYTES);
        PayloadTypeRegistry.serverboundPlay().register(Refresh.TYPE, Refresh.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Order.TYPE, Order.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Refresh.TYPE, (refresh, context) -> {
            if (!tooSoon(REFRESHED, context.player(), REFRESH_EVERY))
                send(context.player(), false);
        });
        ServerPlayNetworking.registerGlobalReceiver(Order.TYPE, (order, context) -> {
            if (!tooSoon(ORDERED, context.player(), ORDER_EVERY))
                order(context.player(), order.items());
        });
    }

    public static void open(ServerPlayer player) {
        send(player, true);
    }

    private static boolean tooSoon(Map<ServerPlayer, Integer> last, ServerPlayer player, int every) {
        int now = player.level().getServer().getTickCount();
        Integer before = last.get(player);
        if (before != null && now - before < every)
            return true;
        last.put(player, now);
        return false;
    }

    /** The Tether with a frequency in the player's hand, main hand first. Empty for the dead and spectators. */
    private static ItemStack held(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator())
            return ItemStack.EMPTY;
        for (InteractionHand hand : InteractionHand.values())
            if (!GloamTetherItem.channel(player.getItemInHand(hand)).isEmpty())
                return player.getItemInHand(hand);
        return ItemStack.EMPTY;
    }

    private static void keepLoaded(MinecraftServer server, GulletDirectory.Entry gullet) {
        List<GlobalPos> places = new ArrayList<>(gullet.links());
        places.add(gullet.pos());
        for (GlobalPos pos : places) {
            ServerLevel level = server.getLevel(pos.dimension());
            if (level != null)
                level.getChunkSource().addTicketWithRadius(TICKET, ChunkPos.containing(pos.pos()), 2);
        }
    }

    /** What the player's Tether shows, and the networks its stocks are of. */
    private record Seen(State state, List<UUID> networks) {
    }

    private static Seen see(ServerPlayer player, boolean open) {
        MinecraftServer server = player.level().getServer();
        List<UUID> networks = new ArrayList<>();
        List<Gullet> gullets = new ArrayList<>();
        List<GulletDirectory.Entry> entries = new ArrayList<>(
            GulletDirectory.get(server).on(GloamTetherItem.channel(held(player))));
        entries.sort(Comparator.comparingInt(entry -> distance(player, entry) < 0 ? Integer.MAX_VALUE
            : distance(player, entry)));
        for (GulletDirectory.Entry entry : entries.subList(0, Math.min(MAX_GULLETS, entries.size()))) {
            keepLoaded(server, entry);
            List<UUID> allowed = entry.networks().stream().filter(id -> Create.LOGISTICS.mayInteract(id, player)).toList();
            for (UUID id : allowed)
                if (!networks.contains(id))
                    networks.add(id);
            gullets.add(new Gullet(entry.pos(), allowed.stream().map(networks::indexOf).toList(),
                allowed.size() < entry.networks().size(), entry.waiting(), entry.gloamMb(), GulletReach.of(entry),
                distance(player, entry)));
        }
        List<List<BigItemStack>> stocks = new ArrayList<>();
        for (UUID network : networks)
            stocks.add(LogisticsManager.getSummaryOfNetwork(network, true).getStacksByCount().stream()
                .filter(entry -> !entry.stack.isEmpty() && entry.count > 0).limit(MAX_STOCK / networks.size())
                .map(entry -> new BigItemStack(entry.stack.copyWithCount(1), entry.count)).toList());
        return new Seen(new State(open, gullets, stocks), networks);
    }

    private static int distance(ServerPlayer player, GulletDirectory.Entry gullet) {
        return gullet.pos().dimension() == player.level().dimension()
            ? (int) Vec3.atCenterOf(gullet.pos().pos()).distanceTo(player.position()) : -1;
    }

    private static void send(ServerPlayer player, boolean open) {
        if (!held(player).isEmpty())
            ServerPlayNetworking.send(player, see(player, open).state());
    }

    private static long items(List<BigItemStack> stacks) {
        return stacks.stream().mapToLong(stack -> Math.max(0, stack.count)).sum();
    }

    private static void order(ServerPlayer player, List<BigItemStack> wanted) {
        if (held(player).isEmpty())
            return;
        Seen seen = see(player, false);
        Map<Integer, List<BigItemStack>> parts = TetherStock.split(seen.state(), wanted);
        long ordered = 0;
        for (Map.Entry<Integer, List<BigItemStack>> part : parts.entrySet())
            if (LogisticsManager.broadcastPackageRequest(seen.networks().get(part.getKey()),
                LogisticallyLinkedBehaviour.RequestType.PLAYER, PackageOrderWithCrafts.simple(part.getValue()), null,
                PlayerAddress.of(player.getGameProfile().name())))
                ordered += items(part.getValue());
        player.sendOverlayMessage(ordered >= items(wanted) && ordered > 0
            ? Component.translatable("create_elsewhere.tether.ordered")
            : Component.translatable(ordered > 0 ? "create_elsewhere.tether.ordered_partly"
                : parts.isEmpty() ? "create_elsewhere.tether.out_of_stock" : "create_elsewhere.tether.not_ordered")
                .withStyle(ChatFormatting.RED));
        send(player, false);
    }
}
