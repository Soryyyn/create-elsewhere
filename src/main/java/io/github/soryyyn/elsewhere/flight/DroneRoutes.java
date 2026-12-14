package io.github.soryyyn.elsewhere.flight;

import net.minecraft.server.MinecraftServer;
import io.github.soryyyn.elsewhere.droneport.PortDirectory;
import io.github.soryyyn.elsewhere.droneport.DroneportBlockEntity;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Where a drone takes what is addressed somewhere. An address starting with {@code @} names a player, who must be online
 * (the port needs Compass Module to find them); anything else is a port address, matched like Create matches frogport
 * addresses (with {@code *} wildcards).
 */
public final class DroneRoutes {
    public static final String PLAYER_PREFIX = "@";

    private DroneRoutes() {
    }

    /** Exactly one of {@code port} and {@code player} is set. */
    public record Route(ResourceKey<Level> dimension, Vec3 pos, @Nullable GlobalPos port, @Nullable UUID player) {
        /** The trip there from {@code start}: to a player it needs Compass Module too. */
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

    public static @Nullable Route resolve(ServerLevel level, DroneportBlockEntity from, String address) {
        return resolve(level.getServer(), from.globalPos(), from.modules(), address);
    }

    /**
     * Where a drone takes what is addressed to {@code address} from {@code from}: the player it names, or the port with
     * that address, preferring one a port with {@code modules} can fly to, then the nearest.
     */
    public static @Nullable Route resolve(MinecraftServer server, GlobalPos from, int modules, String address) {
        String name = playerName(address);
        if (name != null) {
            ServerPlayer player = server.getPlayerList().getPlayerByName(name);
            if (player == null || player.isSpectator())
                return null;
            return new Route(player.level().dimension(), player.position(), null, player.getUUID());
        }
        Vec3 start = Vec3.atCenterOf(from.pos());
        return PortDirectory.get(server).find(address, from, port -> FlightTimes.plan(from.dimension(), start,
                port.dimension(), Vec3.atCenterOf(port.pos())).flyableWith(modules))
            .map(port -> new Route(port.dimension(), Vec3.atCenterOf(port.pos()), port, null))
            .orElse(null);
    }
}
