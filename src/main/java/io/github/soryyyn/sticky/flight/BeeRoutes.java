package io.github.soryyyn.sticky.flight;

import net.minecraft.server.MinecraftServer;
import com.zurrtum.create.content.logistics.box.PackageItem;
import io.github.soryyyn.sticky.hive.HiveDirectory;
import io.github.soryyyn.sticky.hive.MechanicalHiveBlockEntity;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Where a package goes. An address starting with {@code @} names a player, who must be online; anything else is a
 * hive address, matched like Create matches frogport addresses (with {@code *} wildcards).
 */
public final class BeeRoutes {
    public static final String PLAYER_PREFIX = "@";

    private BeeRoutes() {
    }

    /** Exactly one of {@code hive} and {@code player} is set. */
    public record Route(ResourceKey<Level> dimension, Vec3 pos, @Nullable GlobalPos hive, @Nullable UUID player) {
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

    public static @Nullable Route resolve(ServerLevel level, MechanicalHiveBlockEntity from, ItemStack box) {
        return resolve(level.getServer(), from.globalPos(), from, box);
    }

    /**
     * Where a bee takes {@code box} from {@code from}: the player it's addressed to, or the hive with its address,
     * preferring one {@code sender}'s bees can fly to (any, without a sender).
     */
    public static @Nullable Route resolve(MinecraftServer server, GlobalPos from,
        @Nullable MechanicalHiveBlockEntity sender, ItemStack box) {
        String address = PackageItem.getAddress(box);
        String name = playerName(address);
        if (name != null) {
            ServerPlayer player = server.getPlayerList().getPlayerByName(name);
            if (player == null || player.isSpectator())
                return null;
            return new Route(player.level().dimension(), player.position(), null, player.getUUID());
        }
        return HiveDirectory.get(server).find(address, from, sender == null ? hive -> true : hive -> sender.canFly(from, hive))
            .map(hive -> new Route(hive.dimension(), Vec3.atCenterOf(hive.pos()), hive, null))
            .orElse(null);
    }
}
