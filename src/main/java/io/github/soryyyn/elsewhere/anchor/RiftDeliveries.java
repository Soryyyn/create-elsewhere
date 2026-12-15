package io.github.soryyyn.elsewhere.anchor;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.rift.GloamRiftBlockEntity;
import io.github.soryyyn.elsewhere.rift.RiftChannel;
import io.github.soryyyn.elsewhere.rift.RiftDirectory;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * The packages that came to players through a Gloam Rift. A player has one rift, out of which they come one after the
 * other, each once the one before is taken. They are kept here and not in the entity ({@link RiftDelivery}), which is only
 * how that rift looks: so they are there again, at a new rift, when the player comes back from a logout, a death or
 * another dimension.
 */
public class RiftDeliveries extends SavedData {
    private static final class Delivery {
        static final Codec<Delivery> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("player").forGetter(d -> d.player),
            ItemStack.CODEC.fieldOf("package").forGetter(d -> d.box),
            Codec.INT.fieldOf("age").forGetter(d -> d.age)
        ).apply(i, Delivery::new));

        final UUID player;
        final ItemStack box;
        int age;

        Delivery(UUID player, ItemStack box, int age) {
            this.player = player;
            this.box = box;
            this.age = age;
        }
    }

    private static final Codec<RiftDeliveries> CODEC = RecordCodecBuilder.create(i -> i.group(
        Delivery.CODEC.listOf().fieldOf("deliveries").forGetter(d -> List.copyOf(d.deliveries))
    ).apply(i, RiftDeliveries::new));
    private static final SavedDataType<RiftDeliveries> TYPE =
        new SavedDataType<>(CreateElsewhere.asResource("rift_deliveries"), RiftDeliveries::new, CODEC, null);

    /** A package this far from its player comes out of a new rift, and so does the next one this far from them. */
    private static final double TOO_FAR = 24, TOO_FAR_FOR_NEXT = 6;
    /** How long a rift stays open for packages that still wait in a Gloam Rift, and how long each is seen at least. */
    private static final int MORE_TICKS = 60, SEEN_TICKS = 10;
    private static final int RETRY_TICKS = 10, WAKE_EVERY = 40;
    /** Where the rift opens round the player: from where they look, outwards. */
    private static final int[] TURNS = {0, 30, -30, 60, -60, 90, -90, 120, -120, 150, -150, 180};
    private static final double[] DISTANCES = {1.6, 2.7};
    /** How far over and under the player's feet the floor may be. */
    private static final int FLOOR_UP = 1, FLOOR_DOWN = 2;

    /** In the order they came; of each player's, the first is the one that floats. */
    private final List<Delivery> deliveries;
    private final Map<UUID, RiftDelivery> rifts = new HashMap<>();

    public RiftDeliveries() {
        this(List.of());
    }

    private RiftDeliveries(List<Delivery> deliveries) {
        this.deliveries = new ArrayList<>(deliveries);
    }

    public static RiftDeliveries get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            get(server).tick(server);
            if (server.getTickCount() % WAKE_EVERY == 0) {
                RiftDirectory.get(server).dropMissing(server);
                wakeRifts(server);
            }
        });
        // a player is saved when they leave: without this, a package they took comes back after a crash
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (server.isRunning())
                server.getDataStorage().scheduleSave();
        });
    }

    /** The player called {@code name}, if Rifts on {@code channel} may bring them something now. */
    private static @Nullable ServerPlayer reachable(MinecraftServer server, String name, RiftChannel channel) {
        ServerPlayer player = server.getPlayerList().getPlayerByName(name);
        return player != null && isThere(player) && RiftAnchorItem.carries(player, channel) ? player : null;
    }

    private static boolean isThere(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isRemoved();
    }

    /** Brings the player called {@code name} {@code box}, through the rift they have or a new one; false while that can't be done. */
    public static boolean deliver(MinecraftServer server, String name, RiftChannel channel, ItemStack box) {
        ServerPlayer player = reachable(server, name, channel);
        if (player == null)
            return false;
        RiftDeliveries all = get(server);
        if (all.count(player) >= ElsewhereConfig.ANCHOR_MAX_PACKAGES)
            return false;
        if (!all.rifts.containsKey(player.getUUID())) {
            Vec3 place = place(player);
            if (place == null)
                return false;
            all.open(player, place, box);
        }
        all.deliveries.add(new Delivery(player.getUUID(), box.copy(), 0));
        all.setDirty();
        // chunks are saved long before this would be: after a crash the package would be neither in the Rift nor here
        server.getDataStorage().scheduleSave();
        return true;
    }

    /** Loads Rifts that hold a package for a player who can be reached by now. */
    private static void wakeRifts(MinecraftServer server) {
        for (RiftDirectory.Entry rift : RiftDirectory.get(server).all()) {
            if (!rift.sends() || rift.players().stream().noneMatch(name -> reachable(server, name, rift.channel()) != null))
                continue;
            ServerLevel level = server.getLevel(rift.pos().dimension());
            if (level != null)
                level.getChunkSource().addTicketWithRadius(GloamRiftBlockEntity.TICKET,
                    ChunkPos.containing(rift.pos().pos()), 2);
        }
    }

    public int count(ServerPlayer player) {
        return (int) deliveries.stream().filter(delivery -> delivery.player.equals(player.getUUID())).count();
    }

    private void tick(MinecraftServer server) {
        if (deliveries.isEmpty() && rifts.isEmpty())
            return;
        Set<UUID> players = new LinkedHashSet<>(rifts.keySet());
        deliveries.forEach(delivery -> players.add(delivery.player));
        for (UUID id : players) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null || !isThere(player))
                drop(id);
            else
                tick(server, player);
        }
        if (!deliveries.isEmpty())
            setDirty();
    }

    private void tick(MinecraftServer server, ServerPlayer player) {
        UUID id = player.getUUID();
        RiftDelivery rift = rifts.get(id);
        if (rift != null && (rift.isRemoved() || rift.level() != player.level()
            || rift.distanceToSqr(player) > TOO_FAR * TOO_FAR)) {
            drop(id);
            rift = null;
        }
        deliveries.stream().filter(delivery -> delivery.player.equals(id)).forEach(delivery -> delivery.age++);
        Delivery first = first(player);
        if (rift == null) {
            Vec3 place = first != null && first.age % RETRY_TICKS == 0 ? place(player) : null;
            if (place != null)
                rift = open(player, place, first.box);
        } else if (rift.isEmpty() && !rift.isClosing()) {
            if (rift.distanceToSqr(player) > TOO_FAR_FOR_NEXT * TOO_FAR_FOR_NEXT
                || first == null && (rift.emptyFor() > MORE_TICKS || !isMoreComing(server, player)))
                rift.close();
            else if (first != null) {
                rift.bring(first.box);
                player.level().playSound(null, rift.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS,
                    0.15f, 0.7f);
            }
        }
        if (first != null && first.age >= ElsewhereConfig.ANCHOR_WAIT_TICKS && first.age % RETRY_TICKS == 0
            && (rift == null || !rift.isTaken() && rift.floatingFor() >= SEEN_TICKS))
            give(first, player);
    }

    /** Whether a Gloam Rift that reaches {@code player} holds packages for them. */
    private static boolean isMoreComing(MinecraftServer server, ServerPlayer player) {
        String name = player.getGameProfile().name();
        return RiftDirectory.get(server).all().stream().anyMatch(rift -> rift.sends() && rift.players().contains(name)
            && RiftAnchorItem.carries(player, rift.channel()));
    }

    private @Nullable Delivery first(ServerPlayer player) {
        return deliveries.stream().filter(delivery -> delivery.player.equals(player.getUUID())).findFirst().orElse(null);
    }

    private void drop(UUID player) {
        RiftDelivery rift = rifts.remove(player);
        if (rift != null)
            rift.discard();
    }

    private RiftDelivery open(ServerPlayer player, Vec3 place, ItemStack box) {
        RiftDelivery rift = new RiftDelivery(player, place, box);
        rifts.put(player.getUUID(), rift);
        player.level().addFreshEntity(rift);
        player.level().playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS,
            0.6f, 0.6f);
        player.sendOverlayMessage(Component.translatable("create_elsewhere.anchor.arrived"));
        return rift;
    }

    /** {@code player} takes the package they clicked; false when it is someone else's. */
    boolean take(ServerPlayer player, RiftDelivery clicked) {
        Delivery first = first(player);
        if (first == null || rifts.get(player.getUUID()) != clicked || clicked.isTaken())
            return false;
        if (!give(first, player))
            player.sendOverlayMessage(Component.translatable("create_elsewhere.anchor.no_room").withStyle(ChatFormatting.RED));
        return true;
    }

    private boolean give(Delivery delivery, ServerPlayer player) {
        // not Inventory.add: in creative it takes the package and throws it away when there is no slot for it
        Inventory inventory = player.getInventory();
        int slot = inventory.getSelectedItem().isEmpty() ? inventory.getSelectedSlot() : inventory.getFreeSlot();
        if (slot < 0)
            return false;
        inventory.setItem(slot, delivery.box);
        deliveries.remove(delivery);
        setDirty();
        RiftDelivery rift = rifts.get(player.getUUID());
        if (rift != null)
            rift.take();
        player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4f, 0.8f);
        return true;
    }

    /** Where a rift opens: on the floor near the player, in sight. */
    private static @Nullable Vec3 place(ServerPlayer player) {
        for (double distance : DISTANCES)
            for (int turn : TURNS) {
                double yaw = (player.getYRot() + turn) * Mth.DEG_TO_RAD;
                Vec3 place = floor(player, player.getX() - Math.sin(yaw) * distance, player.getZ() + Math.cos(yaw) * distance);
                if (place != null)
                    return place;
            }
        return null;
    }

    private static @Nullable Vec3 floor(ServerPlayer player, double x, double z) {
        ServerLevel level = player.level();
        int feet = Mth.floor(player.getY());
        for (int y = feet + FLOOR_UP; y >= feet - FLOOR_DOWN; y--) {
            BlockPos pos = BlockPos.containing(x, y - 1, z);
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (shape.isEmpty())
                continue;
            Vec3 floor = new Vec3(x, pos.getY() + shape.max(Direction.Axis.Y), z);
            AABB room = AABB.ofSize(floor.add(0, 0.75, 0), 0.6, 1.4, 0.6);
            boolean clear = level.noCollision(null, room) && !level.containsAnyLiquid(room)
                && level.clip(new ClipContext(player.getEyePosition(), floor.add(0, RiftDelivery.HEIGHT, 0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
            if (clear)
                return floor;
        }
        return null;
    }
}
