package io.github.soryyyn.elsewhere.tether;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.gullet.GulletChannel;
import io.github.soryyyn.elsewhere.gullet.GulletDirectory;
import io.github.soryyyn.elsewhere.siphon.SiphonDirectory;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * The packages that came to players through a Gloam Gullet. A player has one pool, out of which they come one after the
 * other, each once the one before is taken. They are kept here and not in the entity ({@link TetherDelivery}), which is only
 * how that pool looks: so they are there again, at a new pool, when the player comes back from a logout, a death or
 * another dimension.
 */
public class TetherDeliveries extends SavedData {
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

    private static final Codec<TetherDeliveries> CODEC = RecordCodecBuilder.create(i -> i.group(
        Delivery.CODEC.listOf().fieldOf("deliveries").forGetter(d -> List.copyOf(d.deliveries))
    ).apply(i, TetherDeliveries::new));
    private static final SavedDataType<TetherDeliveries> TYPE =
        new SavedDataType<>(CreateElsewhere.asResource("tether_deliveries"), TetherDeliveries::new, CODEC, null);

    /** A package this far from its player comes out of a new pool, and so does the next one this far from them. */
    private static final double TOO_FAR = 24, TOO_FAR_FOR_NEXT = 6;
    /** How long a pool stays open for packages that still wait in a Gloam Gullet, and how long each is seen at least. */
    private static final int MORE_TICKS = 60, SEEN_TICKS = 10;
    private static final int RETRY_TICKS = 10, DROP_MISSING_EVERY = 40;
    /** Where the pool opens round the player: from where they look, outwards. */
    private static final int[] TURNS = {0, 30, -30, 60, -60, 90, -90, 120, -120, 150, -150, 180};
    private static final double[] DISTANCES = {1.6, 2.7};
    /** How far over and under the player's feet the floor may be. */
    private static final int FLOOR_UP = 1, FLOOR_DOWN = 2;

    /** In the order they came; of each player's, the first is the one that floats. */
    private final List<Delivery> deliveries;
    private final Map<UUID, TetherDelivery> pools = new HashMap<>();

    public TetherDeliveries() {
        this(List.of());
    }

    private TetherDeliveries(List<Delivery> deliveries) {
        this.deliveries = new ArrayList<>(deliveries);
    }

