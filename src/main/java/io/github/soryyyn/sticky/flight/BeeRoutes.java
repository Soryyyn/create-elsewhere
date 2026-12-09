package io.github.soryyyn.sticky.flight;

import net.minecraft.server.MinecraftServer;
import io.github.soryyyn.sticky.hive.HiveDirectory;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Where a bee takes what is addressed somewhere. An address starting with {@code @} names a player, who must be online
 * (the hive needs Homing Antennae to find them); anything else is a hive address, matched like Create matches frogport
 * addresses (with {@code *} wildcards).
 */
public final class BeeRoutes {
    public static final String PLAYER_PREFIX = "@";

    private BeeRoutes() {
    }

    /** Exactly one of {@code hive} and {@code player} is set. */
    public record Route(ResourceKey<Level> dimension, Vec3 pos, @Nullable GlobalPos hive, @Nullable UUID player) {
        /** The trip there from {@code start}: to a player it needs Homing Antennae too. */
        public FlightTimes.Trip trip(ResourceKey<Level> from, Vec3 start) {
            FlightTimes.Trip trip = FlightTimes.plan(from, start, dimension, pos);
            return player != null ? trip.toPlayer() : trip;
        }
    }

    public static @Nullable String playerName(@Nullable String address) {
        if (address == null)
            return null;
        String trimmed = address.trim();
        if (!trimmed.startsWith(PLAYER_PREFIX))
            return null;
        String name = trimmed.substring(PLAYER_PREFIX.length()).trim();
        return name.isEmpty() ? null : name;
    }

    public static String playerAddress(String name) {
        return PLAYER_PREFIX + name;
    }

    public static @Nullable Route resolve(ServerLevel level, ApiaryBlockEntity from, String address) {
        return resolve(level.getServer(), from.globalPos(), from.upgrades(), address);
    }

    /**
     * Where a bee takes what is addressed to {@code address} from {@code from}: the player it names, or the hive with
     * that address, preferring one a hive with {@code upgrades} can fly to, then the nearest.
     */
    public static @Nullable Route resolve(MinecraftServer server, GlobalPos from, int upgrades, String address) {
        String name = playerName(address);
        if (name != null) {
            ServerPlayer player = server.getPlayerList().getPlayerByName(name);
            if (player == null || player.isSpectator())
                return null;
            return new Route(player.level().dimension(), player.position(), null, player.getUUID());
        }
        Vec3 start = Vec3.atCenterOf(from.pos());
        return HiveDirectory.get(server).find(address, from, hive -> FlightTimes.plan(from.dimension(), start,
                hive.dimension(), Vec3.atCenterOf(hive.pos())).flyableWith(upgrades))
            .map(hive -> new Route(hive.dimension(), Vec3.atCenterOf(hive.pos()), hive, null))
            .orElse(null);
    }
}