    public static TetherDeliveries get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            get(server).tick(server);
            if (server.getTickCount() % DROP_MISSING_EVERY == 0) {
                GulletDirectory.get(server).dropMissing(server);
                SiphonDirectory.get(server).dropMissing(server);
            }
        });
        // a player is saved when they leave: without this, a package they took comes back after a crash.
        // Fabric calls this on the network thread when the connection drops
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> server.execute(() -> {
            if (server.isRunning())
                server.getDataStorage().scheduleSave();
        }));
    }

    /** The player called {@code name}, if Gullets on {@code channel} may bring them something now. */
    private static @Nullable ServerPlayer reachable(MinecraftServer server, String name, GulletChannel channel) {
        ServerPlayer player = server.getPlayerList().getPlayerByName(name);
        return player != null && isThere(player) && GloamTetherItem.carries(player, channel) ? player : null;
    }

    private static boolean isThere(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isRemoved();
    }

    /** Brings the player called {@code name} {@code box}, through the pool they have or a new one; false while that can't be done. */
    public static boolean deliver(MinecraftServer server, String name, GulletChannel channel, ItemStack box) {
        ServerPlayer player = reachable(server, name, channel);
        if (player == null)
            return false;
        TetherDeliveries all = get(server);
        if (all.count(player) >= ElsewhereConfig.TETHER_MAX_PACKAGES)
            return false;
        if (!all.pools.containsKey(player.getUUID())) {
            Vec3 place = place(player);
            if (place == null)
                return false;
            all.open(player, place, box);
        }
        all.deliveries.add(new Delivery(player.getUUID(), box.copy(), 0));
        all.setDirty();
        // chunks are saved long before this would be: after a crash the package would be neither in the Gullet nor here
        server.getDataStorage().scheduleSave();
        return true;
    }

    /**
     * Whether packages for the player called {@code name} go to their postbox for now. Not while they only have no floor
     * near them: that mostly passes soon.
     */
    public static boolean isAway(MinecraftServer server, String name, GulletChannel channel) {
        ServerPlayer player = server.getPlayerList().getPlayerByName(name);
        return player == null || player.isSpectator() || !GloamTetherItem.carries(player, channel)
            || get(server).count(player) >= ElsewhereConfig.TETHER_MAX_PACKAGES;
    }

    public int count(ServerPlayer player) {
        return (int) deliveries.stream().filter(delivery -> delivery.player.equals(player.getUUID())).count();
    }

    private void tick(MinecraftServer server) {
        if (deliveries.isEmpty() && pools.isEmpty())
            return;
        Set<UUID> players = new LinkedHashSet<>(pools.keySet());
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
        TetherDelivery pool = pools.get(id);
        if (pool != null && (pool.isRemoved() || pool.level() != player.level()
            || pool.distanceToSqr(player) > TOO_FAR * TOO_FAR)) {
            drop(id);
            pool = null;
        }
        deliveries.stream().filter(delivery -> delivery.player.equals(id)).forEach(delivery -> delivery.age++);
        Delivery first = first(player);
        if (pool == null) {
            Vec3 place = first != null && first.age % RETRY_TICKS == 0 ? place(player) : null;
            if (place != null)
                pool = open(player, place, first.box);
        } else if (pool.isEmpty() && !pool.isClosing()) {
            if (pool.distanceToSqr(player) > TOO_FAR_FOR_NEXT * TOO_FAR_FOR_NEXT
                || first == null && (pool.emptyFor() > MORE_TICKS || !isMoreComing(server, player)))
                pool.close();
            else if (first != null) {
                pool.bring(first.box);
                player.level().playSound(null, pool.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS,
                    0.15f, 0.7f);
            }
        }
        if (first != null && first.age >= ElsewhereConfig.TETHER_WAIT_TICKS && first.age % RETRY_TICKS == 0
            && (pool == null || !pool.isTaken() && pool.floatingFor() >= SEEN_TICKS))
            give(first, player);
    }

    /** Whether a loaded Gloam Gullet that reaches {@code player} holds packages for them. */
    private static boolean isMoreComing(MinecraftServer server, ServerPlayer player) {
        String name = player.getGameProfile().name();
        return GulletDirectory.get(server).all().stream().anyMatch(gullet -> gullet.sends() && gullet.isLoaded(server) && gullet.players().contains(name)
            && GloamTetherItem.carries(player, gullet.channel()));
    }

    private @Nullable Delivery first(ServerPlayer player) {
        return deliveries.stream().filter(delivery -> delivery.player.equals(player.getUUID())).findFirst().orElse(null);
    }

    private void drop(UUID player) {
        TetherDelivery pool = pools.remove(player);
        if (pool != null)
            pool.discard();
    }

    private TetherDelivery open(ServerPlayer player, Vec3 place, ItemStack box) {
        TetherDelivery pool = new TetherDelivery(player, place, box);
        pools.put(player.getUUID(), pool);
        player.level().addFreshEntity(pool);
        player.level().playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS,
            0.6f, 0.6f);
        return pool;
    }

    /** {@code player} takes the package they clicked; false when it is someone else's or they have no room. */
    boolean take(ServerPlayer player, TetherDelivery clicked) {
        Delivery first = first(player);
        if (first == null || pools.get(player.getUUID()) != clicked || clicked.isTaken())
            return false;
        return give(first, player);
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
        TetherDelivery pool = pools.get(player.getUUID());
        if (pool != null)
            pool.take();
        player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4f, 0.8f);
        return true;
    }

    /** Where a pool opens: on the floor near the player, in sight. */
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
                && level.clip(new ClipContext(player.getEyePosition(), floor.add(0, TetherDelivery.HEIGHT, 0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
            if (clear)
                return floor;
        }
        return null;
    }
}
